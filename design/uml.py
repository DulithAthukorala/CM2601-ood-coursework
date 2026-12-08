"""
CM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)

Small UML drawing engine used for every design diagram in the report.
Each diagram is written twice:
    diagrams/<name>.drawio   editable in draw.io (app.diagrams.net)
    diagrams/<name>.svg      plain render used in the report
Supported: use case, activity (with fork/join bars), class and sequence diagrams.
The look copies draw.io defaults: Helvetica, black 1px lines, white fill, no colours.
"""
import math
import os
from xml.sax.saxutils import escape

HERE = os.path.dirname(os.path.abspath(__file__))
DIAG = os.path.join(HERE, "diagrams")
os.makedirs(DIAG, exist_ok=True)

FONT = "Helvetica, Arial, sans-serif"
CHAR_W = 6.1          # approximate width of one 11px Helvetica character
LINE_H = 14           # line height inside class boxes


def q(s):
    """Escapes text for an XML attribute."""
    return escape(s, {'"': "&quot;"})


# ======================================================================================
# Node/edge diagrams: use case, activity and class diagrams
# ======================================================================================
class Diagram:
    def __init__(self, name):
        self.name = name
        self.nodes = {}
        self.order = []
        self.edges = []

    def node(self, nid, kind, x, y, w, h, label="", **kw):
        n = dict(id=nid, kind=kind, x=x, y=y, w=w, h=h, label=label, **kw)
        self.nodes[nid] = n
        self.order.append(nid)
        return n

    def c(self, nid, kind, cx, cy, w, h, label="", **kw):
        """Adds a node by its centre point."""
        return self.node(nid, kind, cx - w / 2, cy - h / 2, w, h, label, **kw)

    def edge(self, src, tgt, kind, label="", pts=None, lpos=0.5, **kw):
        self.edges.append(dict(src=src, tgt=tgt, kind=kind, label=label, pts=pts or [], lpos=lpos, **kw))

    # ---- class boxes -------------------------------------------------------------
    def cls(self, nid, x, y, name, attrs=(), ops=(), stereo="", abstract=False, width=None):
        """Adds a class box. Member prefixes: '_' = static (underlined), '*' = abstract (italic)."""
        def expand(members):
            out = []
            for m in members:
                flag = m[0] if m[0] in "_*" else ""
                parts = m.lstrip("_*").split("\n")
                out.append(flag + parts[0])
                out.extend(flag + " " * 6 + p for p in parts[1:])  # no-break spaces keep the indent
            return out
        attrs, ops = expand(attrs), expand(ops)
        head = ([("«" + stereo + "»", False)] if stereo else []) + [(name, abstract)]
        lines = [h[0] for h in head] + [m.lstrip("_*") for m in list(attrs) + list(ops)]
        w = width or max(110, max(len(s) for s in lines) * CHAR_W + 16)
        hh = len(head) * LINE_H + 10
        ah = (len(attrs) * LINE_H + 8) if attrs else 8
        oh = (len(ops) * LINE_H + 8) if ops else (8 if attrs else 0)
        return self.node(nid, "classbox", x, y, w, hh + ah + oh, name, head=head, attrs=list(attrs),
                         ops=list(ops), hh=hh, ah=ah, oh=oh, abstract=abstract)


def centre(n):
    return n["x"] + n["w"] / 2, n["y"] + n["h"] / 2


def perimeter(n, toward):
    """Point on a node outline on the line from its centre towards `toward`."""
    cx, cy = centre(n)
    dx, dy = toward[0] - cx, toward[1] - cy
    if dx == 0 and dy == 0:
        return cx, cy
    a, b = n["w"] / 2, n["h"] / 2
    k = n["kind"]
    if k in ("usecase", "initial", "final"):
        t = 1 / math.sqrt((dx / a) ** 2 + (dy / b) ** 2)
    elif k == "decision":
        t = 1 / (abs(dx) / a + abs(dy) / b)
    else:
        tx = a / abs(dx) if dx else float("inf")
        ty = b / abs(dy) if dy else float("inf")
        t = min(tx, ty)
    return cx + dx * t, cy + dy * t


def anchor(n, side, f=0.5):
    """A fixed point on a box side: side in 'tblr', f = fraction along that side."""
    x, y, w, h = n["x"], n["y"], n["w"], n["h"]
    return {"t": (x + w * f, y), "b": (x + w * f, y + h), "l": (x, y + h * f), "r": (x + w, y + h * f)}[side]


def route(d, e):
    s, t = d.nodes[e["src"]], d.nodes[e["tgt"]]
    pts = e["pts"]
    p0 = anchor(s, *e["sa"]) if e.get("sa") else perimeter(s, pts[0] if pts else centre(t))
    p1 = anchor(t, *e["ta"]) if e.get("ta") else perimeter(t, pts[-1] if pts else centre(s))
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


