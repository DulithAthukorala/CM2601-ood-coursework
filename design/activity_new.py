"""
CM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)
The five activity diagrams added after the interim, so every use case has one
(View Incident, Assess Incident Priority, Search Available Teams, Keep Incident Pending,
Generate Rescue Report). Rules from the Week 4 lecture: every action has exactly one
incoming and one outgoing flow; decisions and merges are diamonds; guards in [brackets];
fork/join bars for flows that can run at the same time.
"""
from uml import Diagram, act, dec, bar, start, end, zig, save, L0, MAIN, SIDE


def ad_view_incident():
    d = Diagram("Activity - View Incident")
    d.node("lane0", "lane", 20, 20, 230, 720, "Rescue Coordinator /\nRescue Team")
    d.node("lane1", "lane", 250, 20, 440, 720, "System")
    start(d, L0, 75)
    act(d, "a1", L0, 135, "Select View Incident")
    act(d, "s1", MAIN, 135, "Retrieve incidents in\npriority order (a team sees\nonly its own incidents)")
    dec(d, "d1", MAIN, 215)
    act(d, "e1", SIDE, 215, "Display 'No incidents\nto show'")
    end(d, SIDE, 285, "end2")
    act(d, "s2", MAIN, 285, "Display incident list\n(Critical first)")
    dec(d, "m0", L0, 365)
    act(d, "a2", L0, 430, "Enter an incident ID")
    act(d, "s3", MAIN, 430, "Find the incident")
    dec(d, "d2", MAIN, 500)
    act(d, "e2", SIDE, 500, "Display 'not found or\nnot your incident' error")
    act(d, "s4", MAIN, 590, "Display animal, condition,\nlocation, priority, status,\nassigned team and advice")
    end(d, MAIN, 680)

    d.edge("start", "a1", "flow")
    d.edge("a1", "s1", "flow")
    d.edge("s1", "d1", "flow")
    d.edge("d1", "e1", "flow", "[no incidents]", loff=(0, -10))
    d.edge("e1", "end2", "flow")
    d.edge("d1", "s2", "flow", "[incidents found]", lpos=0.45)
    zig(d, "s2", "m0")
    d.edge("m0", "a2", "flow")
    d.edge("a2", "s3", "flow")
    d.edge("s3", "d2", "flow")
    d.edge("d2", "e2", "flow", "[not found]", loff=(0, -10))
    d.edge("e2", "m0", "flow", pts=[(SIDE, 365)])
    d.edge("d2", "s4", "flow", "[found]", lpos=0.4)
    d.edge("s4", "end", "flow")
    save(d, 710, 760, "activity_view_incident")


def ad_assess_priority():
    d = Diagram("Activity - Assess Incident Priority")
    d.node("lane1", "lane", 20, 20, 710, 710, "System (included in Report Incident)")
    cx = 370
    start(d, cx, 75)
    act(d, "s1", cx, 140, "Read condition, immediate danger,\nnumber of animals, environment\nand animal type")
    dec(d, "d1", cx, 220)
    act(d, "e1", 565, 220, "Report invalid priority\ninformation and flag the\nincident for review")
    end(d, 695, 220, "end2")
    bar(d, "f1", cx, 285, 640)
    xs = [110, 280, 455, 620]
    labels = ["Condition points\n(40/35/25/15)", "Danger points\n(+30 if yes)", "Group size points\n(0 / 8 / 15)",
              "Environment risk +\nvulnerability points"]
    for i, (x, lbl) in enumerate(zip(xs, labels)):
        act(d, f"p{i}", x, 345, lbl)
    bar(d, "j1", cx, 405, 640)
    act(d, "s2", cx, 460, "Add the points and limit\nthe score to 0-100")
    act(d, "s3", cx, 545, "Map score to category: Critical >= 75,\nHigh 55-74, Medium 35-54, Low < 35")
    act(d, "s4", cx, 625, "Record score and category\non the incident")
    end(d, cx, 700)

    d.edge("start", "s1", "flow")
    d.edge("s1", "d1", "flow")
    d.edge("d1", "e1", "flow", "[missing or\ninvalid]", loff=(0, -16))
    d.edge("e1", "end2", "flow")
    d.edge("d1", "f1", "flow", "[all valid]", lpos=0.5, loff=(28, 0))
    for i, x in enumerate(xs):
        d.edge("f1", f"p{i}", "flow", sa=("b", (x - 50) / 640), ta=("t", 0.5))
        d.edge(f"p{i}", "j1", "flow", sa=("b", 0.5), ta=("t", (x - 50) / 640))
    d.edge("j1", "s2", "flow")
    d.edge("s2", "s3", "flow")
    d.edge("s3", "s4", "flow")
    d.edge("s4", "end", "flow")
    save(d, 740, 750, "activity_assess_incident_priority")


