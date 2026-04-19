import os
import pytest
import requests
from pathlib import Path
from dotenv import load_dotenv

# Load frontend .env so we pick the public EXPO_PUBLIC_BACKEND_URL used by the mobile app
load_dotenv(Path("/app/frontend/.env"))


def _resolve_base_url() -> str:
    url = (
        os.environ.get("EXPO_BACKEND_URL")
        or os.environ.get("EXPO_PUBLIC_BACKEND_URL")
    )
    if not url:
        raise RuntimeError("EXPO_PUBLIC_BACKEND_URL / EXPO_BACKEND_URL not configured")
    return url.rstrip("/")


BASE_URL = _resolve_base_url()


@pytest.fixture(scope="session")
def base_url() -> str:
    return BASE_URL


@pytest.fixture(scope="session")
def api_client() -> requests.Session:
    s = requests.Session()
    s.headers.update({"Content-Type": "application/json"})
    return s
