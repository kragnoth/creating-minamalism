# Hand-off tasks

Self-contained tasks for another agent (one context window each). Read `docs/AGENT_GUIDE.md` first: its owner
rules (section 2) and checks (section 6) apply to every task here.

## How to work a task

1. Clone and branch off `main`, one branch per task:
   ```
   git clone https://github.com/kragnoth/creating-minamalism && cd creating-minamalism
   git checkout -b handoff/<task-id>
   ```
2. Do only what the task file says. If something is unclear or missing, write it down under "Open questions" in
   your CHANGELOG entry instead of guessing big.
3. Run the section 6 checks. All must be clean.
4. Add a CHANGELOG entry (newest first, `## Unreleased - <title> (<task-id>)`), update the README table rows the
   task names. Do **not** bump `mod_version` (the owner does that when merging).
5. Commit as Kragnoth and push the branch, never `main`:
   ```
   git add -A
   git -c user.name=Kragnoth -c user.email=kragnoth@users.noreply.github.com commit -m "<task-id>: <title>"
   git push -u origin handoff/<task-id>
   ```
6. Reply to the owner: what landed, what differs from Create, what to test, open questions. Short.

Do not compile or launch the game. Do not touch files outside the task's list unless the task says so.

## Staged files (no Create clone needed)

Every asset and data file a task needs (textures, blockstates, models, item definitions, loot tables, recipes
already converted to the port's format, leaf tags) is staged in `handoff/<task-id>/src/...`, laid out exactly as
it goes into the repo, plus `handoff/<task-id>/lang_additions.json`. They sit outside `src/` so they don't load
until installed. Install them in step 1 of the task:

```
cp -r --update=none handoff/<ID>/src/. src/
python3 - <<'PY'
import json
p='src/main/resources/assets/create/lang/en_us.json'
d=json.load(open(p))
for k,v in json.load(open('handoff/<ID>/lang_additions.json')).items():
    d.setdefault(k, v)
open(p,'w').write(json.dumps(d, indent=2, ensure_ascii=False) + '\n')
PY
git rm -r -q handoff/<ID>
```

(`--update=none` never overwrites an existing file. The lang script appends at the end without re-sorting.)
The staged models were checked: every texture they use resolves to a file in the repo or in the staging.

If you need to read Create's own code for comparison (optional), the task file names the class; clone with
`git clone --depth 1 -b mc1.21.1/dev https://github.com/Creators-of-Create/Create CREATE`.

Minecraft 26.1.2 / NeoForge sources: see AGENT_GUIDE section 5. When you override or call a vanilla method,
grep its signature there; that is where compile errors come from.

## Tasks

| Id | Task | Size | Depends on | Status |
|---|---|---|---|---|
| B1 | [Brass materials and brass casing](B1-brass-materials.md) | small, registration + tag edits, files staged | - | open |
| B2 | [Brass funnel and brass belt funnel](B2-brass-funnel.md) | small, one class + registration, files staged | B1 merged | open |

Tasks are ordered: do B1 first. B2 is written so it can start on a branch made from B1's branch if B1 isn't
merged yet (say so in your reply).
