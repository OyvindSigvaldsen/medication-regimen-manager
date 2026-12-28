# Medication, symptom and habit timeline: spec

Status: draft 14. Regimen changes, symptoms, habits and the development graph are built. The export is not. One choice is still open, marked **(O1)** and listed under [Decisions](#decisions).

## Purpose

A git-style history of one person's medication, for any condition, mental or physical. It should answer four questions:

- What changed in my regimen, and when?
- How did my symptoms change afterwards, and where do they stand now?
- Which habits did I keep up along the way?
- Taken together, are things getting better or worse?

"Git-style" describes the model (snapshots, with diffs between them). The app does not use git itself.

## The timeline

One horizontal timeline, as in the sketch, with the newest entry on the right. It scrolls sideways. Every day has the same width, so the [development graph](#development-graph) above it lines up day by day.

| Entry | Marker | Records | How often |
|---|---|---|---|
| Regimen change | Box with a dot, on the line | The full regimen from that moment on | When it changes, with date and time |
| Symptoms | Tick, on the line | How each tracked symptom changed | At most once per date |
| Habits | Square, in its own row below | Which tracked habits were done | At most once per date |

Every entry can be backdated and can have [notes](#notes). The current regimen, and the active symptoms with their current severity, are always visible above the graph.

```
            Meds +1 −0
            Dose +1 −0
 ───────────[•]─┼────────────────┼────────────────┼────────
              02 Mar           03 Mar           04 Mar

            DEP +1 −0        DEP +0 −2        ANX  +2 −0
            ANX +0 −1        ANX +1 −0        SIDE +1 −0

                ■                ■                ■
            HAB 3/5 +1 −0    HAB 4/5 +1 −0    HAB 2/5 +0 −2
```

Regimen labels are above the line, symptom and habit labels below it, so they never overlap. Several regimen changes on one day are placed side by side in time order, with their labels stacked.

### Labels

Every marker has a label that counts what changed:

| Label | + counts | − counts |
|---|---|---|
| Meds | Medications started | Medications stopped |
| Dose | Doses raised | Doses lowered |
| Timing **(O1)** | Clock times added | Clock times removed |
| Symptoms, one line per group | Symptoms that worsened, are new or returned | Symptoms that improved or went into remission |
| Habits | Habits done that were not done in the previous habit entry | Habits not done that were done in the previous one |

- An intake moved from 08:00 to 21:00 counts as Timing +1 −1, like a changed line in git.
- Starting or stopping a medication counts under Meds only, not under Dose or Timing as well.
- Regimen dimensions and symptom groups with no change are left out. If nothing changed at all, the label says "No change".
- The first regimen shows its number of medications.
- Symptom labels count symptoms, not strength: a slight and a severe worsening both count as one +. The strength is shown in the panel.
- Symptoms the user already had when tracking began are not counted as +. If an entry only starts tracking, the label says so, such as `DEP 3 started`. In the same way, a group where symptoms were only stopped says `DEP 1 stopped`.
- The habit label starts with the number done out of the number answered. If nothing changed since the previous entry, it adds "No change".
- For symptoms, + is coloured as worse and − as better. Regimen and habit counts use neutral colours: a higher dose is neither good nor bad, and for habits + means more done, not worse.

### Clicking a marker

Clicking a marker or its label opens a panel below the timeline with the full diff. The timeline stays visible.

```
02 Mar, 09:00   Regimen change                     [Edit] [Delete]
  Med A   dose 50 mg → 100 mg
          "Too little effect on the lower dose"
  Med B   time 08:00 → 21:00
          "Made me drowsy during the day"
  Med C   started, 10 mg at 21:00
  Entry note: ...
```

```
04 Mar   Symptoms                                  [Edit] [Delete]
  Depression
    –  Low mood                 No change                now Moderate
  Anxiety
    ↗  Nervousness or tension   Slight worsening         now Moderate
       "Work presentation"
    ↑  Restlessness             Noticeable worsening     now Severe
  Side effects
    ↗  Nausea                   Slight worsening         now Mild
  Entry note: ...
```

```
04 Mar   Habits, compared with 03 Mar              [Edit] [Delete]
  2 of 5 done
    ✓  Regular meals          done             no change
    ✗  Physical activity      not done         was done
       "Knee pain"
    ...
  Entry note: ...
```

**Edit** turns the same panel into the form for that entry. After saving, the panel shows the new diff, and every affected label and graph point is updated. Markers can also be reached and opened with the keyboard.

### Notes

There are two kinds of note, both optional plain text:

- **Entry note:** one for the entry as a whole.
- **Change note:** one for each line in the panel. This covers every regimen change (started, stopped, dose, time, intake added or removed), every answered symptom and every answered habit, including those with no change.

In the forms, each line has an "Add note" button that opens a text field beside it. In the regimen form the button is on the lines of the diff preview. A change to both the time and the dose of one intake is one line, so it has one note. In the first regimen, every medication counts as started and can have a note.

Regimen changes are calculated, so editing or deleting an earlier entry can make a change with a note disappear. The note is then **kept** and shown at the bottom of the panel as "Note on a change that no longer exists", with the medication's name, until the user deletes it. If the same change comes back, the note is attached to it again.

## Regimen model

A regimen is a list of intakes, as in the sketch: `[(clock, med, dose)]`. Every intake has a clock time and repeats daily. A medication taken twice a day is two intakes. Each medication has one fixed unit, such as mg, so that doses can always be compared.

Each regimen entry stores the **complete** regimen. Diffs and label counts are calculated when read and never saved, so backdating, editing or deleting an entry cannot leave a wrong diff behind.

### Medication store

Every medication the user enters is saved in a store and can be reused in later regimen changes. Each row in the regimen form offers two ways to choose a medication:

- **Dropdown:** all medications in the store, including ones that were stopped. Those in the current regimen come first, then the rest alphabetically. Choosing one also fills in its unit.
- **New medication:** an input field for the name and one for the unit.

A new medication is added to the store when the regimen entry is saved, not while typing. It stays there when it is stopped or when the entry is deleted. If the typed name already exists, ignoring upper and lower case, the stored medication is used instead of creating a duplicate. If the typed unit differs from the stored one, the app says so and does not save.

### Diff rules

Compare with the previous regimen entry, one medication at a time:

1. Only in the new regimen: **started**. Only in the old one: **stopped**. This is `Δ[meds]`.
2. Same clock time, different dose: **dose changed**. This is `Δdose[meds]`.
3. Pair the remaining intakes in time order: **time changed**, plus the dose if that differs too. This is `Δtiming[meds]`.
4. Anything still unpaired: **intake added** or **intake removed**. This counts under Timing.

If an earlier entry is edited or deleted so that a later one no longer differs from it, the later entry stays and its label says "No change".

## Symptom tracker

There is one symptom tracker. The user sets how severe a symptom is **once**, when they start tracking it. After that they only record how it changes, and the app works out where it stands now.

### Groups and predefined symptoms

Symptoms belong to a group, such as a condition or "Side effects". The groups and the predefined symptoms come from a [config file](#config-file), so everyone can track what fits them. They cannot be edited or deleted in the app. The user can add custom symptoms to every group.

### Config file

`config/symptoms.yaml` lists the groups in the order they are shown:

```yaml
symptom-groups:
  - name: Migraine
    short-name: MIG
    symptoms:
      - Headache
      - Sensitivity to light

  - name: Other
    short-name: OTH
```

- The file is private and not committed, because it can say a lot about the user's health. The `config/*.example.yaml` files cover several mental and physical conditions, and there is an empty template.
- All files follow `config/symptoms.schema.json`. The examples also share an order: the groups for the condition, then "Side effects", then an empty "Other".
- The app reads it when it starts, and does not start if the file is missing or has an error.
- The short name, at most 5 characters, is shown on the timeline and identifies the group. Changing only the name keeps the group and its history.
- A group without symptoms is allowed, for the user's own symptoms.
- Removing something from the file never deletes history. A symptom that has been recorded becomes one of the user's own. A group stays, after the others, as long as it has symptoms.
- Adding a symptom the user already has as their own makes it predefined, with its history.
- Renaming a symptom counts as removing the old one and adding a new one.

### Custom symptoms

Custom symptoms must name something unwanted, because worsening always means more of it: "Poor sleep" works, "Good sleep" does not. The form says so.

### Starting to track a symptom

In the symptom form, the user picks a group from a dropdown and then ticks symptoms in that group's [dropdown with two sections](#dropdowns-with-two-sections). Any combination of symptoms from any groups can be tracked. For each newly ticked symptom the form asks for:

1. **Severity now:** mild, moderate or severe.
2. **"I already had this symptom":** a checkbox. It is ticked in advance in the very first symptom entry, and when a symptom is started again after it was stopped, because that is usually done to correct its severity. Otherwise it is unticked.

The checkbox separates a new symptom, which counts as worse, from an old one the user has only now begun to track, which does not. A symptom that returns after remission is always counted as returned, so the checkbox is not shown.

### The change scale

In each entry, every active symptom can be given one step:

| Icon | Step | Counts as | Moves severity by |
|---|---|---|---|
| ⇈ | Severe worsening | + | 3 up |
| ↑ | Noticeable worsening | + | 2 up |
| ↗ | Slight worsening | + | 1 up |
| – | No change | | 0 |
| ↘ | Slight improvement | − | 1 down |
| ↓ | Noticeable improvement | − | 2 down |
| ✓ | Complete remission | − | To 0, and leaves the list |

Up always means worse and down always means better. The icon is always shown with its label, so the meaning never depends on icon or colour alone.

### Current severity

The app keeps count of severity with a number, but shows only the word:

| Shown as | Number | Starting value |
|---|---|---|
| In remission | 0 | |
| Mild | 1–3 | 2 |
| Moderate | 4–6 | 5 |
| Severe | 7 or more | 8 |

- A severe worsening therefore always moves a mild or moderate symptom up one whole word, while a slight one may stay within the same word.
- An active symptom never goes below 1. Only the user can decide that it is in complete remission.
- Current severity is an estimate built from many small steps. If it no longer feels right, the user can stop tracking the symptom and start it again with a new severity.

### Symptom rules

- There is at most one symptom entry per date. Opening a date that already has one edits it. An entry keeps its date.
- Each step is relative to the **previous time that symptom was answered**. Two slight improvements in a row mean that it improved twice.
- The form lists all active symptoms by group. Nothing is filled in beforehand. **No change for the rest** fills in every symptom not yet answered.
- A symptom can be skipped. That moves nothing, just like "No change", but the panel does not list it as answered.
- A symptom is **active** from when tracking starts until complete remission or until it is stopped.
- **Remission** removes a symptom from the list going forward. Its history stays, and it can be ticked again if it returns.
- **Stop tracking**, by unticking the symptom, also removes it from the list but counts as neither better nor worse.
- A symptom gets no step in the entry where its tracking starts.
- If editing, backdating or deleting an entry would break a symptom's order, such as an improvement after remission, the app refuses and names the entry it conflicts with.
- A custom symptom can be deleted only if it has never been recorded.

## Habit tracker

The user records once a day which of their tracked habits they did. This is separate from the symptom entry, so either can be filled in without the other.

### System habits

These come with the app and cannot be edited or deleted:

Enough sleep · Regular bedtime · Physical activity · Time outdoors · Regular meals · Enough water · Social contact · Relaxation or meditation · No screens before bed · No alcohol · No nicotine · No caffeine late in the day

The user can add their own habits, which extend this list. All habits are worded so that **doing them is meant to help**, and the form for own habits says so. Otherwise "3 of 5 done" has no clear meaning: "No alcohol" works, "Drank alcohol" does not.

### Habit rules

- Habits to track are ticked in a [dropdown with two sections](#dropdowns-with-two-sections) in the habit form. None are ticked from the start. Ticks are saved straight away, without saving the entry. Unticking a habit only affects new entries.
- There is at most one habit entry per date. Opening a date that already has one edits it. An entry keeps its date.
- Each tracked habit is answered with **done** or **not done**. Nothing is filled in beforehand, and any habit can be skipped. A skipped habit is left out, not counted as not done.
- When editing an old entry, the form also shows habits answered that day that are no longer tracked.
- + and − compare with the previous habit entry, even if days are missing in between. Only habits answered in both are compared. The first entry shows only the number done.
- An own habit can be deleted only if it has never been recorded.

## Development graph

A line graph just above the timeline shows whether things are getting better or worse overall. It has one point per day, combining symptoms and habits. **Regimen changes never affect the line.**

```
 Better
   │        ●───●
   │   ●───╱     ╲
   │  ╱           ●───○───●
 0 ┼─●                     ╲
   │                        ●
 Worse
 ──┼───────[•]───────┼───────────  timeline
```

### How a point is calculated

The line starts at 0 and is a running total. Each day it moves by the sum of that day's points:

| What happened | Points |
|---|---|
| Slight improvement or worsening | +1 or −1 |
| Noticeable improvement or worsening | +2 or −2 |
| Severe worsening | −3 |
| Complete remission | + the severity number the symptom had left |
| New or returned symptom | − its starting value: mild 2, moderate 5, severe 8 |
| Habit done that was not done last time | +1 |
| Habit not done that was done last time | −1 |

A habit counts as much as a slight symptom change, and larger symptom changes count for more. For symptoms, the points are simply how far the severity number moved.

Example for 04 Mar:

| Part | What happened | Points |
|---|---|---|
| Symptoms | Nervousness slightly worse, restlessness noticeably worse, nausea slightly worse | −4 |
| Habits | Two habits done the day before were not done | −2 |
| **Total** | The line moves down by 6 | **−6** |

### Graph rules

- A habit is compared with the **last time it was answered**. The first answer is its starting point and gives 0 points.
- Skipping a symptom, a habit or a whole day never counts as better or worse.
- Starting to track a symptom the user already had gives 0 points, and so does stopping.
- An improvement gives no points when the symptom is already at 1, the lowest value for an active symptom.
- A new symptom that later goes into remission ends exactly where it started, so symptoms that come and go do not lift the line over time.
- The line runs from the first symptom or habit entry to today. A day with neither keeps the value from the day before and has a hollow point.
- Nothing is saved. The line is calculated from the entries, so backdating, editing or deleting an entry corrects it from that day on.

### Display

- It shares the timeline's days and scrolls with it.
- **Up means better.** The axis says "Better" and "Worse", because the symptom icons use up for worse.
- A thin vertical line marks each regimen change, so that its timing can be compared with the line. It is only a marker.
- The scale fits the whole line, but always covers at least 12 points, so that small changes look small.
- Pointing at a day shows its points. With the keyboard, the arrow keys move between days.
- Clicking a point, or opening it with the keyboard, shows that day's points for symptoms and habits in the panel, with links to the entries.
- The number itself has no medical meaning, and depends on how much is tracked. The app shows the direction and never interprets it or claims that a medication caused it.

## Dropdowns with two sections

The habit dropdown, and the symptom dropdown for each group, always have two sections with headings:

```
Physical activity, Regular meals, Journaling   ▾
┌──────────────────────────────┐
│ ADDED BY ME                  │
│  [x] Journaling              │
│  [ ] Called a friend         │
│                              │
│ FROM THE SYSTEM              │
│  [ ] Enough sleep            │
│  [x] Physical activity       │
│  [x] Regular meals           │
│  ...                         │
├──────────────────────────────┤
│ + Add your own: [__________] │
└──────────────────────────────┘
```

- Several items can be ticked at once, and the ticked ones are tracked.
- A new item goes into "Added by me" and is ticked straight away.
- An empty section says so: "Nothing added yet", or "None from the system" for the group Other.
- Both dropdowns are the same component. The headings are real headings for screen readers, and everything works with the keyboard.

The group dropdown and the medication dropdown are not split, because each has only one kind of item: groups all come from the config file, and medications are all the user's own.

## Screens

| Route | Purpose |
|---|---|
| `/` | Current regimen, active symptoms, development graph, timeline, diff and edit panel, and buttons for the three entry types |
| `/regimen/new` | Starts as a copy of the current regimen. Edit, add or remove rows, choosing medications from the dropdown or entering new ones. Preview the diff, save |
| `/symptoms/[date]` | Record or edit the symptom entry for a date, and start or stop tracking symptoms. The button on `/` opens today |
| `/habits/[date]` | Record or edit the habit entry for a date, and choose which habits to track. The button on `/` opens today |

The selected entry or graph day is part of the address (`/?entry=12` or `/?day=2026-03-04`), so reload and the back button work.

When a regimen change is backdated, the form starts from the regimen that applied on that date. In the same way, a backdated symptom entry lists the symptoms that were active on that date.

Validation, enforced by the backend:

- When saved, a regimen entry must differ from the one before it.
- Doses must be greater than 0.
- Regimen entries cannot be dated in the future, because planned changes are not in v1.
- A medication cannot appear twice at the same time.
- An empty regimen is allowed and means that everything was stopped.
- A symptom entry must include at least one symptom: a step, "No change", a start or a stop.
- A symptom that starts must have a severity.
- Each symptom's changes must follow the order described under [Symptom rules](#symptom-rules).
- A habit entry must include at least one answered habit.
- Symptom and habit entries cannot be dated in the future.
- Symptom names must be unique within a group, and habit names must be unique. Upper and lower case are treated as the same.

## Technical design

```
browser → frontend (SvelteKit) → backend (Spring Boot) → db (PostgreSQL)
```

| Part | Choice |
|---|---|
| Frontend | SvelteKit, TypeScript, plain CSS. Calls the backend from its server side |
| Backend | Java, Spring Boot, Maven. REST with JSON, SQL through `JdbcClient` |
| Database | PostgreSQL, data in a named Docker volume |
| Schema | Flyway migrations, run by the backend at startup |
| Running it | One `docker compose up --build` starts everything |

- Regimen diffs, active symptoms and their severity, habit totals, graph points and all label counts are calculated in the backend, so the rules exist in one place. The form preview uses the same code.
- Only the frontend is published, on `127.0.0.1`. The backend and database are reachable only inside the Compose network.
- Startup order uses health checks: database, then backend, then frontend.
- The database password comes from `.env`, which is not committed. An `.env.example` is.
- Single user and no login while it runs locally. Hosting it later requires login and HTTPS first.
- No analytics and no third-party requests from the app, since this is health data.

### API

| Endpoint | Purpose |
|---|---|
| `GET /api/timeline` | All entries with diffs, label counts and notes |
| `GET /api/development` | One point per day for the graph, split into symptoms and habits |
| `GET /api/regimen?at=` | The regimen that applied at a given date and time |
| `GET /api/meds` | The medication store, for the dropdown |
| `POST /api/regimen-entries/preview` | The diff for an unsaved regimen |
| `POST /api/regimen-entries`, `PUT` and `DELETE /api/regimen-entries/{id}` | Create, edit, delete |
| `GET /api/symptom-groups` | Groups with all their symptoms, and whether each is predefined |
| `GET /api/active-symptoms?date=` | The symptoms active on a date, with severity and latest change |
| `POST /api/symptoms`, `DELETE /api/symptoms/{id}` | Add or delete a custom symptom |
| `GET /api/symptom-entries?date=` | What the form for a date needs: its entry, if there is one, and where each symptom stood before that date |
| `POST /api/symptom-entries`, `PUT` and `DELETE /api/symptom-entries/{id}` | Create, edit, delete |
| `GET /api/habits` | All habits, whether each is from the system, and which are tracked |
| `PUT /api/tracked-habits` | Save which habits are tracked |
| `POST /api/habits`, `DELETE /api/habits/{id}` | Add or delete an own habit |
| `GET /api/habit-entries?date=` | The habit entry for a date, if there is one |
| `POST /api/habit-entries`, `PUT` and `DELETE /api/habit-entries/{id}` | Create, edit, delete |
| `GET /api/export` | Everything as JSON, for backup |

An intake in a regimen request has either the id of a stored medication or a new name and unit. New medications are saved in the same transaction as the entry.

### Schema (`V1__init.sql`)

```
entries         id, type ('REGIMEN' | 'SYMPTOM' | 'HABIT'), occurred_at, note, created_at

meds            id, name (unique, ignoring case), unit
intakes         entry_id, med_id, clock, dose    key: entry_id, med_id, clock
regimen_notes   id, entry_id, med_id, clock_before, clock_after, note
                unique: entry_id, med_id, clock_before, clock_after (nulls not distinct)

symptom_groups  id, name, short_name, position
symptoms        id, group_id, name, predefined, position
                unique: group_id, name (ignoring case)
symptom_changes entry_id, symptom_id, change, start_severity, note
                key: entry_id, symptom_id

habits          id, name (unique, ignoring case), predefined, tracked, position
habit_checks    entry_id, habit_id, done, note   key: entry_id, habit_id
```

`change` is one of:

- `STARTED_NEW`, `STARTED_EXISTING` or `STOPPED`
- `SEVERELY_WORSE`, `NOTICEABLY_WORSE`, `SLIGHTLY_WORSE`, `NO_CHANGE`, `SLIGHTLY_BETTER`, `NOTICEABLY_BETTER` or `REMISSION`

`start_severity` is `MILD`, `MODERATE` or `SEVERE`, and is set only for the two `STARTED` values. A returned symptom is a `STARTED_NEW` after a `REMISSION`. Current severity and active symptoms are calculated from these rows and never saved. Icons and labels belong to the frontend.

`entries.note` is the entry note. Symptom and habit notes are stored with their row. A regimen change note points to its change by medication and clock times:

| Change | `clock_before` | `clock_after` |
|---|---|---|
| Started or stopped | empty | empty |
| Dose changed | the clock time | the same clock time |
| Time changed | old time | new time |
| Intake added | empty | new time |
| Intake removed | old time | empty |

The system habits are inserted by the Flyway migration, and the groups and predefined symptoms from the [config file](#config-file) at every start. The user's own items share the same tables, and `predefined` decides which dropdown section an item appears in.

A unique index allows only one `SYMPTOM` and one `HABIT` entry per date, stored with the time 00:00. `occurred_at` is local date and time without a time zone, and `clock` is a plain time. `dose` is an exact decimal. Regimen entries at the same moment are ordered by `id`.

### Project layout

```
compose.yaml
.env.example
config/
  symptoms.yaml            private, not committed
  symptoms.schema.json     the format
  *.example.yaml           examples to copy
frontend/
  Dockerfile
  src/lib/components/      timeline, graph, marker, diff panel, forms
  src/lib/server/api.ts    calls to the backend
  src/routes/
backend/
  Dockerfile
  pom.xml
  src/main/java/           controllers, services, diff logic, queries
  src/main/resources/db/migration/V1__init.sql
  src/test/java/
```

## Not in v1

- As-needed medication
- Logging whether each dose was taken, and reminders
- Schedules that are not daily (weekly, every other day, injections)
- Tapering plans or future changes
- Renaming or merging medications, custom symptoms and own habits
- Changing groups and predefined symptoms in the app itself, and changing the system habits
- Several symptom entries on the same day
- Habit amounts, weekly goals and streaks
- Other charts and statistics, and separate lines for each group
- Medication database, interaction checks or any medical advice
- Hosting, login, several users or sharing

## Done when

- `docker compose up --build` starts the whole app from a clean checkout with only `.env` added.
- All three entry types can be created, edited, backdated and deleted.
- Labels, diffs, current severity and the graph are correct after each of those actions.
- A medication entered once can be chosen from the dropdown in every later regimen change.
- Any combination of predefined and own symptoms and habits can be tracked, and changing it leaves old entries untouched.
- The habit and symptom dropdowns always show the user's own items and the system's in separate sections.
- Clicking any marker shows its diff, and it can be edited from there.
- A symptom in remission leaves the list, keeps its history and can return.
- Every change can have its own note, and no note is lost when another entry is edited or deleted.
- The graph has one point per day, lines up with the timeline, and stays the same when only regimen entries change.
- Every diff, label, severity, graph and symptom order rule has a passing unit test.
- Migrations and queries are tested against a real PostgreSQL.
- Data survives `docker compose down` and a new `up`.

## Decisions

Still open:

| | Question | Proposal | Alternative |
|---|---|---|---|
| O1 | What do + and − count for Timing? | Clock times added and removed, so a moved intake is +1 −1 | + for later and − for earlier |

Decided:

- English interface
- PostgreSQL with Flyway for schema changes, and a Java and Spring Boot backend
- Everything runs locally in Docker Compose for now
- Horizontal timeline, with + and − labels on every marker, and click to see the diff and edit
- No as-needed medication
- Medications are stored when first used, then chosen from a dropdown or entered as new
- One symptom tracker, grouped by condition, replaces the separate mood and symptom entries
- Severity is set once as mild, moderate or severe. After that only changes are recorded
- The change scale has three steps each way, from severe worsening to complete remission, each with an icon and label
- Complete remission removes a symptom from the list going forward
- Thoughts of self-harm or suicide is a predefined depression symptom, treated like any other
- Symptoms and habits are separate daily entries, each with its own form
- Symptom and habit dropdowns are split into the user's own items and the system's
- Optional note on every change, as well as on the entry
- A daily development graph that regimen changes do not affect. A habit counts as much as a slight symptom change, and larger symptom changes count for more
