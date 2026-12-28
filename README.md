# Medication timeline

Tracks changes in medication, symptoms and habits on one timeline, for any condition, mental or physical. See [SPEC.md](SPEC.md) for what it should do.

Regimen changes, symptoms, habits and the development graph are built. The JSON export is not built yet.

## Run it

Needs only Docker.

```bash
cp .env.example .env
```

Set `DB_PASSWORD` in `.env`, and `TZ` if you are not in Norway. [Choose what to track](#choose-what-to-track), then:

```bash
docker compose up --build
```

Open <http://localhost:3000>. The data is kept in a Docker volume. `docker compose down` keeps it, and `docker compose down -v` deletes it.

## Choose what to track

The symptom groups come from `config/symptoms.yaml`. Copy the example closest to what you need:

```bash
cp config/migraine.example.yaml config/symptoms.yaml
```

| Example | Groups |
|---|---|
| `adhd.example.yaml` | Attention, hyperactivity |
| `anxiety.example.yaml` | Anxiety, sleep |
| `mood.example.yaml` | Depression, mania |
| `asthma-allergy.example.yaml` | Asthma, allergy |
| `chronic-pain.example.yaml` | Pain, daily life |
| `migraine.example.yaml` | Migraine, between attacks |
| `stomach-bowel.example.yaml` | Bowel, upper stomach |
| `template.example.yaml` | Empty, to fill in yourself |

All of them use the same format: the groups for the condition, then "Side effects", then an empty "Other" for your own symptoms. The format is defined in `config/symptoms.schema.json`, and editors such as VS Code (with the YAML extension) and IntelliJ can use it to show mistakes while you type.

The examples are starting points, not medical checklists. Change them freely, or combine groups from several files.

Git ignores your own file, so your list stays private. After changing it, run:

```bash
docker compose restart backend
```

Removing a symptom from the file never deletes what you have recorded. Keep a group's `short-name`, because it identifies the group.

## Test the backend

Needs Java 25 and a running Docker, which the tests use to start PostgreSQL:

```bash
cd backend && ./mvnw test
```

## Change the schema

Add a new file such as `V2__add_something.sql` in `backend/src/main/resources/db/migration`. Never edit a migration that has already run.
