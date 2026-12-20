import sys, pathlib
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
import pytest
from anomaly import detect, score_callers


def test_detect():
    assert detect(3) == "HIGH_RISK"
    assert detect(5) == "LOW_RISK"
    assert detect(120) == "LOW_RISK"


def test_negative_rejected():
    with pytest.raises(ValueError):
        detect(-1)


def test_score_ranks_risky_first():
    rows = [{"caller": "1", "receiver": "9", "imei": "a", "duration": 100}] * 3
    rows += [{"caller": "2", "receiver": str(i), "imei": str(i % 4), "duration": 1} for i in range(12)]
    res = score_callers(rows)
    assert res[0]["number"] == "2" and res[0]["level"] == "HIGH"
    assert res[-1]["level"] == "LOW"
