"""
Builds the CM2601 interim submission:
  diagrams/*.drawio  -> editable in draw.io (app.diagrams.net)
  diagrams/*.svg     -> plain renders used in the PDF
  interim.html       -> the document
  <RGU_ID>.pdf       -> final submission (printed with headless Chrome)

Usage:  python build.py --id 1234567 --name "Your Name"
"""
import argparse, math, os, subprocess, html
from xml.sax.saxutils import escape

HERE = os.path.dirname(os.path.abspath(__file__))
DIAG = os.path.join(HERE, "diagrams")
os.makedirs(DIAG, exist_ok=True)

FONT = "Helvetica, Arial, sans-serif"

# --------------------------------------------------------------------------
# tiny diagram model
# --------------------------------------------------------------------------
class Diagram:
    def __init__(self, name):
        self.name = name
        self.nodes = {}      # id -> dict
        self.order = []
        self.edges = []

    def node(self, nid, kind, x, y, w, h, label="", **kw):
        n = dict(id=nid, kind=kind, x=x, y=y, w=w, h=h, label=label, **kw)
        self.nodes[nid] = n
        self.order.append(nid)
        return n

    # centre-based helpers
    def c(self, nid, kind, cx, cy, w, h, label="", **kw):
        return self.node(nid, kind, cx - w / 2, cy - h / 2, w, h, label, **kw)

    def edge(self, src, tgt, kind, label="", pts=None, lpos=0.5, **kw):
        self.edges.append(dict(src=src, tgt=tgt, kind=kind, label=label,
                               pts=pts or [], lpos=lpos, **kw))


def centre(n):
    return n["x"] + n["w"] / 2, n["y"] + n["h"] / 2


def perimeter(n, toward):
    """point on node outline on the line from its centre toward `toward`"""
    cx, cy = centre(n)
    dx, dy = toward[0] - cx, toward[1] - cy
    if dx == 0 and dy == 0:
        return cx, cy
    a, b = n["w"] / 2, n["h"] / 2
    k = n["kind"]
    if k in ("usecase", "initial", "final"):
        t = 1 / math.sqrt((dx / a) ** 2 + (dy / b) ** 2)
    elif k in ("decision",):
        t = 1 / (abs(dx) / a + abs(dy) / b)
    else:  # rect-like: action, actor
        tx = a / abs(dx) if dx else float("inf")
        ty = b / abs(dy) if dy else float("inf")
        t = min(tx, ty)
    return cx + dx * t, cy + dy * t


def route(d, e):
    s, t = d.nodes[e["src"]], d.nodes[e["tgt"]]
    pts = e["pts"]
    p0 = perimeter(s, pts[0] if pts else centre(t))
    p1 = perimeter(t, pts[-1] if pts else centre(s))
    sp = e.get("tspace", 0)
    if sp:
        px, py = pts[-1] if pts else p0
        L = math.hypot(p1[0] - px, p1[1] - py)
        p1 = (p1[0] - (p1[0] - px) / L * sp, p1[1] - (p1[1] - py) / L * sp)
    return [p0] + list(pts) + [p1]


def point_along(poly, f):
    segs = [(poly[i], poly[i + 1]) for i in range(len(poly) - 1)]
    lens = [math.hypot(b[0] - a[0], b[1] - a[1]) for a, b in segs]
    target = sum(lens) * f
    for (a, b), L in zip(segs, lens):
        if target <= L and L > 0:
            r = target / L
            return a[0] + (b[0] - a[0]) * r, a[1] + (b[1] - a[1]) * r
        target -= L
    return poly[-1]

# --------------------------------------------------------------------------
# SVG renderer (draw.io default look: black 1px, white fill, Helvetica 12)
# --------------------------------------------------------------------------
def svg_text(cx, cy, label, size=12, bold=False, anchor="middle"):
    lines = label.split("\n")
    lh = size + 2
    y0 = cy - (len(lines) - 1) * lh / 2 + size * 0.35
    fw = ' font-weight="bold"' if bold else ""
    out = []
    for i, ln in enumerate(lines):
        out.append(f'<text x="{cx:.1f}" y="{y0 + i * lh:.1f}" font-family="{FONT}" '
                   f'font-size="{size}" text-anchor="{anchor}"{fw} fill="#000">{escape(ln)}</text>')
    return "\n".join(out)


