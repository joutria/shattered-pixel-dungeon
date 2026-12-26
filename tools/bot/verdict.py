"""Reads what the bot wrote and fails (exit 1) on anything a player would see as broken.

python3 verdict.py OUT known.txt
- errors.txt: every error the game reported, a freeze, the bot stuck outside the game, or anything that broke while
  the bot pressed a button, used an item or tapped a cell. A line of known.txt that starts with "error:" names an
  error that is the bot's own doing (a piece of text found in its first lines).
- stdout.txt: with locks=1, two threads that take the same two locks in opposite orders (CYCLE ... END CYCLE).
- layout.txt: text or buttons cut off or off the screen. A line of known.txt that starts with "layout:" is one that
  was looked at and is fine (a piece of the line).
- summary.txt: a run that played no floor, or a window pass or a scenario that did not reach its end, did not test what it should.
"""
import os
import sys

out, known_file = sys.argv[1], sys.argv[2]
known = {"error": [], "layout": []}
for line in open(known_file, encoding="utf-8"):
    line = line.strip()
    if not line or line.startswith("#") or ":" not in line:
        continue
    kind, text = line.split(":", 1)
    if kind in known:
        known[kind].append(text.strip())

problems = []

errors = os.path.join(out, "errors.txt")
if os.path.exists(errors):
    blocks = open(errors, encoding="utf-8", errors="replace").read().split("==== ")[1:]
    for b in blocks:
        head = "\n".join(b.splitlines()[:8])
        if not any(k in head for k in known["error"]):
            problems.append("ERROR " + "\n      ".join(b.splitlines()[:16]))

stdout = os.path.join(out, "stdout.txt")
if os.path.exists(stdout):
    for part in open(stdout, encoding="utf-8", errors="replace").read().split("\nCYCLE ")[1:]:
        problems.append("CYCLE " + part.split("\nEND CYCLE")[0])

layout = os.path.join(out, "layout.txt")
if os.path.exists(layout):
    for line in open(layout, encoding="utf-8", errors="replace"):
        line = line.rstrip("\n")
        if line and not any(k in line for k in known["layout"]):
            problems.append("LAYOUT " + line)

summary = os.path.join(out, "summary.txt")
text = open(summary, encoding="utf-8").read() if os.path.exists(summary) else ""
print(text.split("\nwindow ")[0].strip() or "no summary: the bot did not finish")
if not text:
    problems.append("the bot did not finish (see stdout.txt and log.txt)")
else:
    start = open(os.path.join(out, "log.txt"), encoding="utf-8", errors="replace").readline()
    if "mode=play" in start and "floors 0," in text:
        problems.append("the bot played no floor")
    if "mode=ui" in start and "why: ui done" not in text:
        problems.append("the window pass stopped before it went through every window on its list")

    for scenario, end in (("bosses", "why: every boss"), ("abilities", "why: every ability"), ("swaps", "why: every misc item")):
        if "scenario=" + scenario in start and end not in text:
            problems.append("scenario " + scenario + " stopped before it reached its end")

if problems:
    print("\n%d problem(s):" % len(problems))
    for p in problems:
        print("  " + p)
    sys.exit(1)
print("nothing broke")
