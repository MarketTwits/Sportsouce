"""Summarize one benchmark process: adb logcat --pid=... -d -v raw -s SauceImages:D | python3 image_report.py."""
import collections
import json
import statistics
import sys


def summary(samples):
    return {"count": len(samples), "median_ms": statistics.median(samples) / 1000 if samples else None}


def restorations(timeline):
    """Follow only unfinished visible slots from each validated reconnection."""
    visible = set()
    offline = False
    samples = []
    waiting = set()
    for at, event, fields in sorted(timeline, key=lambda row: row[0]):
        if event == "connection":
            if fields["online"] == "false":
                offline = True
                waiting.clear()
            elif offline:
                offline = False
                waiting = visible.copy()
                start = at
                samples.append(dict(generation=int(fields["generation"]), visible=len(waiting),
                                    left=0, final_ms=[]))
        elif event == "visible":
            visible.add(fields["slot"])
        elif event in ("final", "left"):
            slot = fields["slot"]
            visible.discard(slot)
            if slot in waiting:
                waiting.remove(slot)
                if event == "left":
                    samples[-1]["left"] += 1
                else:
                    samples[-1]["final_ms"].append((at - start) / 1000)
    for sample in samples:
        times = sample["final_ms"]
        sample["unfinished"] = sample["visible"] - sample["left"] - len(times)
        sample["loaded_by_s"] = {str(s): sum(ms <= s * 1000 for ms in times) for s in (1, 3, 6, 15, 30)}
    return samples


def report(lines):
    timeline = []
    counts = collections.Counter()
    sources = collections.Counter()
    durations = collections.defaultdict(list)
    slots = set()
    variants = {}
    transfers = collections.Counter()
    sizes = collections.Counter()
    cancelled = collections.Counter()
    lost = collections.Counter()
    status = collections.Counter()
    consumers = set()
    pending = set()
    total_bytes = cancelled_bytes = 0
    for line in lines:
        if not line.strip() or line.startswith("---------"):
            continue
        event, *tokens = line.split()
        fields = dict(token.split("=", 1) for token in tokens)
        if event in ("connection", "visible", "final", "left") and "at_us" in fields:
            timeline.append((int(fields["at_us"]), event, fields))
        counts[event] += 1
        if "us" in fields:
            durations[event].append(int(fields["us"]))
        if event == "request":
            variants[fields["id"]] = fields["key"]
            if fields["slot"] != "0":
                consumers.add(fields["slot"])
            pending.add(fields["id"])
        elif event == "result":
            pending.discard(fields["id"])
            sources[fields["source"]] += 1
        elif event == "network":
            key = variants.get(fields["id"], "unknown")
            transfers[key] += 1
            status[fields["code"]] += 1
            sizes[key] += int(fields["bytes"])
            total_bytes += int(fields["bytes"])
            if fields["outcome"] == "cancel":
                cancelled[key] += 1
                lost[key] += int(fields["bytes"])
                cancelled_bytes += int(fields["bytes"])
            if int(fields["headers_us"]) >= 0:
                durations["headers"].append(int(fields["headers_us"]))
        elif event == "visible":
            slots.add(fields["slot"])
        elif event in ("final", "left"):
            slots.discard(fields["slot"])
    if not counts["request"]:
        raise ValueError("No image requests. Check the benchmark build, PID and log tag.")
    return {
        "requests": counts["request"], "variants": len(set(variants.values())), "consumers": len(consumers),
        "restorations": restorations(timeline),
        "sources": dict(sources), "unfinished_requests": len(pending),
        "transfers": counts["network"], "body_bytes": total_bytes, "cancelled_body_bytes": cancelled_bytes,
        "status_codes": dict(status),
        "repeated_transfers": [
            {"key": key, "attempts": transfers[key], "bytes": sizes[key],
             "cancellations": cancelled[key], "cancelled_bytes": lost[key]}
            for key in sorted(transfers, key=lambda k: (lost[k], sizes[k], transfers[k]), reverse=True)
            if transfers[key] > 1
        ],
        "visible_entries": counts["visible"], "left_before_final": counts["left"],
        "still_visible_without_final": len(slots),
        "durations": {name: summary(durations[name])
                      for name in ("headers", "network", "decode", "first", "final", "queue", "dns", "tls", "response_wait", "ttfb")},
    }


if __name__ == "__main__":
    print(json.dumps(report(sys.stdin), indent=2))