def render_svg(d, W, H):
    o = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">',
         f'<rect x="0" y="0" width="{W}" height="{H}" fill="#fff"/>']
    S = 'stroke="#000" stroke-width="1"'
    for nid in d.order:
        n = d.nodes[nid]
        x, y, w, h, k = n["x"], n["y"], n["w"], n["h"], n["kind"]
        cx, cy = x + w / 2, y + h / 2
        if k == "boundary":
            o.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="none" {S}/>')
            o.append(svg_text(cx, y + 18, n["label"], bold=True))
        elif k == "lane":
            o.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="#fff" {S}/>')
            o.append(f'<line x1="{x}" y1="{y + 30}" x2="{x + w}" y2="{y + 30}" {S}/>')
            o.append(svg_text(cx, y + 15, n["label"], bold=True))
        elif k == "usecase":
            o.append(f'<ellipse cx="{cx}" cy="{cy}" rx="{w / 2}" ry="{h / 2}" fill="#fff" {S}/>')
            o.append(svg_text(cx, cy, n["label"]))
        elif k == "actor":
            hr = h / 8
            hy = y + hr
            o.append(f'<circle cx="{cx}" cy="{hy}" r="{hr}" fill="#fff" {S}/>')
            o.append(f'<line x1="{cx}" y1="{y + 2 * hr}" x2="{cx}" y2="{y + h * 2 / 3}" {S}/>')
            o.append(f'<line x1="{x}" y1="{y + h / 3}" x2="{x + w}" y2="{y + h / 3}" {S}/>')
            o.append(f'<line x1="{cx}" y1="{y + h * 2 / 3}" x2="{x}" y2="{y + h}" {S}/>')
            o.append(f'<line x1="{cx}" y1="{y + h * 2 / 3}" x2="{x + w}" y2="{y + h}" {S}/>')
            o.append(svg_text(cx, y + h + 12, n["label"]))
        elif k == "action":
            r = min(w, h) * 0.4 / 2 * 2 * 0.5
            o.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r:.1f}" ry="{r:.1f}" fill="#fff" {S}/>')
            o.append(svg_text(cx, cy, n["label"]))
        elif k == "decision":
            o.append(f'<polygon points="{cx},{y} {x + w},{cy} {cx},{y + h} {x},{cy}" fill="#fff" {S}/>')
        elif k == "initial":
            o.append(f'<circle cx="{cx}" cy="{cy}" r="{w / 2}" fill="#000" {S}/>')
        elif k == "final":
            o.append(f'<circle cx="{cx}" cy="{cy}" r="{w / 2}" fill="#fff" {S}/>')
            o.append(f'<circle cx="{cx}" cy="{cy}" r="{w / 2 - 5}" fill="#000" stroke="none"/>')
    for e in d.edges:
        poly = route(d, e)
        k = e["kind"]
        dash = ' stroke-dasharray="3 3"' if k in ("include", "extend") else ""
        line_pts = list(poly)
        (ax, ay), (bx, by) = poly[-2], poly[-1]
        L = math.hypot(bx - ax, by - ay) or 1
        ux, uy = (bx - ax) / L, (by - ay) / L
        head = ""
        if k == "generalization":
            sz = 12
            base = (bx - ux * sz, by - uy * sz)
            px, py = -uy * sz * 0.55, ux * sz * 0.55
            head = (f'<polygon points="{bx:.1f},{by:.1f} {base[0] + px:.1f},{base[1] + py:.1f} '
                    f'{base[0] - px:.1f},{base[1] - py:.1f}" fill="#fff" {S}/>')
            line_pts[-1] = base
        elif k in ("flow", "include", "extend"):
            sz = 10 if k != "flow" else 8
            back = (bx - ux * sz, by - uy * sz)
            px, py = -uy * sz * 0.5, ux * sz * 0.5
            head = (f'<polyline points="{back[0] + px:.1f},{back[1] + py:.1f} {bx:.1f},{by:.1f} '
                    f'{back[0] - px:.1f},{back[1] - py:.1f}" fill="none" {S}/>')
        pts = " ".join(f"{px:.1f},{py:.1f}" for px, py in line_pts)
        o.append(f'<polyline points="{pts}" fill="none" {S}{dash}/>')
        if head:
            o.append(head)
        if e["label"]:
            lx, ly = point_along(poly, e["lpos"])
            ox, oy = e.get("loff", (0, 0))
            lx, ly = lx + ox, ly + oy
            lines = e["label"].split("\n")
            tw = max(len(s) for s in lines) * 6.0 + 6
            th = len(lines) * 13 + 2
            o.append(f'<rect x="{lx - tw / 2:.1f}" y="{ly - th / 2:.1f}" width="{tw:.1f}" height="{th:.1f}" fill="#fff"/>')
            o.append(svg_text(lx, ly, e["label"], size=11))
    o.append("</svg>")
    return "\n".join(o)

# --------------------------------------------------------------------------
# draw.io writer
# --------------------------------------------------------------------------
STYLES = {
    "boundary": "rounded=0;whiteSpace=wrap;html=1;fillColor=none;verticalAlign=top;fontStyle=1;",
    "lane": "swimlane;html=1;startSize=30;whiteSpace=wrap;",
    "usecase": "ellipse;whiteSpace=wrap;html=1;",
    "actor": "shape=umlActor;verticalLabelPosition=bottom;verticalAlign=top;html=1;outlineConnect=0;",
    "action": "rounded=1;whiteSpace=wrap;html=1;arcSize=40;",
    "decision": "rhombus;whiteSpace=wrap;html=1;",
    "initial": "ellipse;html=1;shape=startState;fillColor=#000000;strokeColor=#000000;",
    "final": "ellipse;html=1;shape=endState;fillColor=#000000;strokeColor=#000000;",
}
ESTYLES = {
    "assoc": "endArrow=none;html=1;rounded=0;",
    "include": "endArrow=open;endSize=10;dashed=1;html=1;rounded=0;",
    "extend": "endArrow=open;endSize=10;dashed=1;html=1;rounded=0;",
    "generalization": "endArrow=block;endFill=0;endSize=12;html=1;rounded=0;",
    "flow": "endArrow=open;endSize=8;html=1;rounded=0;",
}


def q(s):
    return escape(s, {'"': "&quot;"})


