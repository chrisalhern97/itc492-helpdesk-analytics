# ITC 492 Senior Design — Detecting Recurring IT Problems Through Help Desk Ticket Analytics

**Author:** Christopher Hernandez
**Advisor:** Professor Hollister
**Term:** Fall 2026

---

## Problem

IT help desks handle hundreds of support requests, and many of them are really the
same underlying issue showing up again and again, like a bad software update that
causes dozens of separate login complaints. Staff usually handle each request one at
a time, so these repeating causes are easy to miss. The organization keeps fixing
symptoms instead of the real problem, and it has little visibility into whether
requests are being handled on time.

## Proposed Solution

A lightweight help desk ticketing system paired with an analytics layer. The ticketing
side records support requests and their history. The analytics side measures how well
requests are being handled (for example, how many meet their time targets) and
automatically groups similar tickets by their descriptions to flag likely recurring
problems. The system is tested on realistic synthetic data with a deliberately planted
recurring problem, to check whether the analysis can find it on its own.

## Scope

**In scope** (checked items are built; unchecked items are planned but not yet built):
- [x] Basic ticket handling: create, categorize, prioritize, and change status
      (OPEN, IN_PROGRESS, RESOLVED, CLOSED). Assigning tickets is planned, not yet built.
- [x] Simple change history recording every ticket status change and when it happened
- [x] SLA compliance calculated from fixed resolution targets per priority.
      Response targets are planned, not yet built.
- [x] Service metrics dashboard: SLA compliance, mean time to resolve (MTTR) overall
      and per priority, unresolved tickets past their target, and ticket counts by
      status, priority and category. Ticket aging and volume trends are planned, not
      yet built.
- [x] Recurring-issue detection by clustering similar ticket descriptions
- [ ] Problem records that link multiple related tickets to one underlying cause
      (planned, not yet built)
- [x] Synthetic data generator with documented methodology and a planted root cause
- [x] Evaluation: does the analysis surface the planted cause without being told?
      (see the evaluation chapter of the paper)
- [ ] Public deployment to an Oracle Cloud free-tier VPS, reachable at a public URL
      (course requirement: the app must be publicly hosted before term end; planned,
      not yet implemented, see Deployment)

**Out of scope:**
- User accounts, logins, and role-based access (requester / technician / manager).
  The system runs as a single view.
- Business-hours SLA clocks and pausing the clock while waiting on a customer
- Reopening closed tickets as a workflow feature
- Asset / configuration item (CI) records
- First-contact resolution metric
- Email intake, notifications, file attachments, and a customer-facing portal
- Use with real users or real ticket data. The planned deployed instance would run
  on synthetic data only.

*These are candidates for future work, not part of this semester's deliverable.*

## Tech Stack

| Layer | Choice                                                                                                                     | Why |
|---|----------------------------------------------------------------------------------------------------------------------------|---|
| Frontend | Thymeleaf templates (current); Bootstrap (planned, not yet used; the pages are currently unstyled)                         | Integrates directly with Spring Boot; Bootstrap gives a clean look without hand-written CSS |
| Backend | Java 21 + Spring Boot 4                                                                                                    | Primary language; Spring Boot's built-in CRUD scaffolding keeps the ticketing half deliberately small |
| Database | H2, in memory (current); PostgreSQL for the deployed app (planned, not yet implemented)                                    | H2 needs no setup locally; PostgreSQL is the durable choice on the server. The code uses only Spring Data JPA, so the switch should need the PostgreSQL driver dependency and connection settings rather than code changes |
| Hosting / Deploy | Oracle Cloud Free Tier VPS (Ubuntu), app run as a systemd service (planned, not yet implemented; the app currently runs locally only) | Course requires public hosting before term end; Oracle's always-free tier covers it at no cost |
| Analytics / Reporting | Plain Java over all tickets loaded with `findAll()` (service metrics, computed in `TicketMetrics`), TF-IDF word weights + cosine similarity in plain Java (recurring-issue grouping), Chart.js for dashboard charts (planned, not yet used; the dashboard currently shows tables) | Counts, average resolve times and SLA figures are computed in Java from the loaded tickets, with no custom SQL queries, which is enough for the few hundred demo tickets and is covered by a unit test; TF-IDF and cosine similarity are standard, citable text-mining techniques that need no extra library and can group by wording, category and time together without choosing a number of clusters in advance |

## Repository Layout

```
/src           Spring Boot application (src/main) and its tests (src/test)
/paper         LaTeX source of the final paper, plus the compiled main.pdf
/presentations Slides for the first and final presentations (.pptx)
/notes         Design notes (currently the database design)
/sandbox       Scratch space for trying pieces in isolation; not part of the app
AGENT-LOG.md   Record of AI assistance used on this project
AGENTS.md      Instructions for AI coding agents working in this repository
CLAUDE.md      Points Claude Code at AGENTS.md
Makefile       "make paper" builds paper/main.pdf with latexmk
```