def svg_text(cx, cy, label, size=12, bold=False, anchor_="middle", italic=False, underline=False):
    lines = label.split("\n")
    lh = size + 2
    y0 = cy - (len(lines) - 1) * lh / 2 + size * 0.35
    extra = (' font-weight="bold"' if bold else "") + (' font-style="italic"' if italic else "")
    out = []
    for i, ln in enumerate(lines):
        out.append(f'<text x="{cx:.1f}" y="{y0 + i * lh:.1f}" font-family="{FONT}" font-size="{size}" '
                   f'text-anchor="{anchor_}"{extra} fill="#000">{escape(ln)}</text>')
        if underline:  # drawn as a line: not every SVG renderer supports text-decoration
            lead = (len(ln) - len(ln.lstrip())) * size * 0.3
            tw = len(ln.strip()) * size * 0.445
            x0 = cx + lead if anchor_ == "start" else (cx - tw if anchor_ == "end" else cx - tw / 2)
            uy = y0 + i * lh + 2
            out.append(f'<line x1="{x0:.1f}" y1="{uy:.1f}" x2="{x0 + tw:.1f}" y2="{uy:.1f}" '
                       f'stroke="#000" stroke-width="0.8"/>')
    return "\n".join(out)


S = 'stroke="#000" stroke-width="1"'


def poly_path(points, fill):
    """A closed shape as an SVG path (renders the same in browsers and in MuPDF)."""
    pts = points.split()
    return f'<path d="M {pts[0]} L ' + " L ".join(pts[1:]) + f' Z" fill="{fill}" {S}/>'


def svg_head(points_from, tip, kind):
    """Draws an end marker at `tip`, pointing away from `points_from`. Returns (svg, new line end)."""
    (ax, ay), (bx, by) = points_from, tip
    L = math.hypot(bx - ax, by - ay) or 1
    ux, uy = (bx - ax) / L, (by - ay) / L
    px, py = -uy, ux
    if kind in ("triangle",):
        sz = 12
        base = (bx - ux * sz, by - uy * sz)
        pts = f"{bx:.1f},{by:.1f} {base[0] + px * sz * .55:.1f},{base[1] + py * sz * .55:.1f} " \
              f"{base[0] - px * sz * .55:.1f},{base[1] - py * sz * .55:.1f}"
        return poly_path(pts, "#fff"), base
    if kind in ("open", "open10"):
        sz = 10 if kind == "open10" else 8
        back = (bx - ux * sz, by - uy * sz)
        return (f'<polyline points="{back[0] + px * sz * .5:.1f},{back[1] + py * sz * .5:.1f} {bx:.1f},{by:.1f} '
                f'{back[0] - px * sz * .5:.1f},{back[1] - py * sz * .5:.1f}" fill="none" {S}/>'), (bx, by)
    if kind == "filled":
        sz = 9
        back = (bx - ux * sz, by - uy * sz)
        return poly_path(f"{back[0] + px * sz * .45:.1f},{back[1] + py * sz * .45:.1f} {bx:.1f},{by:.1f} "
                         f"{back[0] - px * sz * .45:.1f},{back[1] - py * sz * .45:.1f}", "#000"), (bx, by)
    if kind in ("diamond", "filled_diamond"):
        sz = 16
        mid = (bx - ux * sz / 2, by - uy * sz / 2)
        back = (bx - ux * sz, by - uy * sz)
        fill = "#000" if kind == "filled_diamond" else "#fff"
        pts = f"{bx:.1f},{by:.1f} {mid[0] + px * 5:.1f},{mid[1] + py * 5:.1f} {back[0]:.1f},{back[1]:.1f} " \
              f"{mid[0] - px * 5:.1f},{mid[1] - py * 5:.1f}"
        return poly_path(pts, fill), back
    return "", (bx, by)


# edge kind -> (dashed, marker at source, marker at target)
EDGE_LOOK = {
    "assoc": (False, None, None),
    "nav": (False, None, "open"),
    "flow": (False, None, "open"),
    "include": (True, None, "open10"),
    "extend": (True, None, "open10"),
    "generalization": (False, None, "triangle"),
    "realize": (True, None, "triangle"),
    "dep": (True, None, "open10"),
    "aggregate": (False, "diamond", None),
    "aggregate_nav": (False, "diamond", "open"),
    "compose": (False, "filled_diamond", None),
    "compose_nav": (False, "filled_diamond", "open"),
}


def label_box(lx, ly, text, size=11):
    lines = text.split("\n")
    tw = max(len(s) for s in lines) * size * 0.55 + 6
    th = len(lines) * (size + 2) + 2
    return (f'<rect x="{lx - tw / 2:.1f}" y="{ly - th / 2:.1f}" width="{tw:.1f}" height="{th:.1f}" fill="#fff"/>'
            + svg_text(lx, ly, text, size=size))