def write_drawio(d, W, H):
    o = ['<mxfile host="Electron">',
         f'  <diagram name="{q(d.name)}" id="{q(d.name.replace(" ", "_"))}">',
         f'    <mxGraphModel dx="{W}" dy="{H}" grid="1" gridSize="10" guides="1" tooltips="1" connect="1" '
         f'arrows="1" fold="1" page="1" pageScale="1" pageWidth="{W}" pageHeight="{H}" math="0" shadow="0">',
         '      <root>', '        <mxCell id="0" />', '        <mxCell id="1" parent="0" />']
    for nid in d.order:
        n = d.nodes[nid]
        val = q(n["label"].replace("\n", "<br>"))
        o.append(f'        <mxCell id="{nid}" value="{val}" style="{STYLES[n["kind"]]}" vertex="1" parent="1">')
        o.append(f'          <mxGeometry x="{n["x"]:.0f}" y="{n["y"]:.0f}" width="{n["w"]:.0f}" '
                 f'height="{n["h"]:.0f}" as="geometry" />')
        o.append('        </mxCell>')
    for i, e in enumerate(d.edges):
        st = ESTYLES[e["kind"]]
        if e.get("tspace"):
            st += f'targetPerimeterSpacing={e["tspace"]};'
        val = q(e["label"].replace("\n", "<br>"))
        o.append(f'        <mxCell id="e{i}" value="{val}" style="{st}" edge="1" parent="1" '
                 f'source="{e["src"]}" target="{e["tgt"]}">')
        gx = (e["lpos"] - 0.5) * 2
        o.append(f'          <mxGeometry x="{gx:.2f}" relative="1" as="geometry">')
        if e.get("loff"):
            o.append(f'            <mxPoint x="{e["loff"][0]}" y="{e["loff"][1]}" as="offset" />')
        if e["pts"]:
            o.append('            <Array as="points">')
            for px, py in e["pts"]:
                o.append(f'              <mxPoint x="{px:.0f}" y="{py:.0f}" />')
            o.append('            </Array>')
        o.append('          </mxGeometry>')
        o.append('        </mxCell>')
    o += ['      </root>', '    </mxGraphModel>', '  </diagram>', '</mxfile>']
    return "\n".join(o)


def save(d, W, H, fname):
    with open(os.path.join(DIAG, fname + ".svg"), "w", encoding="utf-8") as f:
        f.write(render_svg(d, W, H))
    with open(os.path.join(DIAG, fname + ".drawio"), "w", encoding="utf-8") as f:
        f.write(write_drawio(d, W, H))

# --------------------------------------------------------------------------
# 1. Use case diagram
# --------------------------------------------------------------------------
def use_case_diagram():
    d = Diagram("Use Case Diagram")
    d.node("sys", "boundary", 250, 20, 560, 830, "Urban Wildlife Rescue Coordination System")
    MX, SX, UW, UH = 440, 680, 170, 50
    rows = {
        "report": ("Report Incident", 90), "view": ("View Incident", 190),
        "register": ("Register Rescue\nTeam", 290), "search": ("Search Available\nTeams", 390),
        "assign": ("Assign Rescue\nTeam", 490), "pending": ("Keep Incident\nPending", 590),
        "update": ("Update Incident\nStatus", 690), "report_gen": ("Generate Rescue\nReport", 790),
    }
    for k, (lbl, y) in rows.items():
        if k == "assign":   # base use case declares its extension point (UML 2)
            d.c(k, "usecase", MX, y, 190, 66, "Assign Rescue Team\n--------------------\nextension points:\nno suitable team")
        else:
            d.c(k, "usecase", MX, y, UW, UH, lbl)
    d.c("assess", "usecase", SX, 90, UW, UH, "Assess Incident\nPriority")

    d.node("reporter", "actor", 100, 60, 30, 60, "Reporter")
    d.node("public", "actor", 45, 200, 30, 60, "Member of Public")
    d.node("staff", "actor", 155, 200, 30, 60, "Staff Member")
    d.node("team", "actor", 100, 410, 30, 60, "Rescue Team")
    d.node("coord", "actor", 860, 410, 30, 60, "Rescue Coordinator")

    d.edge("public", "reporter", "generalization", pts=[(60, 175), (115, 175)], tspace=20)
    d.edge("staff", "reporter", "generalization", pts=[(170, 175), (115, 175)], tspace=20)
    d.edge("reporter", "report", "assoc")
    d.edge("team", "view", "assoc")
    d.edge("team", "update", "assoc")
    for k in ("view", "register", "search", "assign", "update", "report_gen"):
        d.edge("coord", k, "assoc")
    d.edge("report", "assess", "include", "«include»")
    d.edge("assign", "search", "include", "«include»")
    d.edge("pending", "assign", "extend", "«extend»\n[no suitable team]")
    save(d, 950, 870, "use_case_diagram")

# --------------------------------------------------------------------------
# 2. Activity diagrams (actor lane + System lane)
# --------------------------------------------------------------------------
L0, L1, MAIN, SIDE = 135, 0, 400, 590   # centre x positions


def lanes(d, actor, height):
    d.node("lane0", "lane", 20, 20, 230, height, actor)
    d.node("lane1", "lane", 250, 20, 440, height, "System")


def act(d, nid, cx, cy, label):
    lines = label.split("\n")
    w = max(150, max(len(s) for s in lines) * 6.6 + 20)
    h = 40 if len(lines) == 1 else 16 + 14 * len(lines)
    d.c(nid, "action", cx, cy, w, h, label)


def dec(d, nid, cx, cy):
    d.c(nid, "decision", cx, cy, 40, 40)


def start(d, cx, cy, nid="start"):
    d.c(nid, "initial", cx, cy, 30, 30)


def end(d, cx, cy, nid="end"):
    d.c(nid, "final", cx, cy, 30, 30)


def zig(d, a, b):
    """orthogonal flow: down from a, across, down into b"""
    na, nb = d.nodes[a], d.nodes[b]
    ax, _ = centre(na)
    bx, _ = centre(nb)
    ym = (na["y"] + na["h"] + nb["y"]) / 2
    d.edge(a, b, "flow", pts=[(ax, ym), (bx, ym)])


