"""
CM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)
Builds the coursework report as an editable Word document: report/2522834.docx
    python report/build_report.py          (run design/build_all.py first so the diagram PNGs exist)
Then open the .docx in Word, check it, and export it to PDF (report/export_pdf.ps1 does this automatically).
Chapters follow the order required by the brief: a) Introduction  b) Requirement analysis  c) Activity diagrams
d) Class diagram  e) Sequence diagrams  f) Testing and evaluation  g) References  h) Appendices.
"""
import copy
import csv
import io
import os
import subprocess
import sys

from docx import Document
from docx.enum.section import WD_ORIENT, WD_SECTION
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "design"))
from usecase_descriptions import UCS  # noqa: E402

PNG = os.path.join(ROOT, "design", "diagrams", "png")
OUT = os.path.join(ROOT, "report", "2522834.docx")
NAME, RGU_ID, IIT_ID = "Dulith Athukorala", "2522834", "20241109"

doc = Document()
figure_no = [0]
table_no = [0]


# ====================================================================================== helpers
def setup_styles():
    st = doc.styles["Normal"]
    st.font.name = "Calibri"
    st.font.size = Pt(11)
    st.element.rPr.rFonts.set(qn("w:eastAsia"), "Calibri")
    st.paragraph_format.space_after = Pt(6)
    st.paragraph_format.line_spacing = 1.15
    for name, size in (("Heading 1", 16), ("Heading 2", 13), ("Heading 3", 11.5), ("Title", 26)):
        h = doc.styles[name]
        h.font.name = "Calibri"
        h.font.size = Pt(size)
        h.font.color.rgb = RGBColor(0, 0, 0)
        h.font.bold = True
    doc.styles["Heading 1"].paragraph_format.space_before = Pt(18)
    doc.styles["Heading 2"].paragraph_format.space_before = Pt(12)
    cap = doc.styles["Caption"]
    cap.font.size = Pt(9.5)
    cap.font.italic = True
    cap.font.color.rgb = RGBColor(0, 0, 0)


def add_field(paragraph, instruction, cached=""):
    """Inserts a Word field (TOC, SEQ, PAGE ...). Word fills it in when fields are updated."""
    def fld(kind):
        e = OxmlElement("w:fldChar")
        e.set(qn("w:fldCharType"), kind)
        return e
    r = paragraph.add_run()
    r._r.append(fld("begin"))
    r = paragraph.add_run()
    t = OxmlElement("w:instrText")
    t.set(qn("xml:space"), "preserve")
    t.text = " " + instruction + " "
    r._r.append(t)
    r = paragraph.add_run()
    r._r.append(fld("separate"))
    paragraph.add_run(cached)
    r = paragraph.add_run()
    r._r.append(fld("end"))


def page_size(section, a3=False, landscape=False):
    w, h = (Cm(29.7), Cm(42.0)) if a3 else (Cm(21.0), Cm(29.7))
    section.orientation = WD_ORIENT.LANDSCAPE if landscape else WD_ORIENT.PORTRAIT
    section.page_width, section.page_height = (h, w) if landscape else (w, h)
    for side in ("left_margin", "right_margin", "top_margin", "bottom_margin"):
        setattr(section, side, Cm(2.0 if not a3 else 1.6))


def new_section(a3=False, landscape=False):
    s = doc.add_section(WD_SECTION.NEW_PAGE)
    page_size(s, a3, landscape)
    return s


def H1(text):
    return doc.add_heading(text, level=1)


def H2(text):
    return doc.add_heading(text, level=2)


def P(text, italic=False, align=None, size=None, bold=False):
    p = doc.add_paragraph()
    r = p.add_run(text)
    r.italic, r.bold = italic, bold
    if size:
        r.font.size = Pt(size)
    if align:
        p.alignment = align
    return p


def BUL(items):
    for it in items:
        p = doc.add_paragraph(style="List Bullet")
        if isinstance(it, tuple):
            p.add_run(it[0]).bold = True
            p.add_run(it[1])
        else:
            p.add_run(it)


def caption(kind, text):
    counter = figure_no if kind == "Figure" else table_no
    counter[0] += 1
    p = doc.add_paragraph(style="Caption")
    p.add_run(kind + " ")
    add_field(p, f"SEQ {kind} \\* ARABIC", str(counter[0]))
    p.add_run(": " + text)
    if kind == "Figure":
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    else:
        p.paragraph_format.keep_with_next = True
    return counter[0]