def end_label(poly, at_start, text, side=1):
    """Places a multiplicity / role label near one end of an edge, beside the line."""
    if at_start:
        (ax, ay), (bx, by) = poly[0], poly[1]
    else:
        (ax, ay), (bx, by) = poly[-1], poly[-2]
    L = math.hypot(bx - ax, by - ay) or 1
    ux, uy = (bx - ax) / L, (by - ay) / L
    px, py = -uy * side, ux * side
    if abs(ux) > 0.5:
        # horizontal line: text runs away from the box, above or below the line
        anchor_ = "start" if ux > 0 else "end"
        return svg_text(ax + ux * 6, ay + py * 10, text, size=11, anchor_=anchor_)
    # vertical line: text beside the line, a little away from the box
    anchor_ = "start" if px > 0 else "end"
    return svg_text(ax + px * 5, ay + uy * 22, text, size=11, anchor_=anchor_)


def render_svg(d, W, H):
    o = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">',
         f'<rect x="0" y="0" width="{W}" height="{H}" fill="#fff"/>']
    for nid in d.order:
        n = d.nodes[nid]
        x, y, w, h, k = n["x"], n["y"], n["w"], n["h"], n["kind"]
        cx, cy = x + w / 2, y + h / 2
        if k == "boundary":
            o.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="none" {S}/>')
            o.append(svg_text(cx, y + 18, n["label"], bold=True))
        elif k == "package":
            tw = len(n["label"]) * 6.6 + 16
            o.append(f'<rect x="{x}" y="{y}" width="{tw:.1f}" height="20" fill="#fff" {S}/>')
            o.append(f'<rect x="{x}" y="{y + 20}" width="{w}" height="{h - 20}" fill="none" {S}/>')
            o.append(svg_text(x + 8, y + 10, n["label"], size=11, bold=True, anchor_="start"))
        elif k == "lane":
            o.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="#fff" {S}/>')
            o.append(f'<line x1="{x}" y1="{y + 30}" x2="{x + w}" y2="{y + 30}" {S}/>')
            o.append(svg_text(cx, y + 15, n["label"], bold=True))
        elif k == "usecase":
            o.append(f'<ellipse cx="{cx}" cy="{cy}" rx="{w / 2}" ry="{h / 2}" fill="#fff" {S}/>')
            o.append(svg_text(cx, cy, n["label"]))
        elif k == "actor":
            hr = h / 8
            o.append(f'<circle cx="{cx}" cy="{y + hr}" r="{hr}" fill="#fff" {S}/>')
            o.append(f'<line x1="{cx}" y1="{y + 2 * hr}" x2="{cx}" y2="{y + h * 2 / 3}" {S}/>')
            o.append(f'<line x1="{x}" y1="{y + h / 3}" x2="{x + w}" y2="{y + h / 3}" {S}/>')
            o.append(f'<line x1="{cx}" y1="{y + h * 2 / 3}" x2="{x}" y2="{y + h}" {S}/>')
            o.append(f'<line x1="{cx}" y1="{y + h * 2 / 3}" x2="{x + w}" y2="{y + h}" {S}/>')
            o.append(svg_text(cx, y + h + 12, n["label"]))
        elif k == "action":
            r = min(w, h) * 0.2
            o.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r:.1f}" ry="{r:.1f}" fill="#fff" {S}/>')
            o.append(svg_text(cx, cy, n["label"]))
        elif k == "decision":
            o.append(poly_path(f"{cx},{y} {x + w},{cy} {cx},{y + h} {x},{cy}", "#fff"))
        elif k == "bar":
            o.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="#000" stroke="#000"/>')
        elif k == "initial":
            o.append(f'<circle cx="{cx}" cy="{cy}" r="{w / 2}" fill="#000" {S}/>')
        elif k == "final":
            o.append(f'<circle cx="{cx}" cy="{cy}" r="{w / 2}" fill="#fff" {S}/>')
            o.append(f'<circle cx="{cx}" cy="{cy}" r="{w / 2 - 5}" fill="#000" stroke="none"/>')
        elif k == "note":
            o.append(poly_path(f"{x},{y} {x + w - 12},{y} {x + w},{y + 12} {x + w},{y + h} {x},{y + h}", "#fff"))
            o.append(f'<polyline points="{x + w - 12},{y} {x + w - 12},{y + 12} {x + w},{y + 12}" fill="none" {S}/>')
            for i, ln in enumerate(n["label"].split(chr(10))):
                o.append(svg_text(x + 8, y + 16 + i * 14, ln, size=11, anchor_="start"))
        elif k == "classbox":
            o.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="#fff" {S}/>')
            hy = y + 5
            for text, italic in n["head"]:
                o.append(svg_text(cx, hy + LINE_H / 2, text, size=12, bold=not text.startswith("«"),
                                  italic=italic))
                hy += LINE_H
            y1 = y + n["hh"]
            o.append(f'<line x1="{x}" y1="{y1}" x2="{x + w}" y2="{y1}" {S}/>')
            my = y1 + 4
            for m in n["attrs"]:
                o.append(svg_text(x + 6, my + LINE_H / 2, m.lstrip("_*"), size=11, anchor_="start",
                                  underline=m.startswith("_"), italic=m.startswith("*")))
                my += LINE_H
            if n["ops"] or n["attrs"]:
                y2 = y1 + n["ah"]
                if n["ops"]:
                    o.append(f'<line x1="{x}" y1="{y2}" x2="{x + w}" y2="{y2}" {S}/>')
                my = y2 + 4
                for m in n["ops"]:
                    o.append(svg_text(x + 6, my + LINE_H / 2, m.lstrip("_*"), size=11, anchor_="start",
                                      underline=m.startswith("_"), italic=m.startswith("*")))
                    my += LINE_H
    for e in d.edges:
        poly = route(d, e)
        dashed, m_src, m_tgt = EDGE_LOOK[e["kind"]]
        line = list(poly)
        heads = []
        if m_tgt:
            svg, line[-1] = svg_head(poly[-2], poly[-1], m_tgt)
            heads.append(svg)
        if m_src:
            svg, line[0] = svg_head(poly[1], poly[0], m_src)
            heads.append(svg)
        dash = ' stroke-dasharray="4 3"' if dashed else ""
        pts = " ".join(f"{px:.1f},{py:.1f}" for px, py in line)
        o.append(f'<polyline points="{pts}" fill="none" {S}{dash}/>')
        o.extend(heads)
        if e["label"]:
            lx, ly = point_along(poly, e["lpos"])
            ox, oy = e.get("loff", (0, 0))
            o.append(label_box(lx + ox, ly + oy, e["label"]))
        if e.get("sm"):
            o.append(end_label(poly, True, e["sm"], e.get("sside", 1)))
        if e.get("tm"):
            o.append(end_label(poly, False, e["tm"], e.get("tside", -1)))
    o.append("</svg>")
    return "\n".join(o)


