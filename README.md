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

##  Project structure

```
UrbanWildlifeRescueSystem/
├── README.md             Project description
└── OOD DIAGARAMS.pdf     Design document: use case diagram, use case
                          descriptions and activity diagrams
```