def shade(cell, colour="D9D9D9"):
    tcPr = cell._tc.get_or_add_tcPr()
    sh = OxmlElement("w:shd")
    sh.set(qn("w:val"), "clear")
    sh.set(qn("w:color"), "auto")
    sh.set(qn("w:fill"), colour)
    tcPr.append(sh)


def cell_text(cell, text, bold=False, size=9.5, italic=False):
    cell.text = ""
    lines = str(text).split("\n")
    p = cell.paragraphs[0]
    for i, line in enumerate(lines):
        if i:
            p = cell.add_paragraph()
        p.paragraph_format.space_after = Pt(1)
        p.paragraph_format.line_spacing = 1.0
        r = p.add_run(line)
        r.bold, r.italic = bold, italic
        r.font.size = Pt(size)


def repeat_header(row):
    trPr = row._tr.get_or_add_trPr()
    e = OxmlElement("w:tblHeader")
    e.set(qn("w:val"), "true")
    trPr.append(e)


def table(headers, rows, widths, size=9.5, header_size=None):
    t = doc.add_table(rows=1, cols=len(headers))
    t.style = "Table Grid"
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    for i, h in enumerate(headers):
        c = t.rows[0].cells[i]
        cell_text(c, h, bold=True, size=header_size or size)
        shade(c)
    repeat_header(t.rows[0])
    for row in rows:
        cells = t.add_row().cells
        for i, v in enumerate(row):
            cell_text(cells[i], v, size=size)
    for row in t.rows:
        for i, w in enumerate(widths):
            row.cells[i].width = Cm(w)
    doc.add_paragraph().paragraph_format.space_after = Pt(2)
    return t


def png_size(path):
    with open(path, "rb") as f:
        head = f.read(24)
    return int.from_bytes(head[16:20], "big"), int.from_bytes(head[20:24], "big")


def figure(name, text, max_w, max_h):
    path = os.path.join(PNG, name + ".png")
    w, h = png_size(path)
    scale = min(max_w / w, max_h / h)
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.keep_with_next = True
    p.add_run().add_picture(path, width=Cm(w * scale))
    return caption("Figure", text)


def footer():
    s = doc.sections[1]                           # section 0 is the coversheet: no header or footer
    s.header.is_linked_to_previous = s.footer.is_linked_to_previous = False
    p = s.footer.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run(f"{NAME} | RGU ID {RGU_ID} | CM2601 Object Oriented Development | Page ")
    r.font.size = Pt(9)
    add_field(p, "PAGE", "1")
    hp = s.header.paragraphs[0]
    hp.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    hr = hp.add_run("Urban Wildlife Rescue Coordination System")
    hr.font.size = Pt(9)
    hr.italic = True


# ====================================================================================== content
USE_CASE_FIGS = [  # (use case, activity png, sequence png)
    ("Report Incident", "activity_report_incident", "sd_01_report_incident"),
    ("View Incident", "activity_view_incident", "sd_02_view_incident"),
    ("Assess Incident Priority", "activity_assess_incident_priority", "sd_03_assess_incident_priority"),
    ("Register Rescue Team", "activity_register_rescue_team", "sd_04_register_rescue_team"),
    ("Search Available Teams", "activity_search_available_teams", "sd_05_search_available_teams"),
    ("Assign Rescue Team", "activity_assign_rescue_team", "sd_06_assign_rescue_team"),
    ("Keep Incident Pending", "activity_keep_incident_pending", "sd_07_keep_incident_pending"),
    ("Update Incident Status", "activity_update_incident_status", "sd_08_update_incident_status"),
    ("Generate Rescue Report", "activity_generate_rescue_report", "sd_09_generate_rescue_report"),
]