# ---- draw.io export -----------------------------------------------------------------
STYLES = {
    "boundary": "rounded=0;whiteSpace=wrap;html=1;fillColor=none;verticalAlign=top;fontStyle=1;",
    "package": "shape=folder;fontStyle=1;tabWidth=200;tabHeight=20;tabPosition=left;html=1;whiteSpace=wrap;"
               "fillColor=none;verticalAlign=top;align=left;spacingLeft=6;spacingTop=-2;fontSize=11;",
    "lane": "swimlane;html=1;startSize=30;whiteSpace=wrap;",
    "usecase": "ellipse;whiteSpace=wrap;html=1;",
    "actor": "shape=umlActor;verticalLabelPosition=bottom;verticalAlign=top;html=1;outlineConnect=0;",
    "action": "rounded=1;whiteSpace=wrap;html=1;arcSize=40;",
    "decision": "rhombus;whiteSpace=wrap;html=1;",
    "bar": "html=1;fillColor=#000000;strokeColor=#000000;",
    "initial": "ellipse;html=1;shape=startState;fillColor=#000000;strokeColor=#000000;",
    "final": "ellipse;html=1;shape=endState;fillColor=#000000;strokeColor=#000000;",
    "note": "shape=note;whiteSpace=wrap;html=1;size=12;align=left;verticalAlign=top;spacingLeft=6;fontSize=11;",
    "classbox": "verticalAlign=top;align=left;overflow=fill;html=1;whiteSpace=wrap;fontSize=11;",
}
ESTYLES = {
    "assoc": "endArrow=none;html=1;rounded=0;",
    "nav": "endArrow=open;endSize=8;html=1;rounded=0;",
    "flow": "endArrow=open;endSize=8;html=1;rounded=0;",
    "include": "endArrow=open;endSize=10;dashed=1;html=1;rounded=0;",
    "extend": "endArrow=open;endSize=10;dashed=1;html=1;rounded=0;",
    "generalization": "endArrow=block;endFill=0;endSize=12;html=1;rounded=0;",
    "realize": "endArrow=block;endFill=0;endSize=12;dashed=1;html=1;rounded=0;",
    "dep": "endArrow=open;endSize=10;dashed=1;html=1;rounded=0;",
    "aggregate": "startArrow=diamondThin;startFill=0;startSize=16;endArrow=none;html=1;rounded=0;",
    "aggregate_nav": "startArrow=diamondThin;startFill=0;startSize=16;endArrow=open;endSize=8;html=1;rounded=0;",
    "compose": "startArrow=diamondThin;startFill=1;startSize=16;endArrow=none;html=1;rounded=0;",
    "compose_nav": "startArrow=diamondThin;startFill=1;startSize=16;endArrow=open;endSize=8;html=1;rounded=0;",
}


def class_html(n):
    def member(m):
        t = escape(m.lstrip("_*"))
        if m.startswith("_"):
            t = "<u>" + t + "</u>"
        if m.startswith("*"):
            t = "<i>" + t + "</i>"
        return '<p style="margin:0px;margin-left:4px;">' + t + "</p>"
    head = ""
    for text, italic in n["head"]:
        t = escape(text)
        if not text.startswith("«"):
            t = "<b>" + t + "</b>"
        if italic:
            t = "<i>" + t + "</i>"
        head += '<p style="margin:0px;margin-top:4px;text-align:center;">' + t + "</p>"
    body = head + '<hr size="1"/>' + "".join(member(m) for m in n["attrs"])
    if n["ops"]:
        body += '<hr size="1"/>' + "".join(member(m) for m in n["ops"])
    return body


