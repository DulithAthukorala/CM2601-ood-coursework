"""
CM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)
Rebuilds every design diagram, checks design <-> code traceability and renders PNG copies for the report.
Usage:  python build_all.py            (needs PyMuPDF for the PNG step: pip install pymupdf)
Output: diagrams/*.svg + *.drawio (editable in draw.io) and diagrams/png/*.png
"""
import os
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


def render_png(dpi=200):
    import fitz  # PyMuPDF
    out = os.path.join(DIAG, "png")
    os.makedirs(out, exist_ok=True)
    count = 0
    for f in sorted(os.listdir(DIAG)):
        if f.endswith(".svg"):
            doc = fitz.open(os.path.join(DIAG, f))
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
