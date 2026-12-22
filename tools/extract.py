import openpyxl, pdfplumber, re, json, sys, os
XLSX, PDF, OUT = sys.argv[1:4]
DAYS = ["Monday","Tuesday","Wednesday","Thursday","Friday"]
TIMES = ["09:00","10:00","11:00","12:00","13:00","14:00","15:00","16:00","17:00"]

def period(day, i, raw, span=1):
    t = " ".join((raw or "").split())
    codes = re.findall(r"\d{0,3}[A-Z]{3}\d{3,4}", t)
    lab = bool(re.search(r"LAB|_P\b| P\b|Lab", t))
    if "Lunch" in t: kind = "lunch"
    elif t in ("", "---", "-x-"): kind = "free"
    elif codes: kind = "lab" if lab else "class"
    else: kind = "special"
    room = re.search(r"(\d{3,5}(-[A-Z])?|[A-Za-z]+ Lab)$", t)
    fac = re.search(r"(Dr|Mr|Mrs|Ms)\b\.?.*?(?= \d{3,5}| [A-Za-z]+ Lab$|$)", t)
    return {"day": day, "start": TIMES[i], "end": TIMES[i+1], "type": kind,
            "code": codes[0] if codes else None, "faculty": fac.group(0) if fac else None,
            "room": room.group(1) if room and codes else None, "raw": t,
            "blockHours": span}

def save(dept, year, sec, periods, source):
    name = f"{dept}-{year}-{sec}".lower().replace(" ", "")
    json.dump({"schemaVersion": 1, "timetableVersion": 1, "department": dept, "year": year,
               "section": sec, "source": source, "periods": periods},
              open(f"{OUT}/{name}.json", "w"), indent=1)
    print(name, len(periods), end="; ")

wb = openpyxl.load_workbook(XLSX, data_only=True)
for ws in wb:
    for r in range(1, ws.max_row+1):
        m = re.match(r"Section (\S+)", str(ws.cell(r,1).value or ""))
        if not m: continue
        ps = []
        for row in range(r+2, r+7):
            day = ws.cell(row,1).value.strip()
            assert day in DAYS, (m[1], day)
            for c in range(2, 10):
                v = ws.cell(row,c).value
                for g in ws.merged_cells.ranges:
                    if ws.cell(row,c).coordinate in g: v = ws.cell(g.min_row, g.min_col).value
                ps.append(period(day, c-2, v))
        save("CSE", 3, m[1], ps, "3rd_Year.xlsx")

with pdfplumber.open(PDF) as pdf:
    for n, page in enumerate(pdf.pages, 1):
        text = page.extract_text() or ""
        m = re.search(r"^(II|III) Year ([A-H]) Sec", text, re.M)
        slot = re.search(r"^(Slot \d)", text, re.M)
        if not (m or slot): continue
        tb = page.find_tables()[0]
        cx = [(w["x0"]+w["x1"])/2 for w in page.extract_words() if re.fullmatch("\\d+:00–\\d+:00", w["text"])]
        assert len(cx) == 9 - 1, (n, len(cx))
        ps = []
        for row in tb.rows:
            boxes = [c for c in row.cells if c]
            day = (page.crop(boxes[0]).extract_text() or "").strip()
            if day not in DAYS: continue
            for box in boxes[1:]:
                hrs = [i for i, x in enumerate(cx) if box[0] < x < box[2]]
                v = page.crop(box).extract_text()
                ps += [period(day, i, v, len(hrs)) for i in hrs]
        assert len(ps) == 40, (n, len(ps))
        if m: save("ECE", 2 if m[1]=="II" else 3, m[2], ps, f"PDF page {n}")
        else: save("ECE", "elective", slot[1], ps, f"PDF page {n}")
