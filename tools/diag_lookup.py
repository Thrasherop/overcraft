"""What was happening at a moment, from a server's or player's logs (owner, 2026-12-05: "I can give you a timestamp and the
logs and you can narrow it down").

    py tools/diag_lookup.py <folder or .zip> "2026-12-01 20:47"      (or "20:47:18" when the logs hold one day)
    py tools/diag_lookup.py <folder or .zip> "2026-12-01 20:47" --window 10   (minutes either side; default 5)
    py tools/diag_lookup.py <folder or .zip> --spikes                 (every spike, hang, crash and mark, biggest first)
    py tools/diag_lookup.py <folder or .zip> --bugs                   (every /bugreport, newest first, with what was written)

It reads, anywhere under the folder (or inside the zip):
  logs/overcraft/diag-*.log[.gz]   the mod's day logs: heartbeats (HB), spikes, joins, heroes, deaths, warnings
  logs/overcraft/{spike,hang,crash,mark}-*.txt   the mod's reports, with stack samples and the minute before
  logs/overcraft/bugreports/<time>-<player>/   a player's /bugreport: report.txt, server.txt, client.txt
  logs/latest.log, logs/<date>-N.log.gz   Minecraft's own log (warnings, chat, joins)
  crash-reports/crash-*.txt                Minecraft's crash reports
How the mod writes them: techniques/testing/diagnostics.md.
"""
import argparse
import datetime as dt
import gzip
import io
import os
import re
import sys
import zipfile

STAMP = re.compile(r"^(\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2})\.\d{3} ")
VANILLA = re.compile(r"^\[(\d{2}:\d{2}:\d{2})\] \[([^\]]*)/(\w+)\]: (.*)")
REPORT = re.compile(r"(spike|hang|crash|mark)-(\d{4}-\d{2}-\d{2})_(\d{2})\.(\d{2})\.(\d{2})-(server|client)\.txt$")
VCRASH = re.compile(r"crash-(\d{4}-\d{2}-\d{2})_(\d{2})\.(\d{2})\.(\d{2})-(server|client)\.txt$")
BUG = re.compile(r"((?:.*/)?bugreports/(\d{4}-\d{2}-\d{2}_\d{2}\.\d{2}\.\d{2})-[^/]+)/report\.txt$")
DAYLOG = re.compile(r"(\d{4}-\d{2}-\d{2})-\d+\.log(\.gz)?$")


class Files:
    """A folder or a zip, read the same way."""

    def __init__(self, path):
        self.zip = zipfile.ZipFile(path) if path.lower().endswith(".zip") else None
        self.root = path
        if self.zip:
            self.names = [n for n in self.zip.namelist() if not n.endswith("/")]
        else:
            self.names = []
            for d, _, fs in os.walk(path):
                for f in fs:
                    self.names.append(os.path.relpath(os.path.join(d, f), path).replace("\\", "/"))

    def raw(self, name):
        if self.zip:
            return self.zip.read(name)
        with open(os.path.join(self.root, name), "rb") as f:
            return f.read()

    def text(self, name):
        data = self.raw(name)
        if name.endswith(".gz"):
            data = gzip.decompress(data)
        return data.decode("utf-8", "replace")

    def mtime(self, name):
        if self.zip:
            return dt.datetime(*self.zip.getinfo(name).date_time)
        return dt.datetime.fromtimestamp(os.path.getmtime(os.path.join(self.root, name)))


def parse_time(s, default_date):
    for fmt in ("%Y-%m-%d %H:%M:%S", "%Y-%m-%d %H:%M", "%Y-%m-%dT%H:%M:%S", "%Y-%m-%dT%H:%M"):
        try:
            return dt.datetime.strptime(s, fmt)
        except ValueError:
            pass
    for fmt in ("%H:%M:%S", "%H:%M"):
        try:
            t = dt.datetime.strptime(s, fmt).time()
        except ValueError:
            continue
        if default_date is None:
            sys.exit("the logs hold more than one day: give the date too (\"2026-12-01 20:47\")")
        return dt.datetime.combine(default_date, t)
    sys.exit(f"can't read the time {s!r}: use \"2026-12-01 20:47\" or \"20:47:18\"")


def diag_lines(files):
    """(time, file, line) for every line of the mod's day logs."""
    for n in files.names:
        b = os.path.basename(n)
        if b.startswith("diag-") and (b.endswith(".log") or b.endswith(".log.gz")):
            for line in files.text(n).splitlines():
                m = STAMP.match(line)
                if m:
                    yield dt.datetime.strptime(m.group(1), "%Y-%m-%d %H:%M:%S"), n, line


def vanilla_lines(files):
    """(time, file, line) for Minecraft's own logs; the date comes from the file's name (latest.log: its modified time)."""
    for n in files.names:
        b = os.path.basename(n)
        m = DAYLOG.match(b)
        if m:
            day = dt.date.fromisoformat(m.group(1))
        elif b == "latest.log":
            day = files.mtime(n).date()
        else:
            continue
        prev = None
        for line in files.text(n).splitlines():
            v = VANILLA.match(line)
            if v:
                t = dt.datetime.combine(day, dt.time.fromisoformat(v.group(1)))
                # a log that runs past midnight
                if prev and t < prev - dt.timedelta(hours=12):
                    day += dt.timedelta(days=1)
                    t += dt.timedelta(days=1)
                prev = t
                yield t, n, line


