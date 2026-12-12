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

## Reference sources

The task files name Create 1.21.1 paths as `CREATE/...`. Get them with:
```
git clone --depth 1 -b mc1.21.1/dev https://github.com/Creators-of-Create/Create CREATE
```
Generated assets / data are under `CREATE/src/generated/resources`, hand-made ones under
`CREATE/src/main/resources`, code under `CREATE/src/main/java/com/simibubi/create`.

Minecraft 26.1.2 / NeoForge sources: see AGENT_GUIDE section 5. When you override or call a vanilla method,
grep its signature there; that is where compile errors come from.

## Tasks

| Id | Task | Size | Depends on | Status |
|---|---|---|---|---|
| B1 | [Brass materials and brass casing](B1-brass-materials.md) | small, mostly data | - | open |
| B2 | [Brass funnel and brass belt funnel](B2-brass-funnel.md) | small, code + data | B1 merged | open |

Tasks are ordered: do B1 first. B2 is written so it can start on a branch made from B1's branch if B1 isn't
merged yet (say so in your reply).
