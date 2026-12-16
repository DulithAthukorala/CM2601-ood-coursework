"""\nCM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)\nThe single class diagram. Every class, attribute and operation shown here exists in app/src\n(checked by trace_check.py). Notation follows the Week 7/8 lecture:\n  - visibility: + public, - private, # protected; static members underlined; abstract in italics\n  - generalisation (hollow triangle), realisation (dashed, hollow triangle)\n  - composition (filled diamond: part created and destroyed with the whole)\n  - aggregation (hollow diamond: part can exist on its own)\n  - association arrows show navigability; multiplicities on association ends\nUtility classes without domain meaning (CsvUtil, EnumText, AppLogger, InputClosedException) are left\nout to keep the diagram readable; they are listed in a note.\n"""
from uml import Diagram, save

# name -> dict(attrs, ops, stereo, abstract)
CLASSES = {
    # ------------------------------------------------------------------ UI
    "Main": dict(attrs=["_+WORKER_THREADS: int = 4 {readOnly}"], ops=["_+main(args: String[]): void"]),
    "ConsoleUI": dict(
        attrs=["-manager: IncidentManager", "-registry: TeamRegistry", "-fileManager: FileManager",
               "-processor: ConcurrentProcessor", "-input: InputHelper", "-printer: TablePrinter",
               "-reporterMenu: ReporterMenu", "-coordinatorMenu: CoordinatorMenu", "-teamMenu: TeamMenu"],
        ops=["+start(): void", "+loadData(): void", "+saveIncidents(): void", "+saveTeams(): void",
             "+saveAll(): void", "+logActivity(incident, action, performedBy): void"]),
    "Menu": dict(abstract=True,
                 attrs=["#ui: ConsoleUI", "#input: InputHelper", "#printer: TablePrinter"],
                 ops=["*#getTitle(): String", "*#getOptions(): String[]", "*#handleChoice(choice: int): void",
                      "#onEnter(): boolean", "+run(): void {final}"]),
    "ReporterMenu": dict(ops=["#handleChoice(choice: int): void", "-reportIncident(): void",
                              "-readReporter(staff: boolean): Reporter"]),
    "CoordinatorMenu": dict(attrs=["-coordinator: RescueCoordinator"],
                            ops=["#onEnter(): boolean", "#handleChoice(choice: int): void", "-viewIncidents(): void",
                                 "-viewIncidentDetails(): void", "-reassessPriorities(): void", "-registerTeam(): void",
                                 "-searchTeams(): void", "-assignTeam(): void", "-autoAssign(): void",
                                 "-processIncomingReports(): void", "-updateStatus(): void",
                                 "-generateReport(): void", "-showMatches(incident, matches): void"]),
    "TeamMenu": dict(attrs=["-team: RescueTeam"],
                     ops=["#onEnter(): boolean", "#handleChoice(choice: int): void",
                          "-readOwnIncident(): RescueIncident", "-updateStatus(): void"]),
    "InputHelper": dict(attrs=["-scanner: Scanner"],
                        ops=["+readLine(prompt): String", "+readNonBlank(prompt): String",
                             "+readInt(prompt, min: int, max: int): int", "+readYesNo(prompt): boolean",
                             "+readPhone(prompt, required: boolean): String",
                             "+readEnum(prompt, options: E[]): E", "+readEnumSet(prompt, options, required): Set<E>"]),
    "TablePrinter": dict(attrs=["-out: PrintStream"],
                         ops=["+printIncidents(incidents: List): void", "+printIncidentDetails(i): void",
                              "+printTeams(teams: List): void", "+printMatches(matches: List): void",
                              "+printBatchResult(result: BatchResult): void"]),
    # ------------------------------------------------------------------ concurrency
    "ConcurrentProcessor": dict(
        attrs=["-manager: IncidentManager", "-threadCount: int"],
        ops=["+processIncomingReports(rows: List<CsvRow>)\n: BatchResult", "+processReport(row: CsvRow): RescueIncident",
             "+recalculatePriorities(incidents: List): BatchResult", "+searchTeamsForPending(): BatchResult",
             "+findMatchesInParallel(incidents, result): Map", "+autoAssignPending(by: RescueCoordinator)\n: BatchResult"]),
    "BatchResult": dict(attrs=["-title: String", "-succeeded: List<String>", "-failed: List<String>",
                               "-threadNames: Set<String>", "-elapsedMillis: long"],
                        ops=["+addSuccess(message): void", "+addFailure(message): void",
                             "+recordCurrentThread(): void"]),
    # ------------------------------------------------------------------ IO
    "FileManager": dict(
        attrs=["-dataDir: Path"],
        ops=["+loadTeams(registry: TeamRegistry): LoadResult<RescueTeam>",
             "+loadIncidents(manager: IncidentManager)\n: LoadResult<RescueIncident>",
             "+saveTeams(teams: Collection): void", "+saveIncidents(incidents: Collection): void",
             "+appendActivityLog(incident, action, performedBy): void",
             "+readIncomingReports(file: Path): List<CsvRow>", "+buildReportText(incidents: List): String",
             "+writeRescueReport(incidents: List): Path", "-writeAtomically(target, header, lines): void"]),
    "LoadResult<T>": dict(attrs=["-items: List<T>", "-errors: List<String>"],
                          ops=["+addItem(item: T): void", "+addError(message): void",
                               "+getLoadedCount(): int", "+getRejectedCount(): int"]),
    "CsvRow": dict(attrs=["-fileName: String", "-lineNumber: int", "-line: String"],
                   ops=["+getFields(expectedColumns: int): String[]", "+error(detail): InvalidCsvDataException"]),
    # ------------------------------------------------------------------ services
    "IncidentManager": dict(
        attrs=["-incidents: Map<String, RescueIncident>", "-idCounter: AtomicInteger",
               "-priorityCalculator: PriorityCalculator", "-teamMatcher: TeamMatcher",
               "-teamRegistry: TeamRegistry"],
        ops=["+IncidentManager(registry: TeamRegistry)", "+IncidentManager(registry, calculator, matcher)",
             "+generateIncidentId(): String",
             "+reportIncident(category, species, condition, location,\ncount, danger, needs, reporter): RescueIncident",
             "+reportIncident(category, species, condition, location,\nreporter): RescueIncident",
             "+addIncident(incident: RescueIncident): void", "+getIncident(id: String): RescueIncident",
             "+getAllIncidents(): List<RescueIncident>",
             "+getAllByPriority(): List<RescueIncident>", "+getPendingByPriority(): List<RescueIncident>",
             "+getIncidentsForTeam(teamId: String): List<RescueIncident>",
             "+assessPriority(incidentId: String): PriorityLevel",
             "+findSuitableTeams(incidentId: String): List<TeamMatch>",
             "+assignTeam(incidentId, teamId, by: RescueCoordinator)\n: void {synchronized}",
             "+updateStatus(incidentId, next: IncidentStatus, teamId)\n: void {synchronized}",
             "+restoreAssignment(incident, teamId): void", "+countByStatus(): Map<IncidentStatus, Integer>"]),
    "TeamRegistry": dict(attrs=["-teams: Map<String, RescueTeam>"],
                         ops=["+registerTeam(team: RescueTeam): void", "+getTeam(teamId: String): RescueTeam",
                              "+contains(teamId: String): boolean", "+getAllTeams(): List<RescueTeam>",
                              "+suggestNextId(): String"]),
    "TeamMatcher": dict(ops=["+findSuitableTeams(incident, teams: Collection)\n: List<TeamMatch>",
                             "+getUnsuitableReason(incident, team): String",
                             "+checkAssignable(incident, team): void"]),
    "TeamMatch": dict(attrs=["-team: RescueTeam", "-matchScore: int"], ops=["+getTeam(): RescueTeam", "+getMatchScore(): int"]),
    "PriorityCalculator": dict(attrs=["_+MAX_SCORE: int = 100 {readOnly}", "-strategy: PriorityStrategy"],
                               ops=["+PriorityCalculator()", "+PriorityCalculator(strategy: PriorityStrategy)",
                                    "+assess(incident: RescueIncident): PriorityLevel",
                                    "+setStrategy(strategy: PriorityStrategy): void"]),
    "PriorityStrategy": dict(stereo="interface",
                             ops=["+calculateScore(incident: RescueIncident): int", "+getName(): String"]),
    "WeightedPriorityStrategy": dict(attrs=["_+DANGER_POINTS: int = 30 {readOnly}"],
                                     ops=["+calculateScore(incident: RescueIncident): int", "+getName(): String",
                                          "-countPoints(numberOfAnimals: int): int"]),
    # ------------------------------------------------------------------ model
    "Identifiable": dict(stereo="interface", ops=["+getId(): String"]),
    "CsvSerializable": dict(stereo="interface", ops=["+toCsvRow(): String"]),
    "RescueIncident": dict(
        attrs=["-incidentId: String", "-animal: Animal", "-condition: AnimalCondition", "-location: Location",
               "-numberOfAnimals: int", "-immediateDanger: boolean", "-specialRequirements: Set<EquipmentType>",
               "-reporter: Reporter", "-reportedAt: LocalDateTime", "-status: IncidentStatus",
               "-priorityScore: int", "-priorityLevel: PriorityLevel", "-assignedTeam: RescueTeam"],
        ops=["+RescueIncident(id, category, species, condition, location,\ncount, danger, needs, reporter)",
             "+RescueIncident(..., reportedAt: LocalDateTime, status: IncidentStatus)",
             "+getId(): String", "+getRequiredSkills(): Set<RescueSkill>",
             "+setPriority(score: int, level: PriorityLevel): void", "+assignTeam(team: RescueTeam): void",
             "+restoreTeam(team: RescueTeam): void", "+changeStatus(next: IncidentStatus): void",
             "+toCsvRow(): String", "+compareTo(other: RescueIncident): int"]),
    "Location": dict(attrs=["-description: String", "-environment: EnvironmentType"],
                     ops=["+Location(description: String,\nenvironment: EnvironmentType)"]),
    "Animal": dict(abstract=True, attrs=["-species: String"],
                   ops=["#Animal(species: String)", "_+create(category: AnimalCategory, species: String)\n: Animal",
                        "*+getCategory(): AnimalCategory", "*+getRequiredSkill(): RescueSkill",
                        "*+getVulnerabilityModifier(): int", "*+getHandlingAdvice(): String"]),
    "Bird": dict(ops=["+getRequiredSkill(): RescueSkill", "+getVulnerabilityModifier(): int"]),
    "Reptile": dict(ops=["+getRequiredSkill(): RescueSkill", "+getVulnerabilityModifier(): int"]),
    "Mammal": dict(ops=["+getRequiredSkill(): RescueSkill", "+getVulnerabilityModifier(): int"]),
    "Person": dict(abstract=True, attrs=["-name: String", "-phone: String"],
                   ops=["#Person(name: String, phone: String)", "+setPhone(phone: String): void",
                        "*+getRole(): String"]),
    "Reporter": dict(attrs=["-email: String"],
                     ops=["+Reporter(name, phone, email)", "+Reporter(name, phone)", "+getContactDetails(): String",
                          "+getRole(): String"]),
    "RescueCoordinator": dict(attrs=["-staffId: String"],
                              ops=["+RescueCoordinator(name, phone, staffId)", "+RescueCoordinator(name, staffId)",
                                   "+getRole(): String"]),
    "TeamMember": dict(attrs=["-role: String"], ops=["+getRole(): String", "+toCsv(): String"]),
    "RescueTeam": dict(
        attrs=["-teamId: String {readOnly}", "-name: String", "-maxIncidents: int", "-status: TeamStatus",
               "-members: List<TeamMember>", "-categories: Set<AnimalCategory>", "-skills: Set<RescueSkill>",
               "-equipment: List<Equipment>", "-activeIncidents: List<RescueIncident>"],
        ops=["+RescueTeam(teamId: String, name: String, maxIncidents: int)",
             "+addMember(name, phone, role): TeamMember", "+removeMember(memberName: String): boolean",
             "+addCategory(category: AnimalCategory): void", "+addSkill(skill: RescueSkill): void",
             "+addEquipment(item: Equipment): void", "+removeEquipment(type: EquipmentType): Equipment",
             "+canHandle(category: AnimalCategory): boolean", "+hasAllSkills(required: Set): boolean",
             "+getMissingEquipment(required: Set)\n: Set<EquipmentType>", "+isAvailableForWork(): boolean",
             "+addIncident(incident: RescueIncident)\n: void {synchronized}",
             "+removeIncident(incident: RescueIncident)\n: void {synchronized}",
             "+setStatus(newStatus: TeamStatus): void", "+validate(): void", "+toCsvRow(): String"]),
    "Equipment": dict(attrs=["-type: EquipmentType", "-quantity: int"],
                      ops=["+Equipment(type: EquipmentType, quantity: int)", "+Equipment(type: EquipmentType)",
                           "+toCsv(): String", "_+parse(text: String): Equipment"]),
}

