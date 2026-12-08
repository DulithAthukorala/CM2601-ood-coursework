"""
CM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)
Renders diagrams/*.svg to PNG files (for visual checking only). Usage: python preview.py OUTDIR [name ...]
"""
import os, sys
import fitz  # PyMuPDF

HERE = os.path.dirname(os.path.abspath(__file__))
out = sys.argv[1]
os.makedirs(out, exist_ok=True)
names = sys.argv[2:] or [f[:-4] for f in os.listdir(os.path.join(HERE, "diagrams")) if f.endswith(".svg")]
for name in names:
    doc = fitz.open(os.path.join(HERE, "diagrams", name + ".svg"))
    doc[0].get_pixmap(dpi=110).save(os.path.join(out, name + ".png"))
print("rendered", len(names))
