from fastapi.testclient import TestClient

from crate_sequencer.api import create_app

client = TestClient(create_app())


def test_health():
    assert client.get("/health").json() == {"status": "ok"}


def test_sequence_returns_camel_case_order_and_flow():
    body = {
        "tracks": [
            {"energy": 9, "bpm": 124, "key": "8A"},
            {"energy": 3, "bpm": 120, "key": "8A"},
            {"energy": 6, "bpm": 122, "key": "9A"},
        ],
        "targetEnergies": [3, 6, 9],
    }
    response = client.post("/v1/sequence", json=body)
    assert response.status_code == 200
    data = response.json()
    assert data["order"] == [1, 2, 0]
    assert 0 <= data["flow"]["score"] <= 100
    first = data["flow"]["transitions"][0]
    assert set(first) == {"fromPosition", "toPosition", "harmonicCost", "bpmCost", "energyCost", "quality"}


def test_score_keeps_order():
    body = {"tracks": [{"energy": 3}, {"energy": 9}], "targetEnergies": [3, 9]}
    data = client.post("/v1/score", json=body).json()
    assert data["score"] > 50
    assert len(data["transitions"]) == 1


def test_rejects_mismatched_targets():
    body = {"tracks": [{"energy": 3}], "targetEnergies": [3, 9]}
    assert client.post("/v1/sequence", json=body).status_code == 422


def test_sequence_follows_target_colors():
    body = {
        "tracks": [{"energy": 6, "color": "red"}, {"energy": 6, "color": "pink"}],
        "targetEnergies": [6, 6],
        "targetColors": ["pink", "red"],
    }
    data = client.post("/v1/sequence", json=body).json()
    assert data["order"] == [1, 0]


def test_rejects_unknown_color_and_mismatched_color_targets():
    unknown = {"tracks": [{"energy": 6, "color": "gold"}], "targetEnergies": [6]}
    assert client.post("/v1/sequence", json=unknown).status_code == 422
    mismatched = {"tracks": [{"energy": 6}], "targetEnergies": [6], "targetColors": ["pink", "red"]}
    assert client.post("/v1/sequence", json=mismatched).status_code == 422
