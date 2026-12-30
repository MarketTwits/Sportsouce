"""Write a shareable failure index. The adjacent full log and xcresult are private."""
import re
import sys
from pathlib import Path


def summarize(log):
    first = None
    tests = []
    with log.open(errors="replace") as stream:
        for index, line in enumerate(stream, 1):
            test = re.search(r"^Test Case '-\[[\w.]+ (\w+)\]' (passed|failed)", line)
            if test:
                tests.append(" ".join(test.groups()))
            if first is None and re.search(r"error:|^e: |^FAILURE:| failed \(|\*\* .* FAILED", line):
                # Copy only file names and positions. Even assertion text can contain guest data.
                match = re.search(r"([\w.-]+\.(?:swift|kt|kts|py|sh|xcconfig)):(\d+)", line)
                location = f"{match[1]}:{match[2]}" if match else "build or test failure"
                first = f"First error at line {index} ({location})"
    report = "\n".join([first or "Check local log for failure details", *tests]) + "\n"
    log.with_suffix(".summary.txt").write_text(report)
    print("error: " + report.splitlines()[0], file=sys.stderr)


if __name__ == "__main__":
    summarize(Path(sys.argv[1]))