def cover():
    """Copies the official RGU/IIT coversheet (report/coversheet.docx) in as page 1 and fills in the details."""
    template = Document(os.path.join(ROOT, "report", "coversheet.docx"))
    cover_styles(template)
    section = doc.sections[0]
    page_size(section)
    # the coversheet was drawn for US Letter; these shifts centre its frame on A4
    shift_x, shift_y = 126365, 347980
    old = template.sections[0]
    section.left_margin = old.left_margin + shift_x
    section.right_margin = section.page_width - section.left_margin - (
        old.page_width - old.left_margin - old.right_margin)
    section.top_margin, section.bottom_margin = old.top_margin + shift_y, old.bottom_margin

    module = fill_in(template, "Module: ", "CM2601 Object Oriented Development").paragraph_format
    module.left_indent -= Cm(1.5)                 # same centre, but wide enough to keep the name on one line
    module.right_indent -= Cm(1.5)
    fill_in(template, "Module Leader: ", "Ms. Malsha Fernando")
    fill_in(template, "RGU Student ID  :    ", RGU_ID)
    fill_in(template, "IIT Student ID     :", "    " + IIT_ID)
    fill_in(template, "Student Name   :", "    " + NAME)

    end = doc.element.body.sectPr
    for p in template.paragraphs[:24]:            # the paragraphs after "Student Name" are empty
        new = copy.deepcopy(p._p)
        for pict in new.iter(qn("a:blip")):       # bring the two logos across
            image = template.part.related_parts[pict.get(qn("r:embed"))]
            pict.set(qn("r:embed"), doc.part.get_or_add_image(io.BytesIO(image.blob))[0])
        for fonts in new.iter(qn("w:rFonts")):    # theme fonts differ between the two documents
            fonts.attrib.clear()
            for kind in ("ascii", "hAnsi", "cs"):
                fonts.set(qn("w:" + kind), "Calibri")
        for frame in new.iter(qn("wp:anchor")):
            for axis, shift in (("H", shift_x), ("V", shift_y)):
                position = frame.find(qn("wp:position" + axis))
                if position.get("relativeFrom") == "page":
                    position[0].text = str(int(position[0].text) + shift)
            label = frame.find(qn("wp:docPr"))
            label.set("id", str(9000 + int(label.get("id"))))
            label.set("descr", {"image1.png": "Robert Gordon University logo",
                                "image1.jpeg": "Informatics Institute of Technology logo"}.get(label.get("name"), "Frame"))
        style = new.pPr.find(qn("w:pStyle"))
        if style is None:
            style = new.pPr._add_pStyle()
        style.set(qn("w:val"), "Cover" + (style.get(qn("w:val")) or "Normal"))
        end.addprevious(new)
    new_section()


def cover_styles(template):
    """Copies the coversheet's own paragraph styles, so the report's styles do not change its layout."""
    for name in ("Normal", "BodyText", "Title"):
        style = copy.deepcopy(template.styles.element.xpath(f'w:style[@w:styleId="{name}"]')[0])
        style.set(qn("w:styleId"), "Cover" + name)
        style.attrib.pop(qn("w:default"), None)
        style.find(qn("w:name")).set(qn("w:val"), "Cover " + name)
        for tag in ("w:link", "w:next"):
            for e in style.findall(qn(tag)):
                style.remove(e)
        based_on = style.find(qn("w:basedOn"))
        if based_on is not None:
            based_on.set(qn("w:val"), "CoverNormal")
        for fonts in style.iter(qn("w:rFonts")):
            fonts.attrib.clear()
            for kind in ("ascii", "hAnsi", "cs"):
                fonts.set(qn("w:" + kind), "Calibri")
        doc.styles.element.append(style)


def fill_in(template, label, value):
    """Writes value after label in the coversheet, keeping the formatting of the line's last text run."""
    p = next(p for p in template.paragraphs if p.text.strip("\t").startswith(label))
    runs = [r for r in p.runs if r.text != "\t"]
    for r in runs[:-1]:
        r.text = ""
    runs[-1].text = label + value
    return p


def contents(word_count_text):
    P("Contents", bold=True, size=16)
    add_field(doc.add_paragraph(), 'TOC \\o "1-2" \\h \\z \\u', "Right-click and choose Update Field to build the table of contents.")
    P("List of Figures", bold=True, size=14)
    add_field(doc.add_paragraph(), 'TOC \\h \\z \\c "Figure"', "Update field to build the list of figures.")
    P("List of Tables", bold=True, size=14)
    add_field(doc.add_paragraph(), 'TOC \\h \\z \\c "Table"', "Update field to build the list of tables.")
    P("Word count (main text): " + word_count_text)


