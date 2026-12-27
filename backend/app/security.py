"""Shared-secret authentication between the Android app and this backend."""

from fastapi import Header, HTTPException

from . import config


async def verify_api_key(x_api_key: str | None = Header(default=None)) -> None:
    expected = config.backend_api_key()
    if expected is None:
        return  # development mode: BACKEND_API_KEY not set
    if x_api_key != expected:
        raise HTTPException(status_code=401, detail="Invalid or missing X-API-Key header")
