import json

from app.routers.tasks import fallback_plan, parse_plan, tool_for_step


def test_tool_mapping():
    assert tool_for_step("call 12345") == "device.dial"
    assert tool_for_step("search latest AI news") == "web.search"
    assert tool_for_step("open whatsapp") == "device.open_app"
    assert tool_for_step("what is the capital of France") == "assistant.chat"


def test_parse_plan_extracts_json_array(fake_provider):
    raw = 'Here are steps: [{"title": "search pegasus news", "tool": "web.search"}, {"title": "call 123"}]'
    steps = parse_plan(raw, "goal")
    assert len(steps) == 2
    assert steps[0].tool == "web.search"
    # Sensitive tools always require confirmation, even if the LLM forgets.
    assert steps[1].requiresConfirmation is True


def test_parse_plan_falls_back_on_garbage():
    steps = parse_plan("no json here", "open maps to Chennai")
    assert len(steps) == 1
    assert steps[0].title == "open maps to Chennai"
    assert steps[0].tool == "device.maps"


def test_fallback_plan():
    steps = fallback_plan("set a timer for 5 minutes")
    assert steps[0].tool == "device.timer"


def test_task_lifecycle(client, fake_provider):
    fake_provider.reply = json.dumps([
        {"title": "search pegasus launch", "tool": "web.search"},
        {"title": "call 12345", "tool": "device.dial"},
    ])
    planned = client.post("/api/v1/tasks/plan", json={"goal": "find news and call me"})
    assert planned.status_code == 200
    task = planned.json()
    assert task["status"] == "pending"
    assert len(task["steps"]) == 2

    running = client.patch(f"/api/v1/tasks/{task['id']}", json={"status": "running"})
    assert running.json()["status"] == "running"

    cancelled = client.post(f"/api/v1/tasks/{task['id']}/cancel")
    assert cancelled.json()["status"] == "cancelled"

    listed = client.get("/api/v1/tasks")
    assert listed.status_code == 200
    assert any(item["id"] == task["id"] for item in listed.json())


def test_update_task_not_found(client):
    response = client.patch("/api/v1/tasks/99999", json={"status": "done"})
    assert response.status_code == 404


def test_plan_requires_goal(client):
    response = client.post("/api/v1/tasks/plan", json={"goal": "  "})
    assert response.status_code == 400
