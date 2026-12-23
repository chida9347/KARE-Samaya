"""Import CSE II XLSX and IT III XLS schedules.

Usage: python tools/import_schedules.py cse.xlsx it.xls
Requires openpyxl and xlrd for importing only.
"""
import json
import re
import sys
from pathlib import Path
import openpyxl
import xlrd

DAYS = ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday"]
OUT = Path(__file__).resolve().parents[1] / "app/src/main/assets/timetables"


def period(day, hour, value, faculty=None, venue=None):
    lines = [s.strip() for s in str(value or "").splitlines() if s.strip()]
    raw = " / ".join(lines)
    upper = raw.upper()
    if not raw or raw in ("---", "-x-"):
        kind = "free"
    elif "LUNCH" in upper:
        kind = "lunch"
    elif re.search(r"\b(?:\d{3})?(?:CSE|ADS|INT|EXS|ENT)\d{3,4}\b", upper) and not upper.startswith("SLOT"):
        kind = "lab" if "LAB" in upper.split(" / ")[0] else "class"
    elif upper.startswith("SLOT"):
        kind = "class"
    else:
        kind = "special"
    code_match = re.search(r"\b(?:\d{3})?(?:CSE|ADS|INT|EXS|ENT)\d{3,4}\b", upper)
    code = code_match.group() if code_match and not upper.startswith("SLOT") else None
    parts = raw.split(" / ")
    if len(parts) > 1 and not upper.startswith("SLOT"):
        for part in parts[1:]:
            if re.match(r"(?i)^(dr|mr|mrs|ms)\b", part):
                faculty = part
            elif part.upper() not in ("LAB", "THEORY"):
                venue = part
    name = None
    if code:
        label = re.match(re.escape(code) + r"\s*[–—-]\s*([^/]+)", raw, re.I)
        if label and len(label[1].strip()) > 2 and label[1].strip().upper() not in ("LAB", "THEORY"):
            name = label[1].strip()
    return dict(day=day, start=f"{hour:02}:00", end=f"{hour+1:02}:00",
                type=kind, code=code, name=name, faculty=faculty, room=venue, raw=raw, blockHours=1)


def save(name, dept, year, section, periods, source):
    assert len(periods) == 40, (name, len(periods))
    for i, p in enumerate(periods):
        if p["type"] == "lab":
            following = periods[i + 1] if i + 1 < len(periods) else None
            if not following or (following["day"], following["type"], following["code"]) != (p["day"], "lab", p["code"]):
                p["end"] = p["end"][:3] + "50"
    data = dict(schemaVersion=1, timetableVersion=1, department=dept, year=year,
                section=section, source=source, periods=periods)
    (OUT / (name + ".json")).write_text(json.dumps(data, indent=1, ensure_ascii=False) + "\n", encoding="utf-8")


sheet = openpyxl.load_workbook(sys.argv[1], data_only=True).active
for row in range(1, sheet.max_row + 1):
    match = re.match(r"Section\s+([\w-]+)", str(sheet.cell(row, 1).value or ""), re.I)
    if not match:
        continue
    section = match[1]
    periods = []
    for i, day in enumerate(DAYS):
        assert sheet.cell(row + 2 + i, 1).value == day
        for hour in range(9, 17):
            periods.append(period(day, hour, sheet.cell(row + 2 + i, hour - 7).value))
    save("cse-2-" + section.lower(), "CSE", 2, section, periods, "2nd_Year.xlsx")

book = xlrd.open_workbook(sys.argv[2], formatting_info=True)
for sheet in book.sheets():
    if sheet.name.strip() not in ("III-A", "III-B"):
        continue
    header = next(r for r in range(sheet.nrows) if str(sheet.cell_value(r, 0)).startswith("Day/Time"))
    subject_row = next(r for r in range(header + 6, sheet.nrows) if "Sl.No." in str(sheet.cell_value(r, 0)))
    faculty_by_code = {}
    name_by_code = {}
    for r in range(subject_row + 1, sheet.nrows):
        code = str(sheet.cell_value(r, 1)).strip()
        if re.fullmatch(r"\d+[A-Z]{3}\d{3,4}", code):
            name_by_code[code] = str(sheet.cell_value(r, 2)).strip()
            faculty = str(sheet.cell_value(r, 6)).strip()
            if faculty and faculty != "Other Department Faculties":
                faculty_by_code[code] = faculty
    def cell(r, c):
        for r0, r1, c0, c1 in sheet.merged_cells:
            if r0 <= r < r1 and c0 <= c < c1:
                return sheet.cell_value(r0, c0)
        return sheet.cell_value(r, c)
    periods = []
    for i, day in enumerate(DAYS):
        for hour in range(9, 17):
            raw = str(cell(header + 1 + i, hour - 8) or "")
            code = re.search(r"\d+[A-Z]{3}\d{3,4}", raw)
            p = period(day, hour, raw, faculty_by_code.get(code.group()) if code else None)
            if code:
                p["code"] = code.group()
                p["name"] = name_by_code.get(code.group()) or None
                venue = re.search(r"(?i)venue\s*[-: ]\s*([\w &-]+)", raw)
                if venue:
                    p["room"] = venue[1].strip()
                # Keep the published :50 end for IT periods.
                p["end"] = f"{hour:02}:50"
            periods.append(p)
    section = sheet.name.strip().split("-")[1]
    save("it-3-" + section.lower(), "IT", 3, section, periods, "Classwise Time Table-2026-2027 Even Semester.xls")
