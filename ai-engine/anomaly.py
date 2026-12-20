"""Rule-based CDR anomaly checks. Mirrors the analytics service rules, usable offline."""
from __future__ import annotations

from collections import defaultdict
from typing import Iterable, Mapping

SHORT_CALL_SECONDS = 5


def detect(duration: float) -> str:
    """Classify a single call by length. Very short calls are a common probing signal."""
    if duration < 0:
        raise ValueError("duration must not be negative")
    return "HIGH_RISK" if duration < SHORT_CALL_SECONDS else "LOW_RISK"


def score_callers(records: Iterable[Mapping]) -> list[dict]:
    """Score callers from dict records with caller, receiver, imei, duration keys."""
    by: dict[str, list[Mapping]] = defaultdict(list)
    for r in records:
        by[str(r["caller"])].append(r)
    out = []
    for caller, rows in by.items():
        calls = len(rows)
        short = sum(1 for r in rows if float(r["duration"]) < SHORT_CALL_SECONDS)
        receivers = len({r["receiver"] for r in rows})
        imeis = len({r.get("imei") for r in rows if r.get("imei")})
        score, why = 0, []
        if calls >= 5 and short * 2 >= calls:
            score += 35
            why.append("more than half of calls are under 5 seconds")
        if receivers >= 10:
            score += 30
            why.append("calls 10 or more different numbers")
        if imeis >= 3:
            score += 20
            why.append("used with 3 or more different devices")
        score = min(score, 100)
        level = "HIGH" if score >= 60 else "MEDIUM" if score >= 30 else "LOW"
        out.append({"number": caller, "calls": calls, "score": score, "level": level, "reasons": why})
    return sorted(out, key=lambda x: (-x["score"], x["number"]))


if __name__ == "__main__":
    import json
    import sys

    print(json.dumps(score_callers(json.load(sys.stdin)), indent=2))