def write_drawio(d, W, H):
    o = ['<mxfile host="Electron">',
         f'  <diagram name="{q(d.name)}" id="{q(d.name.replace(" ", "_"))}">',
         f'    <mxGraphModel dx="{W}" dy="{H}" grid="1" gridSize="10" guides="1" tooltips="1" connect="1" '
         f'arrows="1" fold="1" page="1" pageScale="1" pageWidth="{W}" pageHeight="{H}" math="0" shadow="0">',
         '      <root>', '        <mxCell id="0" />', '        <mxCell id="1" parent="0" />']
    for nid in d.order:
        n = d.nodes[nid]
        val = class_html(n) if n["kind"] == "classbox" else n["label"].replace("\n", "<br>")
        o.append(f'        <mxCell id="{q(nid)}" value="{q(val)}" style="{STYLES[n["kind"]]}" vertex="1" parent="1">')
        o.append(f'          <mxGeometry x="{n["x"]:.0f}" y="{n["y"]:.0f}" width="{n["w"]:.0f}" '
                 f'height="{n["h"]:.0f}" as="geometry" />')
        o.append('        </mxCell>')
    for i, e in enumerate(d.edges):
        st = ESTYLES[e["kind"]]
        if e.get("tspace"):
            st += f'targetPerimeterSpacing={e["tspace"]};'
        for key, prefix in (("sa", "exit"), ("ta", "entry")):
            if e.get(key):
                side, f = e[key]
                ex, ey = {"t": (f, 0), "b": (f, 1), "l": (0, f), "r": (1, f)}[side]
                st += f"{prefix}X={ex};{prefix}Y={ey};{prefix}Dx=0;{prefix}Dy=0;"
        val = q(e["label"].replace("\n", "<br>"))
        o.append(f'        <mxCell id="e{i}" value="{val}" style="{st}" edge="1" parent="1" '
                 f'source="{q(e["src"])}" target="{q(e["tgt"])}">')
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
        for key, xpos, align in (("sm", -0.85, "left"), ("tm", 0.85, "right")):
            if e.get(key):
                o.append(f'        <mxCell id="e{i}{key}" value="{q(e[key])}" style="edgeLabel;resizable=0;html=1;'
                         f'align={align};verticalAlign=bottom;fontSize=11;" connectable="0" vertex="1" '
                         f'parent="e{i}">')
                o.append(f'          <mxGeometry x="{xpos}" relative="1" as="geometry"><mxPoint as="offset" />'
                         f'</mxGeometry>')
                o.append('        </mxCell>')
    o += ['      </root>', '    </mxGraphModel>', '  </diagram>', '</mxfile>']
    return "\n".join(o)


def save(d, W, H, fname):
    with open(os.path.join(DIAG, fname + ".svg"), "w", encoding="utf-8") as f:
        f.write(render_svg(d, W, H))
    with open(os.path.join(DIAG, fname + ".drawio"), "w", encoding="utf-8") as f:
        f.write(write_drawio(d, W, H))


# ---- activity diagram helpers (actor lane + System lane) --------------------------------
L0, MAIN, SIDE = 135, 400, 590


def lanes(d, actor, height):
    if actor:
        d.node("lane0", "lane", 20, 20, 230, height, actor)
    d.node("lane1", "lane", 250, 20, 440, height, "System")


def act(d, nid, cx, cy, label):
    lines = label.split("\n")
    w = max(150, max(len(s) for s in lines) * 6.6 + 20)
    h = 40 if len(lines) == 1 else 16 + 14 * len(lines)
    d.c(nid, "action", cx, cy, w, h, label)


def dec(d, nid, cx, cy):
    d.c(nid, "decision", cx, cy, 40, 40)


def bar(d, nid, cx, cy, w=380):
    d.c(nid, "bar", cx, cy, w, 6)


def start(d, cx, cy, nid="start"):
    d.c(nid, "initial", cx, cy, 30, 30)


def end(d, cx, cy, nid="end"):
    d.c(nid, "final", cx, cy, 30, 30)


def zig(d, a, b):
    """Orthogonal flow: down from a, across, down into b."""
    na, nb = d.nodes[a], d.nodes[b]
    ax, _ = centre(na)
    bx, _ = centre(nb)
    ym = (na["y"] + na["h"] + nb["y"]) / 2
    d.edge(a, b, "flow", pts=[(ax, ym), (bx, ym)])