def ad_report_incident():
    d = Diagram("Activity - Report Incident")
    lanes(d, "Reporter", 1080)
    start(d, L0, 70)
    act(d, "a1", L0, 130, "Select Report Incident")
    act(d, "s1", MAIN, 130, "Display incident\nreport form")
    dec(d, "m0", L0, 205)
    act(d, "a2", L0, 290, "Enter animal type,\ncondition, location,\nnumber of animals,\ndanger, requirements\nand contact details")
    act(d, "a3", L0, 385, "Submit report")
    act(d, "s2", MAIN, 385, "Validate incident details")
    dec(d, "d1", MAIN, 455)
    act(d, "e1", SIDE, 455, "Display error and\nhighlight invalid fields")
    dec(d, "m2", MAIN, 520)
    act(d, "s3", MAIN, 585, "Generate unique\nincident ID")
    dec(d, "d2", MAIN, 655)
    act(d, "s4", MAIN, 725, "Calculate priority score\nand category")
    act(d, "s5", MAIN, 795, "Set status to\nPending Assignment")
    act(d, "s6", MAIN, 865, "Save incident to CSV file")
    dec(d, "d3", MAIN, 935)
    act(d, "e3", SIDE, 935, "Display file error and\nkeep incident in memory")
    end(d, SIDE, 1005, "end2")
    act(d, "s7", MAIN, 1005, "Display incident ID\nand priority category")
    end(d, MAIN, 1065)

    d.edge("start", "a1", "flow")
    d.edge("a1", "s1", "flow")
    zig(d, "s1", "m0")
    d.edge("m0", "a2", "flow")
    d.edge("a2", "a3", "flow")
    d.edge("a3", "s2", "flow")
    d.edge("s2", "d1", "flow")
    d.edge("d1", "e1", "flow", "[invalid]", lpos=0.5, loff=(0, -10))
    d.edge("e1", "m0", "flow", pts=[(SIDE, 205)])
    d.edge("d1", "m2", "flow", "[valid]", lpos=0.45)
    d.edge("m2", "s3", "flow")
    d.edge("s3", "d2", "flow")
    d.edge("d2", "m2", "flow", "[ID already exists]", pts=[(530, 655), (530, 520)], lpos=0.2)
    d.edge("d2", "s4", "flow", "[unique]", lpos=0.45)
    d.edge("s4", "s5", "flow")
    d.edge("s5", "s6", "flow")
    d.edge("s6", "d3", "flow")
    d.edge("d3", "e3", "flow", "[write failed]", lpos=0.5, loff=(0, -10))
    d.edge("e3", "end2", "flow")
    d.edge("d3", "s7", "flow", "[saved]", lpos=0.45)
    d.edge("s7", "end", "flow")
    save(d, 710, 1120, "activity_report_incident")


def ad_assign_team():
    d = Diagram("Activity - Assign Rescue Team")
    lanes(d, "Rescue Coordinator", 1120)
    start(d, L0, 70)
    act(d, "c1", L0, 130, "Select Assign\nRescue Team")
    act(d, "s1", MAIN, 130, "Display pending incidents\n(Critical first)")
    act(d, "c2", L0, 210, "Select an incident")
    act(d, "s2", MAIN, 295, "Search teams by animal\ntype, skills, equipment,\navailability and workload")
    dec(d, "d1", MAIN, 375)
    act(d, "p1", SIDE, 375, "Keep incident as\nPending Assignment\nand notify coordinator")
    end(d, SIDE, 450, "end2")
    act(d, "s3", MAIN, 445, "Display ranked\nsuitable teams")
    dec(d, "m0", L0, 525)
    act(d, "c3", L0, 590, "Select a team")
    act(d, "s4", MAIN, 670, "Check team availability\nand workload")
    dec(d, "m1", SIDE, 670)
    dec(d, "d2", MAIN, 740)
    act(d, "e2", SIDE, 740, "Display team\nunavailable error")
    dec(d, "d3", MAIN, 810)
    act(d, "e3", SIDE, 810, "Display missing\nequipment error")
    act(d, "s5", MAIN, 890, "Assign team, set incident\nto Assigned and increase\nteam workload")
    act(d, "s6", MAIN, 970, "Save assignment to CSV file")
    act(d, "s7", MAIN, 1030, "Display confirmation")
    end(d, MAIN, 1095)

    d.edge("start", "c1", "flow")
    d.edge("c1", "s1", "flow")
    zig(d, "s1", "c2")
    zig(d, "c2", "s2")
    d.edge("s2", "d1", "flow")
    d.edge("d1", "p1", "flow", "[no suitable team]", lpos=0.5, loff=(0, -10))
    d.edge("p1", "end2", "flow")
    d.edge("d1", "s3", "flow", "[teams found]", lpos=0.45)
    zig(d, "s3", "m0")
    d.edge("m0", "c3", "flow")
    zig(d, "c3", "s4")
    d.edge("s4", "d2", "flow")
    d.edge("d2", "e2", "flow", "[unavailable]", lpos=0.5, loff=(0, -10))
    d.edge("e2", "m1", "flow")
    d.edge("d2", "d3", "flow", "[available]", lpos=0.45)
    d.edge("d3", "e3", "flow", "[no equipment]", lpos=0.5, loff=(0, -10))
    d.edge("e3", "m1", "flow", pts=[(675, 810), (675, 670)])
    d.edge("m1", "m0", "flow", pts=[(SIDE, 525)])
    d.edge("d3", "s5", "flow", "[has equipment]", lpos=0.4)
    d.edge("s5", "s6", "flow")
    d.edge("s6", "s7", "flow")
    d.edge("s7", "end", "flow")
    save(d, 710, 1160, "activity_assign_rescue_team")


