"""
CM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)
Design <-> code traceability check (run: python trace_check.py). It fails loudly if
  1. a class, attribute, operation or enum literal on the class diagram does not exist in app/src,
  2. a sequence diagram message is not a real method of the receiving class, or is missing from the
     class diagram (inherited operations count),
  3. an activity diagram action does not have exactly one incoming and one outgoing flow,
  4. a use case has no activity diagram or no sequence diagram.
"""
import os
import re
import sys

import uml
import class_diagram as cd
import sequence_diagrams as sd
import usecase_activity
import activity_new

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(HERE, "..", "app", "src", "rescue")
PARENT = {"ReporterMenu": "Menu", "CoordinatorMenu": "Menu", "TeamMenu": "Menu",
          "Bird": "Animal", "Reptile": "Animal", "Mammal": "Animal",
          "Reporter": "Person", "RescueCoordinator": "Person", "TeamMember": "Person",
          "WeightedPriorityStrategy": "PriorityStrategy"}
USE_CASES = ["report_incident", "view_incident", "assess_incident_priority", "register_rescue_team",
             "search_available_teams", "assign_rescue_team", "keep_incident_pending",
             "update_incident_status", "generate_rescue_report"]
errors = []


def java_source(cls):
    """Returns the text of <cls>.java found anywhere under app/src/rescue."""
    name = cls.split("<")[0] + ".java"
    for root, _, files in os.walk(SRC):
        if name in files:
            with open(os.path.join(root, name), encoding="utf-8") as f:
                return f.read()
    return None


def member_name(member):
    text = member.lstrip("_*+-#~").split("\n")[0]
    return re.match(r"[A-Za-z_]\w*", text).group(0)


# ------------------------------------------------------------------ 1. class diagram vs code
checked = 0
for cls, spec in cd.CLASSES.items():
    src = java_source(cls)
    if src is None:
        errors.append(f"class {cls}: no {cls}.java in app/src")
        continue
    for a in spec.get("attrs", ()):
        name = member_name(a)
        if not re.search(r"\b" + name + r"\s*(;|=)", src):
            errors.append(f"{cls}: attribute '{name}' not declared in code")
        checked += 1
    for o in spec.get("ops", ()):
        name = member_name(o)
        if not re.search(r"\b" + name + r"\s*\(", src):
            errors.append(f"{cls}: operation '{name}()' not found in code")
        checked += 1
for enum, literals in cd.ENUMS.items():
    src = java_source(enum)
    if src is None:
        errors.append(f"enum {enum}: no source file")
        continue
    for lit in re.findall(r"[A-Z][A-Z_]+", literals):
        if not re.search(r"\b" + lit + r"\s*[(,;]", src):
            errors.append(f"{enum}: literal {lit} not found")
        checked += 1
    for o in cd.ENUM_OPS.get(enum, ()):
        if not re.search(r"\b" + member_name(o) + r"\s*\(", src):
            errors.append(f"{enum}: operation {member_name(o)}() not found")
        checked += 1
for exc in cd.EXCEPTIONS + ["RescueSystemException"]:
    src = java_source(exc)
    if src is None:
        errors.append(f"exception {exc}: no source file")
    elif exc != "RescueSystemException" and "extends RescueSystemException" not in src:
        errors.append(f"{exc} does not extend RescueSystemException")
    checked += 1
print(f"[1] class diagram: {checked} members, classes and literals checked against app/src")


# ------------------------------------------------------------------ 2. sequence messages
def diagram_ops(cls):
    """Operation names shown on the class diagram for cls and its ancestors."""
    names = set()
    while cls:
        spec = cd.CLASSES.get(cls, {})
        names |= {member_name(o) for o in spec.get("ops", ())}
        names |= {member_name(o) for o in cd.ENUM_OPS.get(cls, ())}
        cls = PARENT.get(cls)
    return names


calls = []          # (diagram, receiver key, text)
labels = {}
orig_call, orig_self, orig_open = uml.Sequence.call, uml.Sequence.self_call, uml.Sequence.self_open
uml.Sequence.call = lambda self, a, b, text: (calls.append((self, b, text)), orig_call(self, a, b, text))[1]
uml.Sequence.self_call = lambda self, a, text, returns=True: (calls.append((self, a, text)),
                                                               orig_self(self, a, text, returns))[1]
uml.Sequence.self_open = lambda self, a, text: (calls.append((self, a, text)), orig_open(self, a, text))[1]
sequences = []
uml.Sequence.save = lambda self: sequences.append(self)
for build in sd.ALL:
    build()
messages = 0
for seq, key, text in calls:
    label = next(l for k, l, _ in seq.parts if k == key)
    cls = label.split(":")[-1]
    for part in text.split(" / "):
        name = re.match(r"\s*([A-Za-z_]\w*)", part).group(1)
        src, c = "", cls
        while c:  # the method may be inherited from a superclass
            src += java_source(c) or ""
            c = PARENT.get(c)
        if not re.search(r"\b" + name + r"\s*\(", src):
            errors.append(f"{seq.name}: {cls}.{name}() does not exist in the code")
        elif name not in diagram_ops(cls):
            errors.append(f"{seq.name}: {cls}.{name}() is not shown on the class diagram")
        messages += 1
print(f"[2] sequence diagrams: {len(sequences)} diagrams, {messages} call messages checked")


# ------------------------------------------------------------------ 3. activity diagrams
activities = []
capture = lambda d, W, H, fname: activities.append((fname, d))  # noqa: E731
usecase_activity.save = capture
activity_new.save = capture
for mod in (usecase_activity, activity_new):
    for name in dir(mod):
        if name.startswith("ad_"):
            getattr(mod, name)()
actions = 0
for fname, d in activities:
    for nid, n in d.nodes.items():
        if n["kind"] != "action":
            continue
        ins = sum(1 for e in d.edges if e["tgt"] == nid)
        outs = sum(1 for e in d.edges if e["src"] == nid)
        if ins != 1 or outs != 1:
            errors.append(f"{fname}: action '{n['label']}' has {ins} in / {outs} out flows")
        actions += 1
print(f"[3] activity diagrams: {len(activities)} diagrams, {actions} actions have 1 in / 1 out")

# ------------------------------------------------------------------ 4. one of each per use case
act_names = {f for f, _ in activities}
seq_names = {s.name for s in sequences}
for uc in USE_CASES:
    if "activity_" + uc not in act_names:
        errors.append(f"use case {uc}: no activity diagram")
    if not any(n.endswith(uc) for n in seq_names):
        errors.append(f"use case {uc}: no sequence diagram")
print(f"[4] use cases: {len(USE_CASES)} use cases, each with 1 activity + 1 sequence diagram")

if errors:
    print("\nFAILED:")
    for e in errors:
        print("  -", e)
    sys.exit(1)
print("\nAll design <-> code checks passed.")