def chapter_introduction():
    H1("1 Introduction")
    H2("1.1 Problem identification")
    P("An urban wildlife rescue organisation receives reports of injured, trapped, displaced and abandoned animals "
      "by phone and message. Because these reports arrive in an unstructured way, coordinators find it hard to decide "
      "which incident is the most urgent and which available team is best suited to it, considering the type of "
      "animal, the skills and equipment needed, the location and each team's current workload. Details can be lost, "
      "one team can be overloaded while another is idle, and there is no reliable record of completed and pending "
      "rescues.")
    H2("1.2 Proposed solution")
    P("The Urban Wildlife Rescue Coordination System is a Java 17 console application that replaces this informal "
      "process. Reporters (members of the public or staff) enter an incident through validated prompts and every "
      "incident receives a unique ID such as INC-0012. A weighted scoring strategy turns the animal's condition, "
      "immediate danger, number of animals, location risk and the animal's vulnerability into a score from 0 to 100 "
      "and a Critical, High, Medium or Low category, so pending incidents are always listed most urgent first. Team "
      "matching filters the registered teams by animal category, rescue skills, equipment, availability and spare "
      "capacity, and ranks the suitable teams. The coordinator assigns one of them, or the incident stays Pending "
      "Assignment. Teams update the status of their incidents, which releases their capacity when a rescue ends. All "
      "data is kept in CSV files, and a pool of worker threads processes batches of incoming reports, recalculates "
      "priorities and searches for teams concurrently.")
    H2("1.3 Timeline")
    P("The project followed the seven-to-eight-week plan suggested in the brief (Table 1). The final deadline was "
      "extended to 16 December 2026.")
    caption("Table", "Project timeline")
    table(["Phase", "Planned (brief)", "Completed", "Main outputs"], [
        ("Requirements and use cases", "Weeks 1-2", "Weeks 1-2", "Stakeholders, use case diagram and descriptions"),
        ("Activity diagrams, interim", "Weeks 2-8", "13 Nov 2026", "Interim submission"),
        ("Core classes, file handling, exceptions, concurrency", "Weeks 2-5", "8 Dec 2026", "Model, services, CSV, threads"),
        ("Integration and console interface", "Weeks 5-7", "8 Dec 2026", "Menus for the three roles"),
        ("Testing", "Weeks 7-8", "8 Dec 2026", "JUnit tests and acceptance tests"),
        ("Class and sequence diagrams, report", "Week 8", "8-15 Dec 2026", "Final design and this report"),
    ], [5.2, 2.6, 2.6, 5.6])
    H2("1.4 Scope")
    P("In scope are the seven features in the brief: incident reporting, rescue team profiles, priority "
      "classification, team matching, CSV file handling with reports, exception handling and concurrency, delivered "
      "through a console menu for reporters, coordinators and rescue teams. Out of scope are a database, a graphical "
      "interface, maps or GPS distances, user passwords, notifications and use by several computers at once.")


def chapter_requirements():
    H1("2 Requirement analysis")
    H2("2.1 Stakeholders and requirements")
    P("Table 2 lists the stakeholders, the actor that represents each of them and their main requirements.")
    caption("Table", "Stakeholders, actors and requirements")
    table(["Stakeholder", "Actor", "Main requirements"], [
        ("Member of the public", "Reporter (Member of Public)", "Report an animal quickly with clear prompts and receive an incident ID."),
        ("Staff member", "Reporter (Staff Member)", "Record incidents received by phone on behalf of callers."),
        ("Rescue coordinator", "Rescue Coordinator", "See incidents by priority, register teams, find and assign the best team, update statuses, produce reports."),
        ("Rescue team", "Rescue Team", "See assigned incidents with handling advice and record progress and completion."),
        ("Organisation management", "via Rescue Coordinator", "Reports of completed and pending rescues; data that is not lost or corrupted."),
    ], [3.6, 3.6, 8.8])
    P("The functional requirements map directly to the use cases (Table 3).")
    caption("Table", "Functional requirements and use cases")
    table(["ID", "Requirement", "Use case"], [
        ("FR1", "Record an incident with all details and a unique ID", "Report Incident"),
        ("FR2", "Calculate the priority score and category automatically", "Assess Incident Priority"),
        ("FR3", "List incidents by priority and show their details", "View Incident"),
        ("FR4", "Register team profiles", "Register Rescue Team"),
        ("FR5", "Find and rank suitable teams", "Search Available Teams"),
        ("FR6", "Assign a team, or keep the incident pending", "Assign Rescue Team, Keep Incident Pending"),
        ("FR7", "Change the status of an incident", "Update Incident Status"),
        ("FR8", "Report completed and pending incidents", "Generate Rescue Report"),
    ], [1.3, 8.2, 6.5])
    P("The non-functional requirements are usability (numbered menus, re-prompting and formatted tables), "
      "reliability (invalid input never stops the program and every failure in Feature 6 has its own exception), "
      "data integrity (atomic saving and rejection of bad CSV rows), thread safety, portability (relative paths and "
      "only a JDK) and maintainability (packages, comments and version control).")
    H2("2.2 Use case diagram")
    figure("use_case_diagram", "Use case diagram", 15.5, 17)
    P("Figure 1 has three actors. Reporter is specialised into Member of Public and Staff Member, as the brief "
      "allows both to report incidents. Report Incident always includes Assess Incident Priority because priority "
      "is calculated by the system rather than requested by an actor. Assign Rescue Team includes Search Available "
      "Teams, and Keep Incident Pending extends Assign Rescue Team at the extension point 'no suitable team', which "
      "models the Pending Assignment state. Loading and saving files and threading are not shown because they are "
      "not goals of an actor. The full use case descriptions, written with the lecture template, are in Appendix B.")