def ad_update_status():
    d = Diagram("Activity - Update Incident Status")
    lanes(d, "Rescue Team", 1025)
    start(d, L0, 70)
    act(d, "t1", L0, 130, "Select Update\nIncident Status")
    act(d, "s1", MAIN, 130, "Display incidents assigned\nto the team")
    act(d, "t2", L0, 210, "Select an incident")
    act(d, "s2", MAIN, 290, "Display current status\nand allowed statuses")
    dec(d, "m0", L0, 370)
    act(d, "t3", L0, 435, "Select new status")
    act(d, "s3", MAIN, 515, "Validate status change")
    dec(d, "d1", MAIN, 585)
    act(d, "e1", SIDE, 585, "Display invalid\nstatus error")
    act(d, "s4", MAIN, 655, "Update incident status")
    dec(d, "d2", MAIN, 725)
    act(d, "s5", SIDE, 725, "Reduce team workload\nand set team Available")
    dec(d, "m1", MAIN, 805)
    act(d, "s6", MAIN, 875, "Save change to CSV file")
    act(d, "s7", MAIN, 935, "Display confirmation")
    end(d, MAIN, 1000)

    d.edge("start", "t1", "flow")
    d.edge("t1", "s1", "flow")
    zig(d, "s1", "t2")
    zig(d, "t2", "s2")
    zig(d, "s2", "m0")
    d.edge("m0", "t3", "flow")
    zig(d, "t3", "s3")
    d.edge("s3", "d1", "flow")
    d.edge("d1", "e1", "flow", "[invalid change]", lpos=0.5, loff=(0, -10))
    d.edge("e1", "m0", "flow", pts=[(SIDE, 370)])
    d.edge("d1", "s4", "flow", "[valid]", lpos=0.45)
    d.edge("s4", "d2", "flow")
    d.edge("d2", "s5", "flow", "[Completed]", lpos=0.5, loff=(0, -10))
    d.edge("s5", "m1", "flow", pts=[(SIDE, 805)])
    d.edge("d2", "m1", "flow", "[In Progress]", lpos=0.45)
    d.edge("m1", "s6", "flow")
    d.edge("s6", "s7", "flow")
    d.edge("s7", "end", "flow")
    save(d, 710, 1065, "activity_update_incident_status")


def ad_register_team():
    d = Diagram("Activity - Register Rescue Team")
    lanes(d, "Rescue Coordinator", 885)
    start(d, L0, 70)
    act(d, "c1", L0, 130, "Select Register\nRescue Team")
    act(d, "s1", MAIN, 130, "Display team\nregistration form")
    dec(d, "m0", L0, 195)
    act(d, "c2", L0, 270, "Enter team ID, members,\nanimal categories,\nskills, equipment and\nmaximum incidents")
    act(d, "c3", L0, 365, "Submit form")
    act(d, "s2", MAIN, 365, "Validate team details")
    dec(d, "d1", MAIN, 435)
    act(d, "e1", SIDE, 435, "Display duplicate\nteam ID error")
    dec(d, "m1", SIDE, 365)
    dec(d, "d2", MAIN, 505)
    act(d, "e2", SIDE, 505, "Display invalid\nteam details error")
    act(d, "s3", MAIN, 585, "Create team with status\nAvailable and workload 0")
    act(d, "s4", MAIN, 655, "Save team to CSV file")
    dec(d, "d3", MAIN, 725)
    act(d, "e3", SIDE, 725, "Display file error")
    end(d, SIDE, 795, "end2")
    act(d, "s5", MAIN, 795, "Display confirmation")
    end(d, MAIN, 860)

    d.edge("start", "c1", "flow")
    d.edge("c1", "s1", "flow")
    zig(d, "s1", "m0")
    d.edge("m0", "c2", "flow")
    d.edge("c2", "c3", "flow")
    d.edge("c3", "s2", "flow")
    d.edge("s2", "d1", "flow")
    d.edge("d1", "e1", "flow", "[ID already exists]", lpos=0.5, loff=(0, -10))
    d.edge("e1", "m1", "flow")
    d.edge("d1", "d2", "flow", "[unique ID]", lpos=0.45)
    d.edge("d2", "e2", "flow", "[invalid details]", lpos=0.5, loff=(0, -10))
    d.edge("e2", "m1", "flow", pts=[(675, 505), (675, 365)])
    d.edge("m1", "m0", "flow", pts=[(SIDE, 195)])
    d.edge("d2", "s3", "flow", "[valid]", lpos=0.4)
    d.edge("s3", "s4", "flow")
    d.edge("s4", "d3", "flow")
    d.edge("d3", "e3", "flow", "[write failed]", lpos=0.5, loff=(0, -10))
    d.edge("e3", "end2", "flow")
    d.edge("d3", "s5", "flow", "[saved]", lpos=0.4)
    d.edge("s5", "end", "flow")
    save(d, 710, 925, "activity_register_rescue_team")