def reports(files):
    """(time, kind, side, file) for the mod's reports and Minecraft's crash reports."""
    for n in files.names:
        b = os.path.basename(n)
        m = REPORT.search(b)
        if m and "overcraft" in n.replace("\\", "/"):
            t = dt.datetime.strptime(f"{m.group(2)} {m.group(3)}:{m.group(4)}:{m.group(5)}", "%Y-%m-%d %H:%M:%S")
            yield t, m.group(1), m.group(6), n
            continue
        m = VCRASH.search(b)
        if m:
            t = dt.datetime.strptime(f"{m.group(1)} {m.group(2)}:{m.group(3)}:{m.group(4)}", "%Y-%m-%d %H:%M:%S")
            yield t, "minecraft-crash", m.group(5), n


def bugs(files):
    """(time, folder, report.txt's text) for every /bugreport."""
    for n in files.names:
        m = BUG.search(n)
        if m:
            yield dt.datetime.strptime(m.group(2), "%Y-%m-%d_%H.%M.%S"), m.group(1), files.text(n)


def report_gist(text, kind):
    """The few lines of a report that say the most: its title, where the time went, the hottest frames."""
    out = []
    lines = text.splitlines()
    if kind == "minecraft-crash":
        for i, l in enumerate(lines):
            if l.startswith("Description:") or (i > 0 and lines[i - 1].startswith("Description:")) or l.startswith("\tat ") and len(out) < 14:
                out.append(l)
            if l.startswith("Overcraft diagnostics"):
                out.append(l)
        return out[:16]
    section = None
    counts = {}
    for l in lines:
        if l.startswith("=== "):
            out.append(l)
        elif l.startswith("-- "):
            section = l
            counts[section] = 0
            if any(k in l for k in ("where the", "stacks", "the exception", "state")):
                out.append(l)
        elif section and counts.get(section, 0) < 9 and any(k in section for k in ("where the", "the exception", "state")) and l.strip():
            out.append(l)
            counts[section] += 1
        elif section and "stacks" in section and counts.get(section, 0) < 24 and l.strip():
            out.append(l)
            counts[section] += 1
    return out


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("logs")
    ap.add_argument("time", nargs="?")
    ap.add_argument("--window", type=float, default=5, help="minutes either side (default 5)")
    ap.add_argument("--spikes", action="store_true", help="list every spike, hang, crash and mark")
    ap.add_argument("--bugs", action="store_true", help="list every /bugreport")
    ap.add_argument("--all", action="store_true", help="every Minecraft log line in the window, not just the notable ones")
    sys.stdout.reconfigure(encoding="utf-8")  # heroes' names (Lúcio, Torbjörn)
    a = ap.parse_args()
    files = Files(a.logs)

    if a.bugs:
        for t, folder, text in sorted(bugs(files), reverse=True):
            print(f"{folder}\n" + "".join(f"    {l}\n" for l in text.splitlines()[1:] if l.strip()))
        return

    found = sorted(reports(files))
    if a.spikes:
        rows = []
        for t, kind, side, n in found:
            head = files.text(n).splitlines()[0] if kind != "minecraft-crash" else "Minecraft crash report"
            ms = re.search(r"(\d+) ms", head)
            rows.append((int(ms.group(1)) if ms else 10**9, t, kind, side, n, head))
        for ms, t, kind, side, n, head in sorted(rows, key=lambda r: -r[0]):
            print(f"{t}  {kind:15} {side:6} {head}\n{'':22}{n}")
        return

    days = {t.date() for t, _, _ in diag_lines(files)} | {t.date() for t, _, _ in vanilla_lines(files)}
    if not a.time:
        sys.exit("give a time (\"2026-12-01 20:47\"), or --spikes; the logs cover " + ", ".join(str(d) for d in sorted(days)))
    at = parse_time(a.time, next(iter(days)) if len(days) == 1 else None)
    w = dt.timedelta(minutes=a.window)
    lo, hi = at - w, at + w
    print(f"== {at}  (+/- {a.window:g} min)\n")

    diag = [(t, n, l) for t, n, l in diag_lines(files) if lo <= t <= hi]
    beats = [x for x in diag if "] HB " in x[2]]
    print(f"-- the mod's heartbeats ({len(beats)}): a line a minute, the minute before its time --")
    for t, n, l in beats:
        print(("  >> " if abs((t - at).total_seconds()) <= 60 else "     ") + l)
    starts = [l for t, n, l in diag_lines(files) if "] START " in l and t <= at]
    if starts:
        print("\n-- the game that was running --\n     " + starts[-1])
    print(f"\n-- the mod's log ({len(diag) - len(beats)} lines) --")
    for t, n, l in diag:
        if "] HB " not in l:
            print(("  >> " if abs((t - at).total_seconds()) <= 30 else "     ") + l)

    said = [b for b in sorted(bugs(files)) if lo <= b[0] <= hi]
    print(f"\n-- players' bug reports ({len(said)}) --")
    for t, folder, text in said:
        print(f"\n  ## {folder}\n" + "".join(f"     {l}\n" for l in text.splitlines()[1:] if l.strip()), end="")

    near = [r for r in found if lo - w <= r[0] <= hi + w]
    print(f"\n-- reports near it ({len(near)}) --")
    for t, kind, side, n in near:
        print(f"\n  ## {t}  {kind} ({side})  {n}")
        for l in report_gist(files.text(n), kind):
            print("     " + l)

    notable = re.compile(r"WARN|ERROR|FATAL|joined|left the game|Stopping|Starting|Done \(|crash|<[^>]+>|was |died|kicked", re.I)
    van = [(t, n, l) for t, n, l in vanilla_lines(files) if lo <= t <= hi and (a.all or notable.search(l))]
    print(f"\n-- Minecraft's own log ({len(van)} lines{'' if a.all else ', the notable ones: --all for every line'}) --")
    for t, n, l in van:
        print(("  >> " if abs((t - at).total_seconds()) <= 30 else "     ") + l)


if __name__ == "__main__":
    main()