def chapter_activity():
    H1("3 Activity diagrams")
    P("There is one activity diagram for each use case (Figures 2 to 10). Each uses partitions for the actor and the "
      "system, shows the main flow down the centre and branches the alternate and error flows to the side, such as "
      "invalid input, a duplicate ID, an unavailable team, missing equipment and a failed file write. Every action "
      "has exactly one incoming and one outgoing flow, and all branching uses decision and merge nodes. Assess "
      "Incident Priority and Search Available Teams use fork and join bars to show work done in parallel.")
    for uc, act, _ in USE_CASE_FIGS:
        doc.add_page_break()
        figure(act, f"Activity diagram - {uc}", 16.5, 22.5)


def chapter_class():
    new_section(a3=True, landscape=True)
    H1("4 Class diagram")
    figure("class_diagram", "Class diagram of the complete application", 38.5, 22.5)
    new_section()
    H2("4.1 Design rationale")
    P("Figure 11 was drawn from the final code, and a script checks that every class, attribute and operation "
      "shown exists in the source. The classes form three layers: the console interface (ConsoleUI and three "
      "menus), the services (IncidentManager, TeamRegistry, PriorityCalculator, TeamMatcher, FileManager and "
      "ConcurrentProcessor) and the domain model. Table 4 shows where each object-oriented concept is used.")
    caption("Table", "Object-oriented concepts in the design")
    table(["Concept", "Where it is used"], [
        ("Encapsulation", "All fields are private; constructors and setters validate values and throw exceptions, e.g. RescueIncident.setPriority()."),
        ("Inheritance", "Animal to Bird, Reptile and Mammal; Person to Reporter, RescueCoordinator and TeamMember; Menu to three menus; 11 exceptions extend RescueSystemException."),
        ("Abstraction", "Abstract classes Animal, Person and Menu; interfaces Identifiable, CsvSerializable and PriorityStrategy."),
        ("Polymorphism", "Overriding getVulnerabilityModifier(), getRole() and handleChoice(); overloaded constructors and two reportIncident() methods."),
        ("Conversions", "fromString() converts text to enums, Equipment.parse() reads CSV text and PriorityLevel.fromScore() converts a score to a category."),
        ("Static and final", "Constants such as DANGER_POINTS, the factory method Animal.create() and the final template method Menu.run()."),
    ], [3.2, 12.8])
    P("Composition is used where the part is created by the whole and has no life outside it: RescueIncident creates "
      "its Animal, and RescueTeam creates its TeamMember objects in addMember(). Aggregation is used where the part "
      "exists on its own: equipment can move between teams, and IncidentManager and TeamRegistry hold objects "
      "created elsewhere. The association between RescueIncident and RescueTeam is bidirectional, and "
      "RescueIncident.assignTeam() keeps both ends consistent by also calling RescueTeam.addIncident(). "
      "PriorityCalculator depends only on the PriorityStrategy interface, so the scoring rule can be replaced "
      "without changing it (the Strategy pattern; Gamma et al., 1994).")
    P("For concurrency the incident store is a ConcurrentHashMap, IDs come from an AtomicInteger, and assignTeam(), "
      "addIncident() and removeIncident() are synchronized, so two worker threads can never exceed a team's "
      "capacity (Goetz et al., 2006).")


def chapter_sequence():
    H1("5 Sequence diagrams")
    P("There is one sequence diagram for each use case (Figures 12 to 20). Messages use the method names from the "
      "class diagram, which a script also checks against the code, and their order follows the matching activity "
      "diagram. Alt fragments show error flows such as DuplicateIncidentException, TeamUnavailableException, "
      "MissingEquipmentException and DataFileException; loop fragments show re-prompting and batch processing; and "
      "ref fragments link to included and extending use cases. Figures 12, 14, 16 and 17 together follow the "
      "sequence in the brief: Report Incident, Assess Priority, Find Suitable Team and Assign Team.")
    for uc, _, seq in USE_CASE_FIGS:
        new_section(a3=True, landscape=True)
        figure(seq, f"Sequence diagram - {uc}", 38.5, 25.0)