ENUMS = {
    "AnimalCategory": "BIRD, REPTILE, MAMMAL",
    "AnimalCondition": "INJURED(40), TRAPPED(35),\nABANDONED(25), DISPLACED(15)",
    "EnvironmentType": "ROAD, WATER, ROOFTOP,\nTREE, RESIDENTIAL, PARK",
    "IncidentStatus": "PENDING_ASSIGNMENT, ASSIGNED,\nIN_PROGRESS, COMPLETED, CANCELLED",
    "TeamStatus": "AVAILABLE, ASSIGNED, UNAVAILABLE",
    "PriorityLevel": "CRITICAL(75), HIGH(55),\nMEDIUM(35), LOW(0)",
    "RescueSkill": "AVIAN_HANDLING, REPTILE_HANDLING, ...",
    "EquipmentType": "ANIMAL_CARRIER, LADDER, NET, BOAT, ...",
}
ENUM_OPS = {
    "AnimalCondition": ["+getSeverityPoints(): int"],
    "EnvironmentType": ["+getRiskPoints(): int", "+getRequiredSkill(): RescueSkill"],
    "IncidentStatus": ["+canMoveTo(next: IncidentStatus): boolean", "+isActive(): boolean", "+isClosed(): boolean"],
    "PriorityLevel": ["_+fromScore(score: int): PriorityLevel"],
}