def ad_search_teams():
    d = Diagram("Activity - Search Available Teams")
    d.node("lane0", "lane", 20, 20, 230, 900, "Rescue Coordinator")
    d.node("lane1", "lane", 250, 20, 790, 900, "System")
    start(d, L0, 75)
    act(d, "c1", L0, 140, "Request a team search\nfor one incident or\nfor ALL pending incidents")
    dec(d, "d0", MAIN, 140)
    # single incident (left column of the System lane)
    act(d, "s1", MAIN, 215, "Read animal type, required\nskills and equipment")
    act(d, "s2", MAIN, 290, "Keep teams that can\nhandle the animal type")
    act(d, "s3", MAIN, 365, "Keep teams with the required\nskills and equipment")
    act(d, "s4", MAIN, 440, "Remove unavailable or\nfully loaded teams")
    dec(d, "d1", MAIN, 515)
    act(d, "e1", MAIN + 200, 515, "Display 'No suitable team'\nwith the reason per team")
    end(d, MAIN + 200, 590, "end2")
    act(d, "s5", MAIN, 590, "Rank teams by match score,\nthen lowest workload")
    act(d, "s6", MAIN, 665, "Display ranked list")
    end(d, MAIN, 735)
    # all pending incidents (right column, searched in parallel on worker threads)
    bx = 840
    act(d, "b1", bx, 215, "Get pending incidents\nin priority order")
    bar(d, "f1", bx, 280, 330)
    for i, (x, lbl) in enumerate([(730, "Search teams for\nincident 1\n(worker thread)"),
                                  (840, "Search teams for\nincident 2\n(worker thread)"),
                                  (950, "Search teams for\nincident n\n(worker thread)")]):
        d.c(f"w{i}", "action", x, 350, 104, 58, lbl)
    bar(d, "j1", bx, 420, 330)
    act(d, "b2", bx, 490, "Display suitable teams for\neach incident; incidents\nwith none stay pending")
    end(d, bx, 570, "end3")

    d.edge("start", "c1", "flow")
    d.edge("c1", "d0", "flow")
    d.edge("d0", "s1", "flow", "[one incident]", lpos=0.45, loff=(40, 0))
    d.edge("d0", "b1", "flow", "[ALL]", pts=[(bx, 140)], lpos=0.35)
    d.edge("s1", "s2", "flow")
    d.edge("s2", "s3", "flow")
    d.edge("s3", "s4", "flow")
    d.edge("s4", "d1", "flow")
    d.edge("d1", "e1", "flow", "[no team left]", loff=(0, -10))
    d.edge("e1", "end2", "flow")
    d.edge("d1", "s5", "flow", "[teams found]", lpos=0.45)
    d.edge("s5", "s6", "flow")
    d.edge("s6", "end", "flow")
    d.edge("b1", "f1", "flow")
    for i, x in enumerate([730, 840, 950]):
        d.edge("f1", f"w{i}", "flow", sa=("b", (x - 675) / 330), ta=("t", 0.5))
        d.edge(f"w{i}", "j1", "flow", sa=("b", 0.5), ta=("t", (x - 675) / 330))
    d.edge("j1", "b2", "flow")
    d.edge("b2", "end3", "flow")
    save(d, 1060, 940, "activity_search_available_teams")