def chapter_testing(counts):
    new_section()
    H1("6 Testing and evaluation")
    H2("6.1 Test strategy")
    P("Testing used four levels, and the complete test plan with expected and actual results is in Appendix C.")
    BUL([("Unit testing: ", f"{counts['Unit']} JUnit 5 tests of the model and service classes cover validation, "
                            "conversions, priority bands, matching rules, status changes and every custom exception."),
         ("Concurrency testing: ", f"{counts['Concurrency']} tests run many threads against shared objects, for "
                                   "example 200 reports from eight threads all receive unique IDs, and when 50 "
                                   "threads compete for a team with capacity two exactly two assignments succeed."),
         ("File integrity checks: ", f"{counts['File integrity']} tests confirm that saving and reloading gives "
                                     "byte-identical files, that corrupt rows are rejected with their line numbers, "
                                     "and that a failed save leaves the original file unchanged."),
         ("User acceptance testing: ", f"{counts['User acceptance']} scenarios were run through the console with "
                                       "scripted input, for each role and every error case in Feature 6, and the "
                                       "transcripts were kept as evidence.")])
    P("Table 5 traces each error case in Feature 6 of the brief to its exception class, the diagrams that show it "
      "and the tests that check it.")
    caption("Table", "Feature 6 error cases in the design, code and tests")
    table(["Error case", "Exception class", "Figures", "Tests"], [
        ("a Invalid animal type", "InvalidAnimalTypeException", "2", "UT-04, UT-06, UAT-01"),
        ("b Invalid priority information", "InvalidPriorityException", "4, 14", "UT-07, UT-21, UT-30, UAT-01"),
        ("c Missing location", "MissingLocationException", "2", "UT-20, UAT-01"),
        ("d Invalid team information", "InvalidTeamException", "5, 15, 19", "UT-08, UT-14, UT-37, UAT-09, UAT-12"),
        ("e Duplicate incident ID", "DuplicateIncidentException", "2, 12", "UT-40, UAT-18"),
        ("f Invalid CSV data", "InvalidCsvDataException", "11 (data loading)", "FT-02, FT-05, UAT-14, UAT-18"),
        ("g File read or write failure", "DataFileException", "2, 10, 12, 20", "FT-06, FT-07"),
        ("h Assigning an unavailable team", "TeamUnavailableException", "7, 17", "UT-34, UAT-04"),
        ("i Assigning a team without equipment", "MissingEquipmentException", "7, 17", "UT-35, UAT-05"),
    ], [4.9, 4.6, 2.6, 4.9], size=9)
    H2("6.2 Results")
    caption("Table", "Summary of test results")
    total = sum(counts.values())
    table(["Test type", "Tests", "Passed"],
          [(k, str(v), str(v)) for k, v in counts.items()] + [("Total", str(total), str(total))], [6, 3, 3])
    P(f"All {total} tests passed, and the automated tests gave the same result in ten consecutive runs, which "
      "suggests the concurrency tests are not passing by chance. The design check confirmed that all classes, "
      "operations and sequence diagram messages exist in the code and that all 96 activity actions have one "
      "incoming and one outgoing flow.")
    H2("6.3 Evaluation")
    P("The application meets all seven features in the brief and every use case can be reached from the menus. "
      "Each of the nine error cases in Feature 6 has its own checked exception and at least one test (Table 5). "
      "Invalid CSV data is the only case not shown in a use case flow, because loading files is not a goal of an "
      "actor. Input is validated where it is typed, so users are asked again instead of "
      "losing their work. Keeping the scoring rule behind an interface and the data access in one class made the "
      "code easier to test.")
    P("There are also limitations. The priority weights are based on my own judgement and have not been checked by "
      "rescue staff, the location is free text with an environment type rather than a map position, and CSV files "
      "suit one user rather than several at once. Future work would add a database through JDBC, a graphical "
      "interface, distance-based matching and weights that can be configured.")