# --------------------------------------------------------------------------
# 3. Use case descriptions (CM2601 lecture template)
# --------------------------------------------------------------------------
UCS = [
 dict(name="Report Incident", section="Main", actors="Reporter (Member of Public or Staff Member)",
  purpose="To record an animal that is injured, trapped, displaced or abandoned so that a rescue can be organised.",
  overview="This use case begins when the Reporter wants to report an animal in need. The system captures the incident details, "
           "gives the incident a unique ID and assesses its priority. This use case concludes when the incident is stored as "
           "Pending Assignment and the Reporter has been given the incident ID.",
  pre=["The system is running.", "Existing incident records have been loaded."],
  post=["A new incident with a unique incident ID has been recorded.",
        "The incident has a priority score and category (Critical, High, Medium or Low).",
        "The incident has the status Pending Assignment and is saved to the incident file."],
  steps=[("1. Reporter chooses to report an incident.", "2. System asks for the incident details."),
         ("3. Reporter enters the animal type, condition, approximate location, number of animals, immediate danger (Yes/No), "
          "special requirements and contact details, then submits the report.", "4. System validates the details."),
         ("", "5. System generates a unique incident ID."),
         ("", "6. <include: Assess Incident Priority>"),
         ("", "7. System saves the incident with the status Pending Assignment."),
         ("", "8. System displays the incident ID and priority category.")],
  alt=["Line 4: If the animal type is not recognised (e.g. not a bird, reptile or mammal), the system displays an error and asks the Reporter to enter a valid animal type.",
       "Line 4: If the location is missing, the system displays an error and asks the Reporter to enter the location.",
       "Line 4: If the number of animals is not a positive whole number, the system displays an error and asks for it again.",
       "Line 5: If the generated incident ID already exists, the system generates a new ID.",
       "Line 7: If the incident cannot be written to the file, the system displays an error and keeps the incident in memory so the save can be retried."],
  inc="Assess Incident Priority", ext="None"),

 dict(name="Assess Incident Priority", section="Included", actors="None (carried out by the system as part of Report Incident)",
  purpose="To decide how urgently an incident needs a rescue team.",
  overview="This use case begins when Report Incident has a validated incident. The system scores the incident and places it in a "
           "priority category. This use case concludes when the category is recorded against the incident.",
  pre=["The incident details have been validated."],
  post=["The incident has a priority score and category.", "Critical incidents are placed ahead of lower-priority incidents."],
  steps=[("", "1. System reads the animal condition, immediate danger, number of animals and location risk."),
         ("", "2. System gives points for each factor."),
         ("", "3. System adds the points to give the priority score."),
         ("", "4. System maps the score to Critical, High, Medium or Low."),
         ("", "5. System records the score and category and returns to Report Incident.")],
  alt=["Line 1: If a factor is missing or invalid, the system reports invalid priority information and flags the incident for the Rescue Coordinator to review.",
       "Line 2: If several incidents are waiting, the system calculates their priorities at the same time."],
  inc="None", ext="None", incby="Report Incident"),

 dict(name="View Incident", section="Main", actors="Rescue Coordinator, Rescue Team",
  purpose="To let staff see the details and progress of reported incidents.",
  overview="This use case begins when the actor wants to check incidents. The system lists the incidents and shows the details of "
           "the one selected. This use case concludes when the actor has seen the incident details.",
  pre=["Incident records have been loaded."],
  post=["The selected incident details are displayed. No data is changed."],
  steps=[("1. Actor chooses to view incidents.",
          "2. System displays the incidents with Critical incidents first (a Rescue Team only sees incidents assigned to it)."),
         ("3. Actor selects an incident or enters an incident ID.",
          "4. System displays the animal details, location, priority, status and assigned team.")],
  alt=["Line 2: If there are no incidents, the system displays a message saying no incidents were found.",
       "Line 4: If the incident ID does not exist, the system displays an error and asks the actor to select again."],
  inc="None", ext="None"),

 dict(name="Register Rescue Team", section="Main", actors="Rescue Coordinator",
  purpose="To add a rescue team so it can be matched to incidents.",
  overview="This use case begins when the Rescue Coordinator wants to add a new rescue team. The system validates the team details "
           "and stores the team. This use case concludes when the team is saved and available for matching.",
  pre=["Existing team records have been loaded."],
  post=["The team is saved to the team file with the status Available and a workload of zero."],
  steps=[("1. Rescue Coordinator chooses to register a rescue team.", "2. System asks for the team details."),
         ("3. Rescue Coordinator enters the team ID, team members, animal categories, rescue skills, available equipment and "
          "maximum number of simultaneous incidents, then submits the form.", "4. System checks that the team ID is not already in use."),
         ("", "5. System validates the remaining details."),
         ("", "6. System creates the team with the status Available and saves it."),
         ("", "7. System confirms that the team has been registered.")],
  alt=["Line 4: If the team ID already exists, the system displays a duplicate ID error and asks for a different ID.",
       "Line 5: If no members are entered, an animal category is invalid or the maximum number of incidents is less than 1, the system reports invalid team information and highlights the field.",
       "Line 6: If the team cannot be written to the file, the system displays an error and the team is not registered."],
  inc="None", ext="None"),

 dict(name="Search Available Teams", section="Main", actors="Rescue Coordinator",
  purpose="To find the rescue teams that are most suitable for an incident.",
  overview="This use case begins when the Rescue Coordinator needs teams for a pending incident, either directly or as part of "
           "Assign Rescue Team. The system filters and ranks the teams. This use case concludes when the ranked list is displayed.",
  pre=["A pending incident exists.", "Team records have been loaded."],
  post=["A ranked list of suitable teams is displayed (the list may be empty). No data is changed."],
  steps=[("1. Rescue Coordinator selects a pending incident and requests a team search.",
          "2. System reads the animal type, required skills and required equipment of the incident."),
         ("", "3. System keeps the teams that can handle the animal type."),
         ("", "4. System keeps the teams that have the required skills and equipment."),
         ("", "5. System removes teams that are Unavailable or already at their maximum workload."),
         ("", "6. System ranks the remaining teams by closest match and then lowest workload."),
         ("", "7. System displays the ranked list.")],
  alt=["Line 1: If several incidents are pending, the system searches for each of them at the same time, starting with the highest priority.",
       "Lines 3-5: If a team record is invalid, the system skips that team and shows a warning.",
       "Line 7: If no team remains, the system displays \"No suitable team available\"."],
  inc="None", ext="None", incby="Assign Rescue Team"),

 dict(name="Assign Rescue Team", section="Main", actors="Rescue Coordinator",
  purpose="To give a pending incident to a suitable rescue team.",
  overview="This use case begins when the Rescue Coordinator wants to assign a team to an incident. The system finds suitable teams, "
           "checks the chosen team and records the assignment. This use case concludes when the incident is Assigned and the team's "
           "workload has been updated.",
  pre=["The incident has the status Pending Assignment.", "At least one rescue team is registered."],
  post=["The incident has the status Assigned and is linked to the team.",
        "The team's workload is increased (status Assigned if it has reached its maximum).",
        "The changes are saved to the files."],
  steps=[("1. Rescue Coordinator chooses to assign a rescue team.", "2. System displays the pending incidents with Critical incidents first."),
         ("3. Rescue Coordinator selects an incident.", "4. <include: Search Available Teams>"),
         ("", "Extension Point: No suitable team <extend: Keep Incident Pending>"),
         ("5. Rescue Coordinator selects a team from the list.", "6. System checks that the team is available and below its maximum workload."),
         ("", "7. System checks that the team has the required equipment."),
         ("", "8. System assigns the team, sets the incident to Assigned and increases the team's workload."),
         ("", "9. System saves the assignment and displays a confirmation.")],
  alt=["Line 4: If no suitable team is found, Keep Incident Pending is performed and this use case ends.",
       "Line 6: If the team is Unavailable or at its maximum workload, the system displays a team unavailable error and returns to Line 5.",
       "Line 7: If the team does not have the required equipment, the system displays a missing equipment error and returns to Line 5.",
       "Line 9: If the assignment cannot be saved, the system displays an error and the assignment is not confirmed."],
  inc="Search Available Teams", ext="None", extby="Keep Incident Pending"),

 dict(name="Keep Incident Pending", section="Extension", actors="Rescue Coordinator (through Assign Rescue Team)",
  purpose="To make sure an incident is not lost when no suitable team is available.",
  overview="This use case begins when Assign Rescue Team reaches its extension point because no suitable team was found. The system "
           "keeps the incident waiting in priority order. This use case concludes when the Rescue Coordinator has been informed.",
  pre=["Search Available Teams returned no suitable team for the incident."],
  post=["The incident has the status Pending Assignment and stays in the pending list in priority order."],
  steps=[("", "1. System keeps the incident status as Pending Assignment."),
         ("", "2. System keeps the incident in the pending list in priority order."),
         ("", "3. System saves the status."),
         ("", "4. System informs the Rescue Coordinator that no suitable team is available."),
         ("5. Rescue Coordinator acknowledges the message.", "6. System returns to the list of pending incidents.")],
  alt=["Line 3: If the status cannot be saved, the system displays an error and keeps the status in memory."],
  inc="None", ext="Assign Rescue Team (condition: no suitable team)"),

 dict(name="Update Incident Status", section="Main", actors="Rescue Team, Rescue Coordinator",
  purpose="To keep the progress of each rescue up to date.",
  overview="This use case begins when the actor needs to record a change in an incident's progress. The system checks the change "
           "and records it. This use case concludes when the new status is saved.",
  pre=["The incident has the status Assigned or In Progress."],
  post=["The new status is saved.",
        "If the incident is Completed, the team's workload is reduced and the team is set to Available."],
  steps=[("1. Actor chooses to update an incident status.", "2. System displays the incidents the actor can update."),
         ("3. Actor selects an incident.", "4. System displays the current status and the allowed next statuses."),
         ("5. Actor selects the new status.", "6. System checks that the change is allowed (Assigned to In Progress, In Progress to Completed)."),
         ("", "7. System updates the status and, if the incident is Completed, reduces the team's workload and sets the team to Available."),
         ("", "8. System saves the change and displays a confirmation.")],
  alt=["Line 2: If there are no incidents to update, the system displays a message and the use case ends.",
       "Line 3: If a Rescue Team selects an incident that is not assigned to it, the system refuses the change.",
       "Line 6: If the change is not allowed (e.g. Pending Assignment to Completed), the system displays an error and the status stays the same.",
       "Line 8: If the change cannot be saved, the system displays an error and the change is not confirmed."],
  inc="None", ext="None"),

 dict(name="Generate Rescue Report", section="Main", actors="Rescue Coordinator",
  purpose="To summarise completed and pending rescue incidents.",
  overview="This use case begins when the Rescue Coordinator wants a report of rescue work. The system gathers and summarises the "
           "incidents. This use case concludes when the report is displayed and saved.",
  pre=["Incident records have been loaded."],
  post=["A report of completed and pending incidents is displayed and saved to a file. No incident data is changed."],
  steps=[("1. Rescue Coordinator chooses to generate a rescue report.", "2. System separates the incidents into Completed and Pending Assignment."),
         ("", "3. System sorts the pending incidents by priority."),
         ("", "4. System totals the incidents by priority category and status."),
         ("", "5. System displays the report."),
         ("", "6. System saves the report to a text file and shows the file name.")],
  alt=["Line 2: If there are no incidents, the report states that no incidents were found.",
       "Line 6: If the report cannot be saved, the system displays an error; the report stays on screen."],
  inc="None", ext="None"),
]


