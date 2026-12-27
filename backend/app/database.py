"""SQLite storage for autonomous agent tasks. All SQL lives here."""

import json
import sqlite3
import threading
from typing import Any

from . import config

_lock = threading.Lock()
_connection: sqlite3.Connection | None = None


def _connect() -> sqlite3.Connection:
    global _connection
    if _connection is None:
        with _lock:
            if _connection is None:
                _connection = sqlite3.connect(config.db_path(), check_same_thread=False)
                _connection.row_factory = sqlite3.Row
    return _connection


def init_db() -> None:
    conn = _connect()
    with _lock, conn:
        conn.execute(
            """
            CREATE TABLE IF NOT EXISTS tasks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                goal TEXT NOT NULL,
                steps TEXT NOT NULL,
                status TEXT NOT NULL DEFAULT 'pending',
                created_at REAL NOT NULL,
                updated_at REAL NOT NULL
            )
            """
        )


def _row_to_task(row: sqlite3.Row) -> dict[str, Any]:
    return {
        "id": row["id"],
        "goal": row["goal"],
        "steps": json.loads(row["steps"]),
        "status": row["status"],
    }


def create_task(goal: str, steps: list[dict[str, Any]]) -> dict[str, Any]:
    import time

    conn = _connect()
    now = time.time()
    with _lock, conn:
        cursor = conn.execute(
            "INSERT INTO tasks (goal, steps, status, created_at, updated_at) VALUES (?, ?, 'pending', ?, ?)",
            (goal, json.dumps(steps), now, now),
        )
        row = conn.execute("SELECT * FROM tasks WHERE id = ?", (cursor.lastrowid,)).fetchone()
    return _row_to_task(row)


def list_tasks() -> list[dict[str, Any]]:
    conn = _connect()
    rows = conn.execute("SELECT * FROM tasks ORDER BY id DESC").fetchall()
    return [_row_to_task(row) for row in rows]


def get_task(task_id: int) -> dict[str, Any] | None:
    conn = _connect()
    row = conn.execute("SELECT * FROM tasks WHERE id = ?", (task_id,)).fetchone()
    return _row_to_task(row) if row else None


def update_task(task_id: int, status: str | None = None, steps: list[dict[str, Any]] | None = None) -> dict[str, Any] | None:
    import time

    conn = _connect()
    with _lock, conn:
        if status is not None:
            conn.execute("UPDATE tasks SET status = ?, updated_at = ? WHERE id = ?", (status, time.time(), task_id))
        if steps is not None:
            conn.execute("UPDATE tasks SET steps = ?, updated_at = ? WHERE id = ?", (json.dumps(steps), time.time(), task_id))
    return get_task(task_id)


def cancel_task(task_id: int) -> dict[str, Any] | None:
    return update_task(task_id, status="cancelled")
