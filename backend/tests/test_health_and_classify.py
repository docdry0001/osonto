"""Health + classification tests for the Stryker-Modern OSINT backend."""
import pytest


# -- Health ------------------------------------------------------------------
class TestHealth:
    def test_root_status_ok(self, api_client, base_url):
        r = api_client.get(f"{base_url}/api/", timeout=15)
        assert r.status_code == 200, r.text
        data = r.json()
        assert data.get("status") == "ok"
        assert "message" in data


# -- Classifier --------------------------------------------------------------
class TestClassify:
    @pytest.mark.parametrize(
        "target,expected",
        [
            ("torvalds", "username"),
            ("alice@example.com", "email"),
            ("kernel.org", "domain"),
            ("John Smith", "name"),
        ],
    )
    def test_classify_variants(self, api_client, base_url, target, expected):
        r = api_client.post(
            f"{base_url}/api/osint/classify",
            json={"target": target},
            timeout=15,
        )
        assert r.status_code == 200, r.text
        data = r.json()
        assert data == {"target": target, "kind": expected}

    def test_classify_empty_rejected(self, api_client, base_url):
        r = api_client.post(
            f"{base_url}/api/osint/classify",
            json={"target": ""},
            timeout=15,
        )
        # Pydantic min_length=1 -> 422
        assert r.status_code in (400, 422)