# ======================================================================================
# Sequence diagrams
# ======================================================================================
class Sequence:
    """
    Builds a sequence diagram top to bottom.
      call(a, b, text)     synchronous message (solid line, filled arrow); starts an activation on b
      ret(text)            return of the innermost call (dashed line, open arrow); ends that activation
      self_call(a, text)   message to itself (nested activation)
      create(a, b, text)   creates object b here (dashed «create» arrow to its head)
      note_ret(a, b, text) dashed return-style message without an activation change (e.g. exception)
      frame(kind, guard) / else_(guard) / end_frame()   alt and loop combined fragments
    """
    COL = 150
    TOP = 30
    HEAD_H = 34
    STEP = 30

    def __init__(self, name, title=""):
        self.name = name
        self.title = title
        self.parts = []          # (key, label, kind) kind: actor | object
        self.x = {}
        self.created_at = {}
        self.y = self.TOP + self.HEAD_H + 30
        self.msgs = []           # dicts
        self.acts = []           # [key, y0, y1, depth]
        self.stack = []          # open calls: (caller, callee, act_index)
        self.depth = {}
        self.frames = []
        self.open_frames = []
        self.widths = {}

    def participant(self, key, label, kind="object", width=None, gap=None):
        prev = self.parts[-1][0] if self.parts else None
        w = width or max(96, len(label) * 7 + 18)
        if prev is None:
            x = 20 + w / 2 + (10 if kind == "actor" else 0)
        else:
            x = self.x[prev] + (gap or max(self.COL, (self.widths[prev] + w) / 2 + 24))
        self.parts.append((key, label, kind))
        self.x[key] = x
        self.widths[key] = w
        self.depth[key] = 0
        return self

    def _act_x(self, key, depth):
        return self.x[key] + depth * 6

    def _edge_x(self, key, toward_x):
        d = max(self.depth[key], 0)
        cx = self.x[key] + (d - 1) * 6 if d > 0 else self.x[key]
        if d == 0:
            return self.x[key]
        return cx + 5 if toward_x > cx else cx - 5

    def gap(self, h=10):
        self.y += h

    def call(self, a, b, text):
        y = self.y
        x1 = self._edge_x(a, self.x[b])
        self.depth[b] += 1
        self.acts.append([b, y, None, self.depth[b]])
        x2 = self.x[b] + (self.depth[b] - 1) * 6
        x2 = x2 - 5 if x2 > x1 else x2 + 5
        self.msgs.append(dict(kind="sync", x1=x1, x2=x2, y=y, text=text))
        self.stack.append((a, b, len(self.acts) - 1))
        self.y += self.STEP

    def ret(self, text=""):
        a, b, idx = self.stack.pop()
        y = self.y
        if text:
            x1 = self._edge_x(b, self.x[a])
            self.acts[idx][2] = y
            self.depth[b] -= 1
            x2 = self._edge_x(a, self.x[b])
            self.msgs.append(dict(kind="return", x1=x1, x2=x2, y=y, text=text))
            self.y += self.STEP
        else:
            self.acts[idx][2] = y - self.STEP / 2 + 4
            self.depth[b] -= 1
            self.y += 4

    def self_call(self, a, text, returns=True):
        """A call to itself; the nested activation is closed immediately (short helper calls)."""
        y = self.y
        base = self.x[a] + max(self.depth[a] - 1, 0) * 6 + (5 if self.depth[a] else 0)
        self.depth[a] += 1
        bx = self.x[a] + (self.depth[a] - 1) * 6
        self.acts.append([a, y + 10, y + 26, self.depth[a]])
        self.depth[a] -= 1
        self.msgs.append(dict(kind="self", x1=base, x2=bx + 5, y=y, text=text))
        self.y += self.STEP + 6

    def self_open(self, a, text):
        """A call to itself that stays open so further calls can be nested inside it."""
        y = self.y
        base = self.x[a] + max(self.depth[a] - 1, 0) * 6 + (5 if self.depth[a] else 0)
        self.depth[a] += 1
        bx = self.x[a] + (self.depth[a] - 1) * 6
        self.acts.append([a, y + 10, None, self.depth[a]])
        self.msgs.append(dict(kind="self", x1=base, x2=bx + 5, y=y, text=text))
        self.stack.append((a, a, len(self.acts) - 1))
        self.y += self.STEP + 6

    def self_close(self):
        a, b, idx = self.stack.pop()
        self.acts[idx][2] = self.y - 10
        self.depth[b] -= 1
        self.y += 2

    def create(self, a, b, text="«create»"):
        y = self.y
        self.created_at[b] = y - self.HEAD_H / 2
        x1 = self._edge_x(a, self.x[b])
        x2 = self.x[b] - self.widths[b] / 2 if self.x[b] > x1 else self.x[b] + self.widths[b] / 2
        self.msgs.append(dict(kind="create", x1=x1, x2=x2, y=y, text=text))
        self.y += self.HEAD_H / 2 + 12

    def message(self, a, b, text, kind="return"):
        """A one-off message without activations (return-style by default, e.g. exceptions or output)."""
        y = self.y
        x1 = self._edge_x(a, self.x[b])
        x2 = self._edge_x(b, self.x[a])
        self.msgs.append(dict(kind=kind, x1=x1, x2=x2, y=y, text=text))
        self.y += self.STEP

    def frame(self, kind, guard, left, right):
        self.y += 6
        f = dict(kind=kind, guards=[(self.y, guard)], y0=self.y, left=left, right=right, y1=None,
                 inset=6 * len(self.open_frames))  # nested frames sit slightly inside their parent
        self.frames.append(f)
        self.open_frames.append(f)
        self.y += 36 if kind != "ref" else 26

    def else_(self, guard):
        f = self.open_frames[-1]
        self.y += 2
        f["guards"].append((self.y, guard))
        self.y += 34

    def end_frame(self):
        f = self.open_frames.pop()
        f["y1"] = self.y - 6
        self.y += 22

    # ---- output ---------------------------------------------------------------------
    def size(self):
        last = self.parts[-1][0]
        return int(self.x[last] + self.widths[last] / 2 + 30), int(self.y + 30)

    def _frame_x(self, f):
        i = f.get("inset", 0)
        return (self.x[f["left"]] - self.widths[f["left"]] / 2 - 8 + i,
                self.x[f["right"]] + self.widths[f["right"]] / 2 + 8 - i)

    def svg(self):
        W, H = self.size()
        o = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">',
             f'<rect x="0" y="0" width="{W}" height="{H}" fill="#fff"/>']
        for key, label, kind in self.parts:
            x = self.x[key]
            w = self.widths[key]
            top = self.created_at.get(key, self.TOP)
            if kind == "actor":
                o.append(f'<circle cx="{x}" cy="{top + 5}" r="5" fill="#fff" {S}/>')
                o.append(f'<line x1="{x}" y1="{top + 10}" x2="{x}" y2="{top + 20}" {S}/>')
                o.append(f'<line x1="{x - 8}" y1="{top + 13}" x2="{x + 8}" y2="{top + 13}" {S}/>')
                o.append(f'<line x1="{x}" y1="{top + 20}" x2="{x - 7}" y2="{top + 28}" {S}/>')
                o.append(f'<line x1="{x}" y1="{top + 20}" x2="{x + 7}" y2="{top + 28}" {S}/>')
                o.append(svg_text(x, top + 38, label, size=11))
                ly = top + 46
            else:
                o.append(f'<rect x="{x - w / 2}" y="{top}" width="{w}" height="{self.HEAD_H}" fill="#fff" {S}/>')
                o.append(svg_text(x, top + self.HEAD_H / 2, label, size=12))
                ly = top + self.HEAD_H
            o.append(f'<line x1="{x}" y1="{ly}" x2="{x}" y2="{H - 15}" stroke="#000" stroke-width="1" '
                     f'stroke-dasharray="5 4"/>')
        # drawing order: frames, activation bars, then all text on white backgrounds so nothing is hidden
        labels = []
        for f in self.frames:
            fx0, fx1 = self._frame_x(f)
            tag = f["kind"]
            fill = "#fff" if tag == "ref" else "none"
            o.append(f'<rect x="{fx0}" y="{f["y0"]}" width="{fx1 - fx0}" height="{f["y1"] - f["y0"]}" '
                     f'fill="{fill}" {S}/>')
            tw = len(tag) * 7 + 16
            labels.append(poly_path(f'{fx0},{f["y0"]} {fx0 + tw},{f["y0"]} {fx0 + tw},{f["y0"] + 10} '
                                    f'{fx0 + tw - 7},{f["y0"] + 17} {fx0},{f["y0"] + 17}', "#fff"))
            labels.append(svg_text(fx0 + 5, f["y0"] + 9, tag, size=11, bold=True, anchor_="start"))
            if tag == "ref":  # interaction use: the referenced diagram's name, centred, no guard brackets
                labels.append(label_box((fx0 + fx1) / 2, (f["y0"] + f["y1"]) / 2 + 4, f["guards"][0][1], size=12))
                continue
            for i, (gy, guard) in enumerate(f["guards"]):
                if i > 0:
                    o.append(f'<line x1="{fx0}" y1="{gy}" x2="{fx1}" y2="{gy}" stroke="#000" stroke-width="1" '
                             f'stroke-dasharray="6 4"/>')
                text = "[" + guard + "]"
                gx = fx0 + (tw + 6 if i == 0 else 8)
                labels.append(label_box(gx + len(text) * 2.9, gy + 11, text))
        for key, y0, y1, depth in self.acts:
            ax = self.x[key] + (depth - 1) * 6 - 5
            y1 = y1 if y1 is not None else self.y - 10
            o.append(f'<rect x="{ax}" y="{y0}" width="10" height="{max(y1 - y0, 8)}" fill="#fff" {S}/>')
        o.extend(labels)
        for m in self.msgs:
            o.extend(self._svg_msg(m))
        o.append("</svg>")
        return "\n".join(o)

    def _svg_msg(self, m):
        out = []
        x1, x2, y, k = m["x1"], m["x2"], m["y"], m["kind"]
        if k == "self":
            pts = [(x1, y), (x1 + 34, y), (x1 + 34, y + 16), (x2, y + 16)]
            out.append('<polyline points="' + " ".join(f"{a:.1f},{b:.1f}" for a, b in pts) + f'" fill="none" {S}/>')
            svg, _ = svg_head((x1 + 34, y + 16), (x2, y + 16), "filled")
            out.append(svg)
            out.append(svg_text(x1 + 40, y + 2, m["text"], size=11, anchor_="start"))
            return out
        dash = ' stroke-dasharray="5 3"' if k in ("return", "create") else ""
        out.append(f'<line x1="{x1:.1f}" y1="{y}" x2="{x2:.1f}" y2="{y}" {S}{dash}/>')
        svg, _ = svg_head((x1, y), (x2, y), "filled" if k == "sync" else "open")
        out.append(svg)
        out.append(label_box((x1 + x2) / 2, y - 10, m["text"]))
        return out

    def drawio(self):
        W, H = self.size()
        cells = []
        n = [0]

        def cid():
            n[0] += 1
            return f"s{n[0]}"

        def vertex(x, y, w, h, value, style):
            cells.append(f'<mxCell id="{cid()}" value="{q(value)}" style="{style}" vertex="1" parent="1">'
                         f'<mxGeometry x="{x:.0f}" y="{y:.0f}" width="{w:.0f}" height="{h:.0f}" as="geometry"/></mxCell>')

        def line(x1, y1, x2, y2, style, value="", pts=None):
            inner = "".join(f'<mxPoint x="{a:.0f}" y="{b:.0f}"/>' for a, b in (pts or []))
            arr = f'<Array as="points">{inner}</Array>' if pts else ""
            cells.append(f'<mxCell id="{cid()}" value="{q(value)}" style="{style}" edge="1" parent="1">'
                         f'<mxGeometry relative="1" as="geometry"><mxPoint x="{x1:.0f}" y="{y1:.0f}" as="sourcePoint"/>'
                         f'<mxPoint x="{x2:.0f}" y="{y2:.0f}" as="targetPoint"/>{arr}</mxGeometry></mxCell>')

        for key, label, kind in self.parts:
            x, w = self.x[key], self.widths[key]
            top = self.created_at.get(key, self.TOP)
            if kind == "actor":
                vertex(x - 8, top, 16, 28, label, "shape=umlActor;verticalLabelPosition=bottom;verticalAlign=top;"
                                                   "html=1;fontSize=11;")
                ly = top + 46
            else:
                vertex(x - w / 2, top, w, self.HEAD_H, label, "rounded=0;whiteSpace=wrap;html=1;")
                ly = top + self.HEAD_H
            line(x, ly, x, H - 15, "endArrow=none;dashed=1;html=1;")
        for f in self.frames:
            fx0, fx1 = self._frame_x(f)
            vertex(fx0, f["y0"], fx1 - fx0, f["y1"] - f["y0"], f["kind"],
                   "shape=umlFrame;whiteSpace=wrap;html=1;fillColor=none;fontStyle=1;fontSize=11;width=50;height=17;")
            if f["kind"] == "ref":
                vertex(fx0, f["y0"] + 17, fx1 - fx0, f["y1"] - f["y0"] - 17, f["guards"][0][1],
                       "text;html=1;align=center;verticalAlign=middle;fontSize=12;")
                continue
            for i, (gy, guard) in enumerate(f["guards"]):
                if i > 0:
                    line(fx0, gy, fx1, gy, "endArrow=none;dashed=1;html=1;")
                vertex(fx0 + (56 if i == 0 else 6), gy + 2, len(guard) * 6.2 + 14, 18, "[" + guard + "]",
                       "text;html=1;align=left;verticalAlign=middle;fontSize=11;")
        for key, y0, y1, depth in self.acts:
            ax = self.x[key] + (depth - 1) * 6 - 5
            y1 = y1 if y1 is not None else self.y - 10
            vertex(ax, y0, 10, max(y1 - y0, 8), "", "html=1;points=[];perimeter=orthogonalPerimeter;")
        for m in self.msgs:
            x1, x2, y, k = m["x1"], m["x2"], m["y"], m["kind"]
            if k == "self":
                line(x1, y, x2, y + 16, "html=1;endArrow=block;endFill=1;rounded=0;align=left;fontSize=11;"
                                        "verticalAlign=bottom;", m["text"], pts=[(x1 + 34, y), (x1 + 34, y + 16)])
            elif k == "sync":
                line(x1, y, x2, y, "html=1;endArrow=block;endFill=1;fontSize=11;verticalAlign=bottom;", m["text"])
            else:
                line(x1, y, x2, y, "html=1;endArrow=open;dashed=1;fontSize=11;verticalAlign=bottom;", m["text"])
        return ('<mxfile host="Electron"><diagram name="' + q(self.title or self.name) + '" id="' + q(self.name) + '">'
                f'<mxGraphModel dx="{W}" dy="{H}" grid="1" gridSize="10" page="1" pageWidth="{W}" pageHeight="{H}" '
                'math="0" shadow="0"><root><mxCell id="0"/><mxCell id="1" parent="0"/>'
                + "\n".join(cells) + "</root></mxGraphModel></diagram></mxfile>")

    def save(self):
        with open(os.path.join(DIAG, self.name + ".svg"), "w", encoding="utf-8") as f:
            f.write(self.svg())
        with open(os.path.join(DIAG, self.name + ".drawio"), "w", encoding="utf-8") as f:
            f.write(self.drawio())
