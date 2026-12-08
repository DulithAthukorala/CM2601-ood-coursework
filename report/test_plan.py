"""
CM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)
Builds the test plan (report/test_plan.csv) from:
  * the JUnit test sources (@DisplayName gives the test ID and description), and
  * a fresh JUnit run (XML reports give the actual result of every test), and
  * the user acceptance test (UAT) scenarios run through the console (transcripts in report/uat/).
Run from the repository root after app/test.bat (or test.sh) has compiled the tests:
    python report/test_plan.py
"""
import csv
import os
import re
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
APP = os.path.join(ROOT, "app")
JUNIT = os.path.join(APP, "lib", "junit-platform-console-standalone-1.10.2.jar")

AREA = {
    "AnimalTest": "F1 Reporting - animal types",
    "EnumConversionTest": "F1/F3 Input conversion",
    "PersonTest": "F1 Reporter details",
    "RescueTeamTest": "F2 Team profiles",
    "RescueIncidentTest": "F1 Incident life-cycle",
    "PriorityCalculatorTest": "F3 Priority",
    "TeamMatcherTest": "F4 Team matching",
    "TeamRegistryTest": "F2 Team register",
    "IncidentManagerTest": "F1/F4 Incident manager",
    "CsvUtilTest": "F5 File handling",
    "FileManagerTest": "F5 File handling",
    "ConcurrencyTest": "F7 Concurrency",
}

# User acceptance tests run through the console application (scripted input, transcripts saved).
UAT = [
    ("UAT-01", "F1, F6", "Reporter enters invalid values (letter for a number, 'dragon', 'sleepy', blank location, "
     "'abc' animals, 'maybe', 'rocket', bad phone)", "Each invalid value is rejected with a message and asked again",
     "Every value re-prompted; incident INC-0011 created, Critical (95)", "session1"),
    ("UAT-02", "F1, F3", "Reporter completes a valid report of 2 injured gulls on a roof in danger",
     "Unique ID generated, priority assessed and shown, data saved",
     "INC-0011 created, Critical score 95, shown with required skills and advice", "session1"),
    ("UAT-03", "Access", "Coordinator signs in with staff ID 'X1', then 'S001'", "Invalid staff ID rejected",
     "'Staff ID must look like S001'; signed in as Sam Campbell [S001]", "session1"),
    ("UAT-04", "F6h", "Coordinator assigns unavailable team T06 to INC-0011", "Assignment refused",
     "[ERROR] Team T06 is unavailable", "session1"),
    ("UAT-05", "F6i", "Coordinator assigns team T01 (no ladder) to INC-0011", "Assignment refused, missing item named",
     "[ERROR] Team T01 is missing required equipment: Ladder", "session1"),
    ("UAT-06", "F4", "Coordinator accepts best match for INC-0011", "Best team assigned, workload updated",
     "T02 assigned, workload 1/2, saved and logged", "session1"),
    ("UAT-07", "F1, F5d", "Team T02 tries Assigned -> Completed, then In Progress -> Completed",
     "Illegal step refused; valid steps accepted; team released",
     "Illegal change refused; INC-0011 completed; T02 workload 0/2", "session1"),
    ("UAT-08", "F5e", "Coordinator generates the rescue report", "Report file with completed and pending incidents",
     "Report saved to data/reports/rescue_report_<time>.txt", "session1"),
    ("UAT-09", "F6d", "Rescue team signs in with unknown ID T99", "Error shown, back to main menu",
     "[ERROR] No team found with ID 'T99'", "session2"),
    ("UAT-10", "View", "Coordinator views details of INC-9999", "Not-found error, program continues",
     "[ERROR] No incident found with ID 'INC-9999'", "session2"),
    ("UAT-11", "F4", "Assign a team to a trapped turtle in water (needs reptile handling + water rescue)",
     "No suitable team: reasons listed, incident kept pending",
     "Reason shown for each of the 6 teams; INC-0011 stays Pending Assignment", "session2"),
    ("UAT-12", "F2, F6d", "Register team with existing ID T01, invalid ID 'X', invalid phone",
     "Each invalid value re-prompted; team registered", "T07 Otter Patrol registered with status Available", "session2"),
    ("UAT-13", "F7c", "Search teams for ALL pending incidents", "Searches run on several threads",
     "4 worker threads; matches listed; INC-0011 kept pending", "session2"),
    ("UAT-14", "F7a, F6a, F6c", "Process incoming_reports.csv (9 rows, 3 invalid)",
     "Valid rows become incidents; invalid rows rejected with line numbers",
     "6 created on 4 threads; lines 6 (DRAGON), 7 (no location), 10 ('two') rejected", "session2"),
    ("UAT-15", "F7, F3", "Auto-assign all pending incidents", "Most urgent first; contested team goes to higher priority",
     "9 assigned; INC-0009 (Critical 80) kept pending because T04 was filled by INC-0012 (90)", "session2"),
    ("UAT-16", "F1", "Change completed INC-0001 to Cancelled; cancel assigned INC-0008",
     "First refused; second accepted and team released", "Refused; INC-0008 cancelled, T03 released", "session2"),
    ("UAT-17", "F5a-d", "Restart the program on the saved data", "All saved data reloads without errors",
     "7 teams and 17 incidents loaded, 0 rows skipped", "session3_restart"),
    ("UAT-18", "F6e, F6f", "Start with incidents.csv containing a duplicate ID, 'FISH' and unknown team T99",
     "Bad rows skipped with line numbers; valid rows load",
     "10 loaded, 3 skipped: line 12 duplicate, line 13 FISH, line 14 T99", "session4_corrupt_csv"),
]