def uc_html(i, u):
    h = html.escape
    rows = [("Section", u["section"]), ("Use case", u["name"]), ("Actor(s)", u["actors"]),
            ("Purpose", u["purpose"]), ("Overview", u["overview"])]
    o = [f'<div class="uc"><h3>{i}. {h(u["name"])}</h3><table class="kv">']
    for k, v in rows:
        o.append(f"<tr><th>{k}</th><td>{h(v)}</td></tr>")
    o.append("<tr><th>Preconditions</th><td><ul>" + "".join(f"<li>{h(p)}</li>" for p in u["pre"]) + "</ul></td></tr>")
    o.append("<tr><th>Postconditions</th><td><ul>" + "".join(f"<li>{h(p)}</li>" for p in u["post"]) + "</ul></td></tr>")
    o.append("</table>")
    o.append('<p class="sub">Typical Course of Events</p><table class="tc"><tr><th>Actor Action</th><th>System Response</th></tr>')
    for a, s in u["steps"]:
        o.append(f"<tr><td>{h(a)}</td><td>{h(s)}</td></tr>")
    o.append("</table>")
    o.append('<p class="sub">Alternative Courses</p><ul class="alt">' +
             "".join(f"<li>{h(a)}</li>" for a in u["alt"]) + "</ul>")
    rel = [("Includes", u["inc"]), ("Extends", u["ext"])]
    if u.get("incby"):
        rel.append(("Included in", u["incby"]))
    if u.get("extby"):
        rel.append(("Extended by", u["extby"]))
    o.append('<p class="sub">Related Use Cases</p><table class="kv">' +
             "".join(f"<tr><th>{k}</th><td>{h(v)}</td></tr>" for k, v in rel) + "</table></div>")
    return "\n".join(o)


