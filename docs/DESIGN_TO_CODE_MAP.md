# Design to code map

This file shows where every part of the design (use cases, activity diagrams,
class diagram) lives in the Java code. Use it to map the sequence diagrams to
the code: the class names, method names and threads below are exactly the ones
in the source files.

## 1. Use cases

| Use case | Menu method (`ConsoleUI`) | Main method (`IncidentManager`) | Other classes used |
|---|---|---|---|
| 1. Report incident | `reportIncident()` | `reportIncident(RescueIncident)` | `RescueIncident` constructor (validation), `PriorityCalculator`, `FileManager` |
| 2. Assess incident priority | `assessIncidentPriority()` | `assessPriority(RescueIncident)` | `PriorityCalculator.calculatePriority()` (3 threads), `getCategory()` |
| 3. Search available teams | `searchAvailableTeams()` | `searchAvailableTeams(RescueIncident)` | `TeamMatcher.findSuitableTeams()`, `scoreTeam()`, `RescueTeam` |
| 4. Assign rescue team | `assignRescueTeam()` | `assignTeam(String, String)` (via `RescueCoordinator.assignTeam`) | `findIncident`, `findTeam`, `RescueTeam`, `FileManager` |
| 5. Register rescue team | `registerRescueTeam()` | `registerTeam(RescueTeam)` (via `RescueCoordinator.registerTeam`) | `RescueTeam` constructor (validation), `Equipment`, `FileManager` |
| 6. View incident | `viewIncident()` | `findIncident(String)` | `RescueIncident.describe()` |
| 7. Update incident status | `updateIncidentStatus()` | `updateStatus(String, String)` | `RescueTeam.removeIncident()`, `setStatus()`, `FileManager` |
| 8. Generate rescue report | `generateRescueReport()` | `generateReport()` (via `RescueCoordinator.generateReport`) | `FileManager.saveReport()` |

Includes in the use case diagram:
* Report incident includes Assess incident priority: `IncidentManager.reportIncident()` calls `assessPriority()`.
* Assign rescue team includes Search available teams: `ConsoleUI.assignRescueTeam()` calls `IncidentManager.searchAvailableTeams()` first.

## 2. Activity diagram steps to code

### Report incident
| Activity step | Code |
|---|---|
| Select "Report Incident" | `ConsoleUI.reporterMenu()` option 1 |
| Enter / Submit incident details | the prompts in `ConsoleUI.reportIncident()` |
| Check details, "Is data valid?" | constructor `RescueIncident(...)` throws `InvalidAnimalTypeException`, `MissingLocationException` or `InvalidPriorityException` |
| Inform Reporter (loop back) | `catch (RescueException e)` prints the problem and the `while (true)` loop asks again |
| Assign unique incident ID | `IncidentManager.generateUniqueId()` + `RescueIncident.setIncidentId()` |
| Assess incident priority | `IncidentManager.assessPriority()` |
| Record incident as pending | `incident.setStatus(PENDING_ASSIGNMENT)`, `incidents.add(...)`, `saveData()` |
| Give ID to Reporter / Receive incident ID | `reportIncident()` returns the ID, printed by `ConsoleUI` |

### Assess incident priority
| Activity step | Code |
|---|---|
| Check priority information, "Valid information?" | `PriorityCalculator.checkIncident()` throws `InvalidPriorityException` |
| Fork: Score animal condition / immediate danger / count and location risk | three `ScoreTask` threads started in `calculatePriority()` |
| Join | `join()` on the three threads |
| Calculate total score | sum of the three results |
| Set priority category | `PriorityCalculator.getCategory(score)` then `RescueIncident.setPriority()` |
| "Is it Critical?" Put at front / Rank by score | `IncidentManager.PriorityOrder` sorts Critical first, then by score |
| Present / Receive priority category | printed by `ConsoleUI.assessIncidentPriority()` |

### Search available teams
| Activity step | Code (all in `TeamMatcher.findSuitableTeams()`) |
|---|---|
| Identify incident needs | `incident.getAnimal()` and `incident.getRequiredEquipment()` |
| Select available teams | `team.isAvailable()` |
| Match skills and equipment | `team.canHandle(animal)` and `hasAllEquipment()` |
| Remove full-workload teams | `team.getWorkload() < team.getMaxIncidents()` |
| "Team found?" / Inform Coordinator | empty list returned, message printed by `ConsoleUI` |
| Rank teams by suitability | `Collections.sort(...)` using `scoreTeam()` |

### Assign rescue team
| Activity step | Code |
|---|---|
| Search available teams | `IncidentManager.searchAvailableTeams()` |
| Choose a team / Confirm chosen team | `ConsoleUI.assignRescueTeam()` asks for a team number |
| Check team availability, "Is the team available?" | `IncidentManager.assignTeam()` throws `TeamUnavailableException` |
| Check team equipment, "Equipment OK?" | `assignTeam()` throws `MissingEquipmentException` |
| Inform Coordinator (loop back to Choose a team) | `catch (TeamUnavailableException | MissingEquipmentException e)` in `ConsoleUI` |
| Assign team to incident | `incident.setAssignedTeam(team)` and `team.addIncident(incident)` |
| Set statuses to Assigned | `incident.setStatus(ASSIGNED)` and `team.setStatus(ASSIGNED)` |
| Confirm assignment | `saveData()` then message printed |