EXCEPTIONS = ["InvalidAnimalTypeException", "InvalidPriorityException", "MissingLocationException",
              "InvalidTeamException", "DuplicateIncidentException", "InvalidCsvDataException", "DataFileException",
              "TeamUnavailableException", "MissingEquipmentException", "InvalidStatusTransitionException",
              "IncidentNotFoundException"]


def add_class(d, name, x, y, width=None):
    c = CLASSES[name]
    return d.cls(name, x, y, name, c.get("attrs", ()), c.get("ops", ()), c.get("stereo", ""),
                 c.get("abstract", False), width)


def add_enum(d, name, x, y, width=None):
    literals = ENUMS[name].split("\n")
    return d.cls(name, x, y, name, literals, ENUM_OPS.get(name, ()), "enumeration", False, width)


def at(n, side, coord):
    """Anchor on a box side at an absolute x (top/bottom) or y (left/right) coordinate."""
    if side in "tb":
        return side, (coord - n["x"]) / n["w"]
    return side, (coord - n["y"]) / n["h"]


def link(d, src, tgt, kind, s_side, s_at, t_side, t_at, pts=(), sm="", tm="", label="", lpos=0.5, **kw):
    """Adds a relationship between two boxes with fixed anchor points (orthogonal routing)."""
    d.edge(src, tgt, kind, label, list(pts), lpos, sa=at(d.nodes[src], s_side, s_at),
           ta=at(d.nodes[tgt], t_side, t_at), sm=sm, tm=tm, **kw)