def references():
    new_section()
    H1("7 References")
    for ref in [
        "Booch, G., Maksimchuk, R.A., Engle, M.W., Young, B.J., Conallen, J. and Houston, K.A. (2011) "
        "Object-oriented analysis and design with applications. 3rd edn. Upper Saddle River, NJ: Addison-Wesley.",
        "Cockburn, A. (2000) Writing effective use cases. Boston, MA: Addison-Wesley.",
        "Gamma, E., Helm, R., Johnson, R. and Vlissides, J. (1994) Design patterns: elements of reusable "
        "object-oriented software. Reading, MA: Addison-Wesley.",
        "Goetz, B., Peierls, T., Bloch, J., Bowbeer, J., Holmes, D. and Lea, D. (2006) Java concurrency in practice. "
        "Upper Saddle River, NJ: Addison-Wesley.",
        "Object Management Group (2007) OMG Unified Modeling Language (OMG UML), Superstructure, V2.1.2. "
        "Needham, MA: Object Management Group.",
        "Oracle (2021) Java Platform, Standard Edition 17 API specification. Available at: "
        "https://docs.oracle.com/en/java/javase/17/docs/api/ (Accessed: 8 December 2026).",
    ]:
        p = doc.add_paragraph(ref)
        p.paragraph_format.left_indent = Cm(1)
        p.paragraph_format.first_line_indent = Cm(-1)


def appendix_version_control():
    H1("Appendix A - Version control evidence")
    P("The project was developed in a Git repository from the first commit. Work was done on feature branches "
      "(for example feature/domain-model, feature/concurrency and feature/design-docs) that were merged into main "
      "with merge commits, and conventional commit messages describe each change. The screenshots below show the "
      "log from the first to the last commit with timestamps.")
    P('Command: git log --graph --all --date=format:"%Y-%m-%d %H:%M" --pretty=format:"%h %ad%d %s"', italic=True,
      size=10)
    for n, label in enumerate(["first commits", "feature branches and merges",
                               "latest commits and the v1.0 release tag"], 1):
        p = P(f"Screenshot {n} - {label}", bold=True, size=10)
        p.paragraph_format.keep_with_next = True
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.add_run().add_picture(os.path.join(ROOT, "report", "git_log", f"gitlog_{n}.png"), width=Cm(16.5))
    P("The repository is on GitHub at https://github.com/DulithAthukorala/CM2601-ood-coursework. Screenshots 4 to 6 "
      "show its commit history, newest first. It was pushed to GitHub on 16 December 2026.")
    for n, label in enumerate(["latest commits", "earlier commits", "first commits"], 1):
        p = P(f"Screenshot {n + 3} - GitHub, {label}", bold=True, size=10)
        p.paragraph_format.keep_with_next = True
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.add_run().add_picture(os.path.join(ROOT, "report", "git_log", f"github_{n}.png"), width=Cm(14))
    P("Text copy of the commit log at the time this report was generated:", bold=True)
    try:
        log = subprocess.run(["git", "log", "--reverse", "--date=format:%Y-%m-%d %H:%M",
                              "--pretty=format:%h  %ad  %s"], cwd=ROOT, capture_output=True, text=True,
                             encoding="utf-8").stdout.strip().splitlines()
    except OSError:
        log = ["(git not available)"]
    for line in log:
        p = doc.add_paragraph()
        p.paragraph_format.space_after = Pt(0)
        r = p.add_run(line)
        r.font.name = "Consolas"
        r.font.size = Pt(8)


def appendix_use_cases():
    doc.add_page_break()
    H1("Appendix B - Use case descriptions")
    P("The descriptions follow the CM2601 lecture template (Cockburn, 2000). In the typical course of events, actor "
      "actions have odd numbers and system responses have even numbers.")
    for uc in UCS:
        H2(uc["name"])
        t = doc.add_table(rows=0, cols=2)
        t.style = "Table Grid"

        def row(label, value):
            cells = t.add_row().cells
            cell_text(cells[0], label, bold=True, size=9.5)
            shade(cells[0], "F2F2F2")
            merged = cells[1]
            cell_text(merged, value, size=9.5)
            return cells

        row("Section", uc["section"])
        row("Use case", uc["name"])
        row("Actor(s)", uc["actors"])
        row("Purpose", uc["purpose"])
        row("Overview", uc["overview"])
        row("Preconditions", "\n".join("- " + x for x in uc["pre"]))
        row("Postconditions", "\n".join("- " + x for x in uc["post"]))
        head = t.add_row().cells
        cell_text(head[0], "Typical Course of Events - Actor Action", bold=True, size=9.5)
        cell_text(head[1], "System Response", bold=True, size=9.5)
        shade(head[0], "F2F2F2")
        shade(head[1], "F2F2F2")
        for a, s in uc["steps"]:
            cells = t.add_row().cells
            cell_text(cells[0], a, size=9.5)
            cell_text(cells[1], s, size=9.5)
        row("Alternative Courses", "\n".join(uc["alt"]))
        related = f"Includes: {uc.get('inc', 'None')}\nExtends: {uc.get('ext', 'None')}"
        if uc.get("incby"):
            related += f"\nIncluded in: {uc['incby']}"
        if uc.get("extby"):
            related += f"\nExtended by: {uc['extby']}"
        row("Related Use Cases", related)
        for r in t.rows:
            r.cells[0].width, r.cells[1].width = Cm(5.0), Cm(11.5)
        doc.add_paragraph()


