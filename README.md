#  Urban Wildlife Rescue Coordination System

A Java-based system for a wildlife rescue organisation that receives reports of injured, trapped, displaced or abandoned animals in urban areas. It records each report, ranks incidents by urgency, and helps the rescue coordinator assign the most suitable rescue team.

> **Module:** 2601 Object-Oriented Design and Programming (OOD)

> **Module Leader:** Ms. Malsha

> **Student:** P.V. Thinugi Thinaya Perera

> **RGU Student ID:** 2522854 | **IIT Student ID:** 20250810


---

##  About the project

The organisation currently receives reports through phone calls and messages. This makes it difficult to decide which rescue request should be handled first and which available team is the best fit.

This system solves that by collecting the details of every reported animal, assessing how urgent each incident is, and matching incidents to suitable rescue teams based on animal type, skills, equipment, location and workload.

---

##  Key features

- **Incident reporting:** record the animal type, condition, location, number of animals, immediate danger, special requirements and reporter contact details, with a unique incident ID for each report.
- **Priority classification:** automatically score each incident and classify it as Critical, High, Medium or Low. Critical incidents are handled before lower-priority ones.
- **Rescue team profiles:** store each team's members, animal categories, rescue skills, equipment, status and maximum workload.
- **Team matching:** find and rank the most suitable available teams for an incident. If no team is suitable, the incident stays in a *Pending Assignment* state.
- **Status tracking:** follow each incident through Pending Assignment, Assigned, In Progress and Completed.
- **Reporting:** generate a report of completed and pending rescue incidents.

---

## Actors

| Actor | Role |
|---|---|
| **Reporter** | A member of the public or staff who reports an animal in need of rescue |
| **Rescue coordinator** | Reviews incidents, registers teams, assigns teams and generates reports |
| **Rescue team** | Views assigned incidents and updates their progress |

---

##  Main use cases

|   | Use case | Actor(s) |
|---|---|---|
| 1 | Report incident | Reporter |
| 2 | Assess incident priority | Rescue coordinator |
| 3 | Search available teams | Rescue coordinator |
| 4 | Assign rescue team | Rescue coordinator |
| 5 | Register rescue team | Rescue coordinator |
| 6 | View incident | Reporter, Rescue coordinator, Rescue team |
| 7 | Update incident status | Rescue coordinator, Rescue team |
| 8 | Generate rescue report | Rescue coordinator |

*Report incident includes Assess incident priority, and Assign rescue team includes Search available teams.*

---

##  Design overview

The system is designed using object-oriented principles.

**Relationships used**
- Composition: `RescueIncident` and `Animal`
- Aggregation: `RescueTeam` and `Equipment`
- Association (with multiplicity): `IncidentManager` with incidents and teams, and a two-way association between `RescueIncident` and `RescueTeam`
- Inheritance and polymorphism: the `Animal` subclasses

---

##  Tools and technologies

- Java
- Visual Paradigm (UML diagrams)
- Git and GitHub (version control)

---

## How to run

**In IntelliJ:** open the project, right-click `src/rescue/Main.java` and choose **Run 'Main.main()'**.

**From a terminal** (run these from the project folder, the one that contains `src` and `data`):

| System | Run the program | Run the tests |
|---|---|---|
| Windows | `build-and-run.bat` | `run-tests.bat` |
| Mac / Linux | `./build-and-run.sh` | `./run-tests.sh` |


## Using the system

When it starts, you choose who is using it:

| User | What they can do |
|---|---|
| Reporter | Report incident, View incident |
| Rescue coordinator | View incident, Assess incident priority, Search available teams, Assign rescue team, Register rescue team, Update incident status, Generate rescue report, List all incidents, List all rescue teams, Run the concurrency demo |
| Rescue team | View incident, Update incident status |

Invalid input never crashes the program. A message explains the problem and the user is asked again.

## How the priority is worked out

The score is the total of three parts, which are calculated at the same time in three threads.

