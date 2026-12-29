"""Export official local CLI quota readings only. No account tokens or network listener."""
import argparse
import json
import math
import os
from pathlib import Path
import signal
import subprocess
import sys
import time


def windows(provider, data, now):
    if provider == "codex":
        bucket = (data.get("rateLimitsByLimitId") or {}).get("codex") or data.get("rateLimits") or {}
        if bucket.get("limitId") not in (None, "codex"):
            return {}
        items = [(v.get("windowDurationMins"), v.get("usedPercent"), v.get("resetsAt"))
                 for v in (bucket.get("primary"), bucket.get("secondary")) if isinstance(v, dict)]
    else:
        limits = data.get("rate_limits") or {}
        items = [(duration, limits[k].get("used_percentage"), limits[k].get("resets_at"))
                 for k, duration in (("five_hour", 300), ("seven_day", 10080))
                 if isinstance(limits.get(k), dict)]
    result = {}
    for duration, percent, reset in items:
        if type(duration) is not int or duration not in (300, 10080):
            continue
        if type(percent) not in (float, int) or not 0 <= percent <= 100:
            continue
        if type(reset) is not int or not now < reset <= now + duration * 60 + 300:
            continue
        result[str(duration)] = [math.floor(percent + 0.5), reset]
    return result


def read_codex():
    # Use stdio only, and the CLI's own login. No conversation or inference request.
    with subprocess.Popen(["codex", "app-server", "--listen", "stdio://"],
                          stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                          stderr=subprocess.DEVNULL, text=True) as proc:
        def send(obj):
            print(json.dumps(obj), file=proc.stdin, flush=True)

        def reply(seq):
            for line in proc.stdout:
                msg = json.loads(line)
                if msg.get("id") == seq:
                    if "error" in msg:
                        raise ValueError("Check codex login and connectivity")
                    return msg["result"]
            raise ValueError("Codex stopped")

        def timeout(*_):
            raise TimeoutError()

        signal.signal(signal.SIGALRM, timeout)
        signal.alarm(40)
        try:
            send({"id": 1, "method": "initialize", "params": {"clientInfo": {
                "name": "aster_usage", "title": "Aster", "version": "1.19"}}})
            reply(1)
            send({"method": "initialized"})
            send({"id": 2, "method": "account/rateLimits/read"})
            return reply(2)
        finally:
            signal.alarm(0)
            proc.terminate()
            try:
                proc.wait(timeout=3)
            except subprocess.TimeoutExpired:
                proc.kill()


def export(provider, data, dest, now):
    values = windows(provider, data, now)
    if not values:
        return False
    # Keep the same inode so an Android document grant can survive a refresh.
    dest = Path(dest).expanduser()
    if dest.name != "aster-" + provider + ".json":
        raise ValueError("Choose a dedicated Aster file")
    fd = os.open(dest, os.O_CREAT | os.O_RDWR | os.O_NOFOLLOW, 0o600)
    with os.fdopen(fd, "r+", encoding="utf-8") as out:
        if os.fstat(fd).st_nlink != 1:
            raise ValueError("Multiple links")
        old = out.read(2049)
        if old:
            prev = json.loads(old)
            if prev.get("aster") != 1 or prev.get("source") != provider:
                raise ValueError("Unrelated file")
            # Claude can redraw its status line without receiving fresh limits.
            if provider == "claude" and prev.get("windows") == values:
                return True
        out.seek(0)
        json.dump({"aster": 1, "source": provider, "at": now, "windows": values}, out)
        out.truncate()
    return True


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("provider", choices=("codex", "claude"))
    parser.add_argument("file", type=Path)
    parser.add_argument("--watch", action="store_true", help="Refresh Codex every 15 minutes while running")
    args = parser.parse_args()
    if args.provider == "claude" and args.watch:
        parser.error("Claude readings come from its status line only")
    while True:
        try:
            data = read_codex() if args.provider == "codex" else json.load(sys.stdin)
            ok = export(args.provider, data, args.file, int(time.time()))
        except (ValueError, KeyError, TypeError, AttributeError, OSError):
            ok = False
        if args.provider == "codex":
            print("Updated Codex allowance" if ok else "No current Codex reading. Check login and file path.", flush=True)
        if not args.watch:
            # Missing limits are normal on the initial Claude Code status line.
            return 0 if ok or args.provider == "claude" else 1
        time.sleep(900)


if __name__ == "__main__":
    sys.exit(main())