def ad_keep_pending():
    d = Diagram("Activity - Keep Incident Pending")
    d.node("lane0", "lane", 20, 20, 230, 720, "Rescue Coordinator")
    d.node("lane1", "lane", 250, 20, 440, 720, "System")
    start(d, MAIN, 75)
    act(d, "s1", MAIN, 135, "No suitable team found\n(extends Assign Rescue Team)")
    act(d, "s2", MAIN, 205, "Keep status as\nPending Assignment")
    act(d, "s3", MAIN, 275, "Keep incident in the pending\nlist in priority order")
    act(d, "s4", MAIN, 345, "Record 'kept pending'\nin the activity log")
    dec(d, "d1", MAIN, 415)
    act(d, "e1", SIDE, 415, "Display file warning;\nkeep status in memory")
    dec(d, "m1", MAIN, 485)
    act(d, "s5", MAIN, 555, "Show 'no suitable team'\nand the reasons")
    act(d, "c1", L0, 625, "Acknowledge\nthe message")
    act(d, "s6", MAIN, 625, "Return to the list of\npending incidents")
    end(d, MAIN, 710)

    d.edge("start", "s1", "flow")
    d.edge("s1", "s2", "flow")
    d.edge("s2", "s3", "flow")
    d.edge("s3", "s4", "flow")
    d.edge("s4", "d1", "flow")
    d.edge("d1", "e1", "flow", "[write failed]", loff=(0, -10))
    d.edge("e1", "m1", "flow", pts=[(SIDE, 485)])
    d.edge("d1", "m1", "flow", "[saved]", lpos=0.45)
    d.edge("m1", "s5", "flow")
    d.edge("s5", "c1", "flow", pts=[(L0, 555)])
    d.edge("c1", "s6", "flow")
    d.edge("s6", "end", "flow")
    save(d, 710, 760, "activity_keep_incident_pending")


def ad_generate_report():
    d = Diagram("Activity - Generate Rescue Report")
    d.node("lane0", "lane", 20, 20, 230, 1000, "Rescue Coordinator")
    d.node("lane1", "lane", 250, 20, 440, 1000, "System")
    start(d, L0, 75)
    act(d, "c1", L0, 135, "Select Generate\nRescue Report")
    act(d, "s1", MAIN, 135, "Collect all incidents")
    dec(d, "d1", MAIN, 205)
    act(d, "e1", SIDE, 205, "Report states that\nno incidents were found")
    act(d, "s2", MAIN, 275, "Separate incidents into pending,\nactive and completed")
    act(d, "s3", MAIN, 345, "Sort pending incidents\nby priority")
    act(d, "s4", MAIN, 415, "Total incidents by\nstatus and priority")
    dec(d, "m1", MAIN, 485)
    act(d, "s5", MAIN, 555, "Save report to a text file")
    dec(d, "d2", MAIN, 625)
    act(d, "e2", SIDE, 625, "Display file error and\nshow the report on screen")
    end(d, SIDE, 700, "end2")
    act(d, "s6", MAIN, 700, "Display the file name")
    act(d, "c2", L0, 770, "Choose whether to view\nthe report on screen")
    dec(d, "d3", MAIN, 770)
    act(d, "s7", SIDE, 840, "Display the report")
    dec(d, "m2", MAIN, 910)
    end(d, MAIN, 970)

    d.edge("start", "c1", "flow")
    d.edge("c1", "s1", "flow")
    d.edge("s1", "d1", "flow")
    d.edge("d1", "e1", "flow", "[no incidents]", loff=(0, -10))
    d.edge("e1", "m1", "flow", pts=[(SIDE, 485)])
    d.edge("d1", "s2", "flow", "[incidents exist]", lpos=0.45)
    d.edge("s2", "s3", "flow")
    d.edge("s3", "s4", "flow")
    d.edge("s4", "m1", "flow")
    d.edge("m1", "s5", "flow")
    d.edge("s5", "d2", "flow")
    d.edge("d2", "e2", "flow", "[write failed]", loff=(0, -10))
    d.edge("e2", "end2", "flow")
    d.edge("d2", "s6", "flow", "[saved]", lpos=0.45)
    d.edge("s6", "c2", "flow", pts=[(L0, 700)])
    d.edge("c2", "d3", "flow")
    d.edge("d3", "s7", "flow", "[yes]", pts=[(SIDE, 770)], lpos=0.3)
    d.edge("s7", "m2", "flow", pts=[(SIDE, 910)])
    d.edge("d3", "m2", "flow", "[no]", lpos=0.45)
    d.edge("m2", "end", "flow")
    save(d, 710, 1040, "activity_generate_rescue_report")


def build():
    ad_view_incident()
    ad_assess_priority()
    ad_search_teams()
    ad_keep_pending()
    ad_generate_report()


if __name__ == "__main__":
    build()
