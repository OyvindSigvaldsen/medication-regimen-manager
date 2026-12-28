-- Local date and time without a time zone: the app is about the user's own day.
create table entries (
    id          bigint generated always as identity primary key,
    type        text      not null check (type in ('REGIMEN', 'SYMPTOM', 'HABIT')),
    occurred_at timestamp not null,
    note        text,
    created_at  timestamptz not null default now(),
    -- Symptom and habit entries have only a date.
    check (type = 'REGIMEN' or occurred_at::time = time '00:00')
);

create index entries_occurred_at on entries (occurred_at, id);

-- At most one symptom entry and one habit entry per date.
create unique index entries_one_per_date on entries (type, (occurred_at::date))
    where type in ('SYMPTOM', 'HABIT');

-- Regimen -----------------------------------------------------------------

create table meds (
    id   bigint generated always as identity primary key,
    name text not null check (trim(name) <> ''),
    unit text not null check (trim(unit) <> '')
);

create unique index meds_name on meds (lower(name));

-- A regimen entry stores the complete regimen. No rows means everything was stopped.
create table intakes (
    entry_id bigint  not null references entries on delete cascade,
    med_id   bigint  not null references meds,
    clock    time    not null,
    dose     numeric not null check (dose > 0),
    primary key (entry_id, med_id, clock)
);

-- Points to a calculated change by medication and clock times, see SPEC.md.
create table regimen_notes (
    id           bigint generated always as identity primary key,
    entry_id     bigint not null references entries on delete cascade,
    med_id       bigint not null references meds,
    clock_before time,
    clock_after  time,
    note         text   not null,
    unique nulls not distinct (entry_id, med_id, clock_before, clock_after)
);

-- Symptoms ----------------------------------------------------------------

create table symptom_groups (
    id         bigint generated always as identity primary key,
    name       text not null unique,
    short_name text not null unique,
    position   int  not null
);

create table symptoms (
    id         bigint generated always as identity primary key,
    group_id   bigint  not null references symptom_groups,
    name       text    not null check (trim(name) <> ''),
    predefined boolean not null default false,
    position   int     not null default 0
);

create unique index symptoms_name on symptoms (group_id, lower(name));

create table symptom_changes (
    entry_id       bigint not null references entries on delete cascade,
    symptom_id     bigint not null references symptoms,
    change         text   not null check (change in (
        'STARTED_NEW', 'STARTED_EXISTING', 'STOPPED',
        'SEVERELY_WORSE', 'NOTICEABLY_WORSE', 'SLIGHTLY_WORSE', 'NO_CHANGE',
        'SLIGHTLY_BETTER', 'NOTICEABLY_BETTER', 'REMISSION')),
    start_severity text check (start_severity in ('MILD', 'MODERATE', 'SEVERE')),
    note           text,
    primary key (entry_id, symptom_id),
    -- Severity is set when tracking starts, and only then.
    check ((change in ('STARTED_NEW', 'STARTED_EXISTING')) = (start_severity is not null))
);

create index symptom_changes_symptom on symptom_changes (symptom_id);

-- Habits ------------------------------------------------------------------

create table habits (
    id         bigint generated always as identity primary key,
    name       text    not null check (trim(name) <> ''),
    predefined boolean not null default false,
    tracked    boolean not null default false,
    position   int     not null default 0
);

create unique index habits_name on habits (lower(name));

create table habit_checks (
    entry_id bigint  not null references entries on delete cascade,
    habit_id bigint  not null references habits,
    done     boolean not null,
    note     text,
    primary key (entry_id, habit_id)
);

create index habit_checks_habit on habit_checks (habit_id);

-- What the system provides ------------------------------------------------

-- Symptom groups and their symptoms come from config/symptoms.yaml, see SymptomCatalog.

insert into habits (name, predefined, position)
select name, true, position
from unnest(array[
    'Enough sleep', 'Regular bedtime', 'Physical activity', 'Time outdoors', 'Regular meals',
    'Enough water', 'Social contact', 'Relaxation or meditation', 'No screens before bed',
    'No alcohol', 'No nicotine', 'No caffeine late in the day'
]) with ordinality as h (name, position);