| Part | Points |
|---|---|
| Condition | injured 30, trapped 25, displaced 15, abandoned 10, plus the animal's urgency (bird 5, mammal 4, reptile 3) |
| Immediate danger | 40 if yes, otherwise 0 |
| Number of animals and location | 4 per animal (up to 5), plus 10 if the location is risky (road, bridge, rooftop, river and so on) |

| Total score | Category |
|---|---|
| 70 or more | Critical |
| 50 to 69 | High |
| 30 to 49 | Medium |
| below 30 | Low |

## How teams are matched

A team is suitable for an incident only if it is **Available**, can handle the animal (category and skill),
owns **all** the equipment the incident asks for, and is not at its maximum workload.
Suitable teams are ranked by score: 50 points, plus 5 for each free place, plus 20 for a specialist team,
plus 2 for each piece of equipment.

## Incident life cycle

`Pending Assignment` → `Assigned` → `In Progress` → `Completed`

Only these changes are allowed. When an incident is Completed, its team becomes Available again
(if it has no other incidents).

## Project structure

```
UrbanWildlifeRescueSystem
├── src/rescue
│   ├── Main.java                  starts the program
│   ├── model                      Animal (Bird, Mammal, Reptile), Equipment,
│   │                              RescueIncident, RescueTeam, RescueCoordinator
│   ├── service                    IncidentManager, PriorityCalculator, TeamMatcher,
│   │                              FileManager, ConcurrencyDemo
│   ├── exceptions                 custom exceptions (all extend RescueException)
│   └── ui                         ConsoleUI (the menus)
├── test/rescue/SystemTests.java   35 self-checking tests
├── data                           incidents.csv, teams.csv (sample data), rescue_report.txt (created by the report)
├── docs/DESIGN_TO_CODE_MAP.md     where each part of the design is in the code
└── build-and-run / run-tests      scripts for Windows (.bat) and Mac / Linux (.sh)
```

## Data files

Data is saved to CSV files in the `data` folder after every change, and loaded again when the program starts.
Lists inside a column are separated with a semicolon.

* `incidents.csv`: id, animal type, condition, location, number of animals, immediate danger, special requirements, reporter contact, priority score, priority category, status, assigned team
* `teams.csv`: id, team members, animal categories, rescue skills, equipment, status, maximum incidents

If a data file has bad content, the program tells you which line is wrong and stops, so the files are never overwritten by mistake.

## Object-oriented design

| Concept | Where |
|---|---|
| Abstraction | `Animal` is abstract and cannot be created directly |
| Inheritance | `Bird`, `Mammal` and `Reptile` extend `Animal`; every exception extends `RescueException` |
| Polymorphism | `getUrgencyWeight()` and `getRequiredSkill()` give a different result for each animal |
| Encapsulation | all attributes are private, and lists are returned as copies |
| Composition | a `RescueIncident` creates and owns its `Animal` |
| Aggregation | a `RescueTeam` has `Equipment` objects that can exist on their own |
| Association | an incident and its team know each other (both directions) |

## Threads

* `PriorityCalculator` starts three threads (condition, danger, count and location) and waits for all of them.
* `ConcurrencyDemo` handles several reports, priority calculations and team searches at the same time.
* `IncidentManager` methods that change data are `synchronized`, and its lists are `CopyOnWriteArrayList`, so threads do not damage the data.

## Exception handling

Custom exceptions cover: invalid animal type, invalid priority information, missing location, invalid team information,
duplicate IDs, invalid CSV data, file read and write errors, assigning an unavailable team, and assigning a team without the required equipment.

## Tests

`SystemTests` has 35 tests. They check validation, the priority calculation, every use case, file loading and saving,
and the threads. Run `run-tests.bat` or `./run-tests.sh`. The last lines should show `Passed: 35   Failed: 0`.

## Design documents

The use case, activity and class diagrams are in `OOD DIAGARAMS.pdf`.
`docs/DESIGN_TO_CODE_MAP.md` shows where each part of the design lives in the code.
```