### Register rescue team
| Activity step | Code |
|---|---|
| Check team details | constructor `RescueTeam(...)` throws `InvalidTeamException` |
| Check team ID is unused | `IncidentManager.registerTeam()` throws `DuplicateIdException` |
| Add team to rescue teams | `teams.add(team)` then `saveData()` |

### View incident
| Activity step | Code |
|---|---|
| Find the incident, "Incident found?" | `IncidentManager.findIncident()` throws `RecordNotFoundException` |
| Present / View incident details | `RescueIncident.describe()` |

### Update incident status
| Activity step | Code |
|---|---|
| Find the incident | `IncidentManager.findIncident()` |
| Check status change, "Change allowed?" | `updateStatus()` throws `InvalidStatusException` (only Assigned to In Progress to Completed) |
| Update incident status | `incident.setStatus(newStatus)` |
| "Is the incident Completed?" Make team Available | `team.removeIncident()` then `team.setStatus(AVAILABLE)` |

### Generate rescue report
| Activity step | Code |
|---|---|
| Gather reported incidents, "Found incidents?" | `IncidentManager.generateReport()` returns "No incidents have been reported." |
| Group completed and pending | `incident.isPending()` |
| Total each group / Present report | `appendSection()` builds the text |
| Save report | `FileManager.saveReport()` writes `data/rescue_report.txt` |

## 3. Class diagram to code

| Class diagram | Java file |
|---|---|
| RescueCoordinator, RescueIncident, RescueTeam, Equipment | `src/rescue/model/` |
| Animal (abstract), Bird, Mammal, Reptile | `src/rescue/model/` (inheritance, abstraction, polymorphism: `getUrgencyWeight()`, `getRequiredSkill()`) |
| IncidentManager, PriorityCalculator, TeamMatcher, FileManager | `src/rescue/service/` |
| RescueIncident ◆ Animal (composition) | `RescueIncident.createAnimal()` creates the animal inside the constructor |
| RescueTeam ◇ Equipment (aggregation) | `RescueTeam` receives a `List<Equipment>` in its constructor |
| RescueIncident 0..* — 0..1 RescueTeam (two-way) | `assignedTeam` in the incident, `assignedIncidents` in the team, both set in `IncidentManager.assignTeam()` |
| IncidentManager 1 — 0..* RescueIncident / RescueTeam | the lists `incidents` and `teams` (`CopyOnWriteArrayList`) |

Classes in the code that are not entity classes: `ConsoleUI`, `Main`, `ConcurrencyDemo`, `ScoreTask`
(inside `PriorityCalculator`), and the exception classes in `src/rescue/exceptions/`.

## 4. Threads (for the sequence diagrams)

| Where | Thread class | What it does |
|---|---|---|
| `PriorityCalculator.calculatePriority()` | three `ScoreTask extends Thread` objects | each runs `scoreCondition`, `scoreDanger` or `scoreCountAndLocation`; the method calls `start()` on all three, then `join()` on all three |
| `ConcurrencyDemo.processMultipleReports()` | `ReportTask` (one per sample report) | calls `IncidentManager.reportIncident()` at the same time |
| `ConcurrencyDemo.assessPrioritiesConcurrently()` | `PriorityTask` (one per incident) | calls `IncidentManager.assessPriority()` |
| `ConcurrencyDemo.searchTeamsForPendingIncidents()` | `SearchTask` (one per pending incident) | calls `IncidentManager.searchAvailableTeams()` |

Thread safety: `IncidentManager.reportIncident`, `registerTeam`, `assignTeam`, `updateStatus`,
`generateReport`, `loadData` and `saveData` are `synchronized`; the two lists are `CopyOnWriteArrayList`.

## 5. Exceptions required by the brief

| Brief | Exception class | Thrown by |
|---|---|---|
| Invalid animal types | `InvalidAnimalTypeException` | `RescueIncident` constructor |
| Invalid priority information | `InvalidPriorityException` | `RescueIncident` constructor, `PriorityCalculator.checkIncident()` |
| Missing location | `MissingLocationException` | `RescueIncident` constructor |
| Invalid team information | `InvalidTeamException` | `RescueTeam` constructor |
| Duplicate incident IDs | `DuplicateIdException` | `FileManager.loadIncidents()`, `IncidentManager.reportIncident()` |
| Invalid CSV data | `InvalidDataException` | `FileManager` loaders |
| File read/write failures | `FileOperationException` | `FileManager` |
| Assigning an unavailable team | `TeamUnavailableException` | `IncidentManager.assignTeam()` |
| Assigning a team without the required equipment | `MissingEquipmentException` | `IncidentManager.assignTeam()` |