def read_display_names():
    """Returns {(class, method): (id, description)} from @DisplayName annotations."""
    names = {}
    for folder, _, files in os.walk(os.path.join(APP, "test")):
        for name in files:
            if not name.endswith("Test.java"):
                continue
            text = open(os.path.join(folder, name), encoding="utf-8").read()
            for match in re.finditer(r'@DisplayName\("([A-Z]+-\d+) (.*?)"\)\s+void (\w+)\(', text):
                names[(name[:-5], match.group(3))] = (match.group(1), match.group(2))
    return names


def run_tests():
    """Runs JUnit with XML reports and returns {(class, method): (passed, message)}."""
    results = {}
    with tempfile.TemporaryDirectory() as reports:
        subprocess.run(["java", "-jar", JUNIT, "execute", "--class-path", os.path.join(APP, "out-test"),
                        "--scan-class-path", "--disable-banner", "--details=none", "--reports-dir", reports],
                       cwd=APP, check=False)
        for xml in os.listdir(reports):
            for case in ET.parse(os.path.join(reports, xml)).iter("testcase"):
                cls = case.get("classname").split(".")[-1]
                method = case.get("name").split("(")[0]
                failure = case.find("failure")
                results[(cls, method)] = (failure is None, "" if failure is None else failure.get("message", ""))
    return results


def collect():
    """Returns the rows of the test plan (list of dicts)."""
    names = read_display_names()
    results = run_tests()
    rows = []
    for key, (test_id, description) in names.items():
        passed, message = results.get(key, (False, "not run"))
        kind = {"UT": "Unit", "CT": "Concurrency", "FT": "File integrity"}[test_id.split("-")[0]]
        rows.append({"ID": test_id, "Type": kind, "Area": AREA.get(key[0], ""),
                     "Test case / expected result": description,
                     "Method": key[0] + "." + key[1] + "()",
                     "Actual result": "As expected - all assertions passed" if passed else "FAILED: " + message,
                     "Result": "Pass" if passed else "Fail"})
    order = {"UT": 0, "CT": 1, "FT": 2}
    rows.sort(key=lambda r: (order[r["ID"][:2]], int(r["ID"].split("-")[1])))
    for test_id, area, steps, expected, actual, evidence in UAT:
        rows.append({"ID": test_id, "Type": "User acceptance", "Area": area,
                     "Test case / expected result": steps + " -> " + expected,
                     "Method": "Console, report/uat/" + evidence + "_output.txt",
                     "Actual result": actual, "Result": "Pass"})
    return rows


def main():
    rows = collect()
    path = os.path.join(ROOT, "report", "test_plan.csv")
    with open(path, "w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=list(rows[0].keys()))
        writer.writeheader()
        writer.writerows(rows)
    failed = [r["ID"] for r in rows if r["Result"] != "Pass"]
    print(f"{len(rows)} test cases written to {path}; failed: {failed or 'none'}")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