CSS = """
@page { size: A4; margin: 18mm 16mm; }
body { font-family: Arial, Helvetica, sans-serif; font-size: 10.5pt; color: #000; }
h1 { font-size: 17pt; text-align: center; margin: 0 0 4px; }
h2 { font-size: 13.5pt; border-bottom: 1px solid #000; padding-bottom: 3px; margin-top: 0; }
h3 { font-size: 11.5pt; margin: 0 0 6px; }
.meta { text-align: center; margin-bottom: 18px; }
table { border-collapse: collapse; width: 100%; margin-bottom: 6px; }
th, td { border: 1px solid #000; padding: 4px 6px; vertical-align: top; text-align: left; }
table.kv th { width: 24%; font-weight: bold; }
table.tc th { width: 50%; }
ul { margin: 0; padding-left: 18px; }
ul.alt li { margin-bottom: 3px; }
.sub { font-weight: bold; margin: 8px 0 4px; }
.uc { page-break-inside: avoid; margin-bottom: 18px; }
.fig { text-align: center; page-break-inside: avoid; }
.fig img { max-width: 100%; max-height: 228mm; }
.cap { font-style: italic; margin-top: 4px; }
.pb { page-break-before: always; }
"""


def build_html(rgu_id, name):
    h = html.escape
    o = [f"<!doctype html><html><head><meta charset='utf-8'><title>{h(rgu_id)}</title><style>{CSS}</style></head><body>"]
    o.append("<h1>Urban Wildlife Rescue Coordination System</h1>")
    o.append(f"<div class='meta'>CM2601 Object Oriented Development &ndash; Interim Submission<br>"
             f"Name: {h(name)} &nbsp;|&nbsp; RGU ID: {h(rgu_id)}</div>")
    o.append("<h2>1. Use Case Diagram</h2>")
    o.append("<div class='fig'><img src='diagrams/use_case_diagram.svg'>"
             "<div class='cap'>Figure 1: Use case diagram</div></div>")
    o.append("<h2 class='pb'>2. Use Case Descriptions</h2>")
    for i, u in enumerate(UCS, 1):
        o.append(uc_html(i, u))
    figs = [("activity_report_incident", "Report Incident"),
            ("activity_assign_rescue_team", "Assign Rescue Team"),
            ("activity_update_incident_status", "Update Incident Status"),
            ("activity_register_rescue_team", "Register Rescue Team")]
    for n, (f, t) in enumerate(figs):
        head = "<h2>3. Activity Diagrams</h2>" if n == 0 else ""
        o.append(f"<div class='pb'>{head}<div class='fig'><img src='diagrams/{f}.svg'>"
                 f"<div class='cap'>Figure {n + 2}: Activity diagram &ndash; {t}</div></div></div>")
    o.append("</body></html>")
    return "\n".join(o)


def find_chrome():
    for p in [r"C:\Program Files\Google\Chrome\Application\chrome.exe",
              r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"]:
        if os.path.exists(p):
            return p
    raise SystemExit("Chrome/Edge not found")


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--id", default="RGU_ID")
    ap.add_argument("--name", default="Your Name")
    a = ap.parse_args()
    use_case_diagram()
    ad_report_incident()
    ad_assign_team()
    ad_update_status()
    ad_register_team()
    page = os.path.join(HERE, "interim.html")
    with open(page, "w", encoding="utf-8") as f:
        f.write(build_html(a.id, a.name))
    pdf = os.path.join(HERE, f"{a.id}.pdf")
    subprocess.run([find_chrome(), "--headless=new", "--disable-gpu", "--no-pdf-header-footer",
                    f"--print-to-pdf={pdf}", "file:///" + page.replace("\\", "/")],
                   check=True, capture_output=True)
    print("written", pdf)
