"""Offline checks for the optional Linux exporter. No accounts or provider requests."""
import json
from pathlib import Path
import tempfile
import sys
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "tools"))
from aster_usage import export, windows

now = 1800000000
codex = {"rateLimits": {"primary": {"usedPercent": 13, "windowDurationMins": 15, "resetsAt": now+111}},
         "rateLimitsByLimitId": {"codex": {
            "primary": {"usedPercent": 42, "windowDurationMins": 300, "resetsAt": now+500},
            "secondary": {"usedPercent": 55, "windowDurationMins": 10080, "resetsAt": now+9000}}}}
claude = {"cwd": "private", "session_id": "private", "rate_limits": {
    "five_hour": {"used_percentage": 20.5, "resets_at": now+90},
    "seven_day": {"used_percentage": 0, "resets_at": now+9000}}}
assert windows("codex", codex, now)=={"300":[42,now+500],"10080":[55,now+9000]}
assert not windows("codex", {"rateLimits":codex["rateLimits"]}, now)
assert not windows("codex", {"rateLimits":{"limitId":"other",**codex["rateLimitsByLimitId"]["codex"]}}, now)
assert windows("claude", claude, now)=={"300":[21,now+90],"10080":[0,now+9000]}
assert not windows("claude", {}, now)
assert not windows("claude", claude, now+9999)
with tempfile.TemporaryDirectory() as d:
    dest = Path(d)/"aster-claude.json"
    assert export("claude",claude,dest,now)
    inode = dest.stat().st_ino
    assert "private" not in dest.read_text()
    assert export("claude",claude,dest,now+1) and json.loads(dest.read_text())["at"]==now
    assert not export("claude",{},dest,now+2) and json.loads(dest.read_text())["at"]==now
    claude["rate_limits"]["five_hour"]["used_percentage"]=60
    assert export("claude",claude,dest,now+3) and json.loads(dest.read_text())["at"]==now+3
    assert inode==dest.stat().st_ino
print("Verified CLI windows, units, stale data, status redraws and private metadata exclusion")
