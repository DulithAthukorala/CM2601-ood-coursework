"""
CM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)
Rebuilds every design diagram, checks design <-> code traceability and renders PNG copies for the report.
Usage:  python build_all.py            (needs PyMuPDF for the PNG step: pip install pymupdf)
Output: diagrams/*.svg + *.drawio (editable in draw.io) and diagrams/png/*.png
"""
import math
import os
import re
import subprocess
import sys

import usecase_activity
import activity_new
import class_diagram
import sequence_diagrams
from uml import save, DIAG

HERE = os.path.dirname(os.path.abspath(__file__))


def build_diagrams():
    usecase_activity.use_case_diagram()
    usecase_activity.ad_report_incident()
    usecase_activity.ad_assign_team()
    usecase_activity.ad_update_status()
    usecase_activity.ad_register_team()
    activity_new.build()
    save(class_diagram.build(), class_diagram.W, class_diagram.H, "class_diagram")
    for build in sequence_diagrams.ALL:
        build()


def solid_dashes(svg):
    """PyMuPDF ignores stroke-dasharray, so each dashed line is replaced by short solid lines.
    UML needs the dashes: include/extend, realisation, dependency, return messages, lifelines."""
    def expand(tag):
        text = tag.group(0)
        on, off = map(float, re.search(r'stroke-dasharray="([\d.]+) ([\d.]+)"', text).groups())
        if text.startswith("<line"):
            x1, y1, x2, y2 = (float(re.search(rf' {k}="([-\d.]+)"', text).group(1)) for k in ("x1", "y1", "x2", "y2"))
            points = [(x1, y1), (x2, y2)]
        else:
            points = [tuple(map(float, q.split(","))) for q in re.search(r'points="([^"]+)"', text).group(1).split()]
        d = []
        for (xa, ya), (xb, yb) in zip(points, points[1:]):
            length, pos = math.hypot(xb - xa, yb - ya), 0.0
            while pos < length:
                a, b = pos / length, min(pos + on, length) / length
                d.append(f"M{xa + (xb - xa) * a:.2f} {ya + (yb - ya) * a:.2f}L{xa + (xb - xa) * b:.2f} {ya + (yb - ya) * b:.2f}")
                pos += on + off
        return f'<path d="{"".join(d)}" fill="none" stroke="#000" stroke-width="1"/>'
    svg = re.sub(r'<(?:line|polyline)\b[^>]*stroke-dasharray[^>]*>', expand, svg)
    if "stroke-dasharray" in svg:
        raise ValueError("a dashed shape was not converted")
    return svg


def render_png(dpi=150):
    import fitz  # PyMuPDF
    out = os.path.join(DIAG, "png")
    os.makedirs(out, exist_ok=True)
    count = 0
    for f in sorted(os.listdir(DIAG)):
        if f.endswith(".svg"):
            with open(os.path.join(DIAG, f), encoding="utf-8") as source:
                svg = solid_dashes(source.read())
            doc = fitz.open(stream=svg.encode("utf-8"), filetype="svg")
            doc[0].get_pixmap(dpi=dpi).save(os.path.join(out, f[:-4] + ".png"))
            count += 1
    return count


if __name__ == "__main__":
    build_diagrams()
    svgs = [f for f in os.listdir(DIAG) if f.endswith(".svg")]
    print(f"generated {len(svgs)} diagrams (SVG + draw.io)")
    check = subprocess.run([sys.executable, os.path.join(HERE, "trace_check.py")], cwd=HERE)
    if check.returncode != 0:
        sys.exit("trace check failed")
    print(f"rendered {render_png()} PNG files to diagrams/png")