## Running It Locally

**Requirements:** JDK 21 or newer, with `JAVA_HOME` pointing at it. Maven does not
need to be installed; the Maven wrapper (`mvnw.cmd`, or `./mvnw` on macOS/Linux)
downloads it. If `JAVA_HOME` is not set, the wrapper uses the first `java` on the
`PATH`, and if that is a Java 17 JRE the build fails with an error such as
"has been compiled by a more recent version of the Java Runtime".

```powershell
# Windows PowerShell, from the repository folder.
# Point JAVA_HOME at your JDK 21+ for this session (adjust the path):
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.x-hotspot"
& "$env:JAVA_HOME\bin\java" -version   # should report 21 or newer

# Run the tests
.\mvnw.cmd test

# Start the app with an empty database
.\mvnw.cmd spring-boot:run

# ...or start it with the synthetic demo data (see Demo Data below)
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--helpdesk.demo-data=true"
```

Once it has started, open:

- <http://localhost:8080/tickets>: the ticket list, where you can create tickets
  and open a ticket to change its status and see its history
- <http://localhost:8080/dashboard>: the service metrics dashboard
- <http://localhost:8080/recurring>: the recurring-issue groups

Stop the app with Ctrl+C. Locally it uses an in-memory H2 database, so all tickets
are lost when it stops.

**Building the paper:** install TeX Live (it provides `pdflatex`, `latexmk` and
`biber`), then run the command from the Makefile, or `make paper` if `make` is
installed:

```powershell
latexmk -cd -pdf -interaction=nonstopmode -halt-on-error paper/main.tex
```

The result is `paper/main.pdf`. The LaTeX build files it leaves in `paper/` are
ignored by git.

## Demo Data

The database starts empty. To fill it with repeatable synthetic tickets, start the app
with the `helpdesk.demo-data` setting turned on. It is off by default.

```powershell
# Windows PowerShell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--helpdesk.demo-data=true"
```

You can also add `helpdesk.demo-data=true` to `src/main/resources/application.properties`
(do not commit that change).

**What gets generated** (`DemoDataGenerator` in the `ticket` package):

- 300 tickets created between 08:00 and 18:00 UTC (weekends included) over the 90
  days before the app started, with a mix of priorities, categories and statuses.
- Tickets move through OPEN → IN_PROGRESS → RESOLVED → CLOSED at realistic times,
  with a status history row for every change. About 5% are never picked up and stay
  OPEN, and about 20% of resolved tickets are never closed. Higher priorities are
  resolved faster. Recent tickets are often still OPEN or IN_PROGRESS.
- The generator uses a fixed random seed (492), so the tickets, their wording and
  their timing are the same every run. Creation times are relative to the start of
  the current day (UTC), so the calendar dates move with the day you run it. Which
  status each ticket has reached depends on the exact time the app starts, so the
  status counts and dashboard figures can differ slightly from run to run.

**Planted recurring problem:** 25 of the tickets report VPN / remote-access
disconnects after a software update. They are all in category NETWORK, worded in
several different ways (not all of them use the word "VPN"), and all created within
the same two weeks, 32 to 45 days before startup. Ten ordinary VPN tickets (installs,
password resets, access requests, certificate and travel questions) are spread across
the full 90 days, so the planted problem cannot be found just by searching for "VPN".
Nothing in the database marks which tickets were planted.

The demo data is loaded on every start. That is fine with H2, which starts empty;
against a persistent database such as PostgreSQL it would add another 300 tickets
each time.

## Deployment

The course requires this application to be publicly hosted before the end of term,
not only runnable locally. Target: an Oracle Cloud Free Tier VPS.

**Status: planned, not yet implemented.** The app currently runs locally only, with
an in-memory H2 database. It has not been deployed, and PostgreSQL has not been set
up.

*Fill in the public URL and deployment steps once it is live.*

- [ ] Oracle Cloud free-tier account created
- [ ] VPS instance provisioned, SSH access working
- [ ] Java and PostgreSQL installed on the server
- [ ] Firewall / security list opened for the app port
- [ ] App running as a service that survives disconnect and reboot
- [ ] Public URL recorded here

## Status

Current: The ticketing core (creating tickets, changing their status, status
history), the service metrics dashboard, recurring-issue detection and the
synthetic data generator are built, with 12 automated tests. The final paper is
written (LaTeX source and compiled PDF in `paper/`), and the first and final
presentation slides are in `presentations/`. Planned but not yet built: ticket
assignment, problem records, response-time targets, ticket aging and volume
trends, Bootstrap styling, Chart.js charts, PostgreSQL, and the public deployment.

## A Note on Data

This project uses synthetic/sample data only. No real user data, no real ticket
contents, no credentials are committed to this repository.


