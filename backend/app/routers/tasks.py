"""Autonomous agent tasks: LLM planning, persistent history, status updates, cancellation.

The backend only produces and stores plans. Device actions are executed on the
Android device by AgentManager, which enforces per-step user confirmation.
"""

import json
import re

from fastapi import APIRouter, Depends, HTTPException

from .. import database
from ..providers import LLMProvider, ProviderUnavailable, get_provider
from ..schemas import Task, TaskPlanRequest, TaskStep, TaskUpdate
from ..security import verify_api_key

router = APIRouter(dependencies=[Depends(verify_api_key)])

CONFIRMED_TOOLS = {"device.dial", "device.sms", "device.alarm", "device.timer"}


def tool_for_step(title: str) -> str:
    text = title.lower()
    if text.startswith(("call ", "dial ")):
        return "device.dial"
    if text.startswith(("sms ", "message ", "text ")):
        return "device.sms"
    if "alarm" in text or "wake me" in text:
        return "device.alarm"
    if "timer" in text:
        return "device.timer"
    if text.startswith(("navigate", "directions")) or "maps" in text or "navigation" in text:
        return "device.maps"
    if text.startswith(("open ", "launch ")):
        return "device.open_app"
    if text.startswith(("search", "find")):
        return "web.search"
    return "assistant.chat"


def fallback_plan(goal: str) -> list[TaskStep]:
    """Deterministic planner used when the LLM returns unparseable output."""
    return [TaskStep(title=goal, tool=tool_for_step(goal))]


def parse_plan(raw: str, goal: str) -> list[TaskStep]:
    match = re.search(r"\[.*\]", raw, re.DOTALL)
    if not match:
        return fallback_plan(goal)
    try:
        items = json.loads(match.group(0))
    except json.JSONDecodeError:
        return fallback_plan(goal)
    steps = []
    for item in items:
        if not isinstance(item, dict) or not item.get("title"):
            continue
        title = str(item["title"])
        tool = str(item.get("tool") or tool_for_step(title))
        steps.append(
            TaskStep(
                title=title,
                tool=tool,
                requiresConfirmation=bool(item.get("requiresConfirmation")) or tool in CONFIRMED_TOOLS,
            )
        )
    return steps or fallback_plan(goal)


async def generate_plan(goal: str, provider: LLMProvider) -> list[TaskStep]:
    try:
        raw = await provider.complete(
            [
                {
                    "role": "system",
                    "content": (
                        "You plan tasks for a phone assistant. Reply with ONLY a JSON array of steps. "
                        "Each step: {\"title\": string (a voice command), \"tool\": one of "
                        "device.dial, device.sms, device.alarm, device.timer, device.open_app, "
                        "device.maps, web.search, assistant.chat}. "
                        "Use assistant.chat for information lookups. Keep at most 5 steps."
                    ),
                },
                {"role": "user", "content": goal},
            ]
        )
    except ProviderUnavailable as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    return parse_plan(raw, goal)


def to_task(stored: dict) -> Task:
    return Task(**stored)


@router.post("/tasks/plan", response_model=Task)
async def plan_task(request: TaskPlanRequest, provider: LLMProvider = Depends(get_provider)) -> Task:
    if not request.goal.strip():
        raise HTTPException(status_code=400, detail="Goal must not be empty")
    database.init_db()
    steps = await generate_plan(request.goal, provider)
    stored = database.create_task(request.goal, [step.model_dump() for step in steps])
    return to_task(stored)


@router.get("/tasks", response_model=list[Task])
async def list_tasks() -> list[Task]:
    database.init_db()
    return [to_task(task) for task in database.list_tasks()]


@router.patch("/tasks/{task_id}", response_model=Task)
async def update_task(task_id: int, update: TaskUpdate) -> Task:
    database.init_db()
    stored = database.update_task(
        task_id,
        status=update.status,
        steps=[step.model_dump() for step in update.steps] if update.steps is not None else None,
    )
    if stored is None:
        raise HTTPException(status_code=404, detail="Task not found")
    return to_task(stored)


@router.post("/tasks/{task_id}/cancel", response_model=Task)
async def cancel_task(task_id: int) -> Task:
    database.init_db()
    stored = database.cancel_task(task_id)
    if stored is None:
        raise HTTPException(status_code=404, detail="Task not found")
    return to_task(stored)