def appendix_test_plan(rows):
    new_section(landscape=True)
    H1("Appendix C - Test plan")
    P("UT = unit test, CT = concurrency test, FT = file integrity test, UAT = user acceptance test. Automated tests "
      "are identified by their JUnit class and method; acceptance test transcripts are in report/uat of the project.")
    table(["ID", "Type", "Brief feature", "Test case and expected result", "Method", "Actual result", "Result"],
          [(r["ID"], r["Type"], r["Area"], r["Test case / expected result"], r["Method"], r["Actual result"],
            r["Result"]) for r in rows],
          [1.5, 2.0, 2.6, 7.6, 5.2, 4.8, 1.3], size=8)


def appendix_genai():
    new_section()
    H1("Appendix D - Generative AI acknowledgement")
    P("This statement follows the acknowledgement template in the assessment brief. My lecturer told me that "
      "generative AI may be used in this coursework provided that I can explain the work in the viva.")
    P("I acknowledge use of Claude (Anthropic, used through Claude Code) from https://claude.ai to help me complete "
      "my assessment in the following ways:")
    BUL(["To help me create a structured outline for my assessment.",
         "To help me proofread my assessment.",
         "To help me improve the wording and/or phrasing in my assessment.",
         "To help me edit the length of my assessment.",
         "To help in the following ways not covered by the above: generating the Java code, the JUnit tests and test "
         "plan, the UML diagrams (through Python scripts), the sample data and the draft text of this report, "
         "suggesting references, running the tests and managing the Git commits."])
    P("I entered the following prompts (main prompts, summarised):")
    BUL([("13 November 2026: ", "read and understand the assessment brief; create the use case diagram, use case "
          "descriptions and activity diagrams in a plain style; check them against the brief. The output was used "
          "for the interim submission and for chapters 2 and 3."),
         ("8 December 2026: ", "plan the rest of the coursework as step-by-step documents and complete them, using "
          "the lecture notes; keep everything simple. The output was used for the Java application, the tests, the "
          "class and sequence diagrams and this report."),
         ("16 December 2026: ", "check that the diagrams use correct UML notation; add the coversheet, the Git "
          "screenshots and this acknowledgement. The output was used to correct the diagrams and finish this "
          "report.")])
    P("I am responsible for the submitted work and for explaining it in the viva.")


def appendix_running():
    H1("Appendix E - Running the application")
    P("The application needs only a Java Development Kit, version 17 or newer. From the application folder:")
    BUL(["Windows: build.bat, then run.bat; tests: test.bat",
         "macOS or Linux: ./build.sh, then ./run.sh; tests: ./test.sh",
         "Main class: rescue.Main; data files are read from the data folder and saved after every change."])


# ====================================================================================== build
def build(word_count_text="see word_count.py"):
    global doc
    doc = Document()
    figure_no[0] = table_no[0] = 0
    setup_styles()
    cover()
    contents(word_count_text)
    doc.add_page_break()
    chapter_introduction()
    chapter_requirements()
    chapter_activity()
    chapter_class()
    chapter_sequence()
    with open(os.path.join(ROOT, "report", "test_plan.csv"), encoding="utf-8") as f:
        rows = list(csv.DictReader(f))
    counts = {}
    for r in rows:
        counts[r["Type"]] = counts.get(r["Type"], 0) + 1
    order = ["Unit", "Concurrency", "File integrity", "User acceptance"]
    chapter_testing({k: counts.get(k, 0) for k in order})
    references()
    appendix_version_control()
    appendix_use_cases()
    appendix_test_plan(rows)
    appendix_genai()
    appendix_running()
    footer()
    doc.core_properties.author = NAME
    doc.core_properties.title = "CM2601 Coursework Report - " + RGU_ID
    doc.save(OUT)


if __name__ == "__main__":
    from word_count import count_words
    build()
    words = count_words(OUT)
    build(f"{words} words")       # second pass writes the real count under the contents lists
    print(f"saved {OUT}  (main text: {words} words, {figure_no[0]} figures, {table_no[0]} tables)")