def generalisation_bus(d, parent, children, bus_y, kind="generalization"):
    """Children point to one parent through a shared horizontal bus line."""
    p = d.nodes[parent]
    px = p["x"] + p["w"] / 2
    for c in children:
        n = d.nodes[c]
        cx = n["x"] + n["w"] / 2
        link(d, c, parent, kind, "t", cx, "b", px, pts=[(cx, bus_y), (px, bus_y)])


W, H = 2400, 1960


def build():
    d = Diagram("Class Diagram")
    # ---------------------------------------------------------------- UI layer (top)
    add_class(d, "TablePrinter", 380, 20)
    add_class(d, "InputHelper", 720, 20)
    add_class(d, "Main", 1180, 20)
    add_class(d, "Menu", 380, 190)
    add_class(d, "ConsoleUI", 840, 230)
    add_class(d, "ReporterMenu", 60, 390)
    add_class(d, "CoordinatorMenu", 330, 390)
    add_class(d, "TeamMenu", 590, 390)
    add_class(d, "ConcurrentProcessor", 1230, 250)
    add_class(d, "BatchResult", 1630, 250)
    # ---------------------------------------------------------------- services and file handling
    add_class(d, "FileManager", 20, 680)
    add_class(d, "LoadResult<T>", 20, 940)
    add_class(d, "CsvRow", 215, 940)
    add_class(d, "IncidentManager", 500, 680, width=440)
    add_class(d, "PriorityCalculator", 1010, 690)
    add_class(d, "TeamMatcher", 1010, 830)
    add_class(d, "TeamRegistry", 1010, 960)
    add_class(d, "PriorityStrategy", 1390, 690)
    add_class(d, "WeightedPriorityStrategy", 1750, 690)
    add_class(d, "TeamMatch", 1390, 830)
    # ---------------------------------------------------------------- domain model
    add_class(d, "Location", 20, 1150)
    add_class(d, "Animal", 20, 1330)
    add_class(d, "Bird", 20, 1600)
    add_class(d, "Reptile", 245, 1600)
    add_class(d, "Mammal", 470, 1600)
    add_class(d, "RescueIncident", 460, 1150)
    add_class(d, "Identifiable", 998, 1300)
    add_class(d, "CsvSerializable", 989, 1400)
    add_class(d, "RescueTeam", 1200, 1150)
    add_class(d, "Equipment", 1680, 1150)
    add_class(d, "Person", 1690, 1370)
    add_class(d, "TeamMember", 1610, 1580)
    add_class(d, "Reporter", 1760, 1580)
    add_class(d, "RescueCoordinator", 1980, 1580)

    # ---------------------------------------------------------------- enumerations package
    pkg = d.node("pkg_enums", "package", 2080, 230, 300, 0, "enumerations")
    y = 268
    for name in ENUMS:
        n = add_enum(d, name, 2095, y, width=270)
        y += n["h"] + 16
    pkg["h"] = y - 230

    # ---------------------------------------------------------------- exceptions package
    d.node("pkg_exc", "package", 20, 1735, 2360, 210, "exception")
    base = d.cls("RescueSystemException", 0, 1770, "RescueSystemException", (),
                 ("+RescueSystemException(message: String)",), "", False)
    base["x"] = W / 2 - base["w"] / 2
    widths = [len(e) * 7.0 + 16 for e in EXCEPTIONS]
    gap = (2320 - sum(widths)) / (len(EXCEPTIONS) - 1)
    x = 40
    for e, w in zip(EXCEPTIONS, widths):
        d.cls(e, x, 1895, e, (), (), "", False, w)
        x += w + gap
    generalisation_bus(d, "RescueSystemException", EXCEPTIONS, 1862)

    # ---------------------------------------------------------------- notes
    d.node("note", "note", 1440, 20, 620, 150,
           "Notes"
           "\n- Attributes are listed exactly as declared in the Java code; association lines show"
           "\n  the same references with their multiplicities."
           "\n- ConsoleUI.registry, CoordinatorMenu.coordinator and TeamMenu.team are drawn as"
           "\n  attributes only, to avoid long crossing lines. Enumerations are attribute types."
           "\n- RescueSystemException extends java.lang.Exception (checked)."
           "\n- Left out for readability: CsvUtil, EnumText, AppLogger, InputClosedException."
           "\n- {synchronized} marks operations that are safe to call from worker threads.")

    # ---------------------------------------------------------------- relationships: UI layer
    link(d, "Main", "ConsoleUI", "dep", "l", 47, "t", 1100, pts=[(1100, 47)], label="«create»", lpos=0.25)
    link(d, "ConsoleUI", "Menu", "compose", "l", 300, "r", 300, sm="1", tm="3")
    link(d, "ConsoleUI", "InputHelper", "compose_nav", "t", 960, "b", 960, sm="1", tm="1", sside=-1, tside=-1)
    link(d, "ConsoleUI", "TablePrinter", "compose_nav", "t", 870, "b", 620, pts=[(870, 200), (620, 200)],
         sm="1", tm="1")
    link(d, "Menu", "TablePrinter", "nav", "t", 450, "b", 450, sm="0..*", tm="1", tside=1)
    link(d, "Menu", "InputHelper", "nav", "l", 250, "l", 60, pts=[(355, 250), (355, 8), (692, 8), (692, 60)],
         sm="0..*", tm="1", sside=1, tside=1)
    generalisation_bus(d, "Menu", ["ReporterMenu", "CoordinatorMenu", "TeamMenu"], 366)
    link(d, "ConsoleUI", "ConcurrentProcessor", "nav", "r", 330, "l", 330, sm="1", tm="1")
    link(d, "ConcurrentProcessor", "BatchResult", "dep", "r", 320, "l", 320, label="«create»")
    link(d, "ConsoleUI", "FileManager", "nav", "b", 860, "t", 200, pts=[(860, 660), (200, 660)],
         sm="1", tm="1", sside=1)
    link(d, "ConsoleUI", "IncidentManager", "nav", "b", 885, "t", 885, sm="1", tm="1", sside=-1, tside=-1)
    link(d, "ConcurrentProcessor", "IncidentManager", "nav", "b", 1260, "t", 920,
         pts=[(1260, 650), (920, 650)], sm="0..1", tm="1", tside=1)

    # ---------------------------------------------------------------- relationships: services
    link(d, "FileManager", "LoadResult<T>", "dep", "b", 100, "t", 100, label="«create»")
    link(d, "FileManager", "CsvRow", "dep", "b", 330, "t", 330, label="«create»")
    link(d, "IncidentManager", "PriorityCalculator", "nav", "r", 740, "l", 740, sm="1", tm="1")
    link(d, "IncidentManager", "TeamMatcher", "nav", "r", 870, "l", 870, sm="1", tm="1")
    link(d, "IncidentManager", "TeamRegistry", "nav", "r", 1000, "l", 1000, sm="1", tm="1")
    link(d, "PriorityCalculator", "PriorityStrategy", "nav", "r", 730, "l", 730, sm="0..*", tm="1")
    link(d, "WeightedPriorityStrategy", "PriorityStrategy", "realize", "l", 730, "r", 730)
    link(d, "TeamMatcher", "TeamMatch", "dep", "r", 870, "l", 870, label="«create»")
    link(d, "TeamMatch", "RescueTeam", "nav", "b", 1460, "t", 1460, sm="0..*", tm="1")
    link(d, "IncidentManager", "RescueIncident", "aggregate_nav", "b", 640, "t", 640, sm="1", tm="0..*",
         sside=1, tside=1)
    link(d, "TeamRegistry", "RescueTeam", "aggregate_nav", "b", 1220, "t", 1220, sm="1", tm="0..*",
         sside=1, tside=1)

    # ---------------------------------------------------------------- relationships: domain model
    link(d, "RescueIncident", "RescueTeam", "assoc", "r", 1200, "l", 1200,
         sm="0..*  activeIncidents", tm="assignedTeam  0..1", sside=-1, tside=1)
    link(d, "RescueIncident", "Location", "nav", "l", 1190, "r", 1190, sm="0..*", tm="1")
    link(d, "RescueIncident", "Animal", "compose_nav", "l", 1400, "r", 1400, sm="1", tm="1")
    link(d, "RescueIncident", "Reporter", "nav", "b", 870, "b", 1856, pts=[(870, 1715), (1856, 1715)],
         sm="0..*", tm="1", sside=1, tside=1)
    generalisation_bus(d, "Animal", ["Bird", "Reptile", "Mammal"], 1560)
    for iface, yy in (("Identifiable", 1334), ("CsvSerializable", 1434)):
        link(d, "RescueIncident", iface, "realize", "r", yy, "l", yy)
        link(d, "RescueTeam", iface, "realize", "l", yy, "r", yy)
    link(d, "RescueTeam", "Equipment", "aggregate_nav", "r", 1200, "l", 1200, sm="1", tm="0..*")
    link(d, "RescueTeam", "TeamMember", "compose_nav", "b", 1520, "l", 1625, pts=[(1520, 1625)],
         sm="1", tm="1..*", sside=1, tside=1)
    generalisation_bus(d, "Person", ["TeamMember", "Reporter", "RescueCoordinator"], 1535)
    return d


if __name__ == "__main__":
    import sys
    if "--sizes" in sys.argv:
        d = Diagram("sizes")
        for name in CLASSES:
            n = add_class(d, name, 0, 0)
            print(f"{name:28s} {n['w']:6.0f} x {n['h']:4.0f}")
        for name in ENUMS:
            n = add_enum(d, name, 0, 0)
            print(f"{name:28s} {n['w']:6.0f} x {n['h']:4.0f}")
    else:
        save(build(), W, H, "class_diagram")
        print("saved diagrams/class_diagram.svg and .drawio")
