# AGENTS.md: start here

Any agent working in this repo, or porting **any** NeoForge mod 1.21.1 -> 26.1.2 with this repo's tools, starts here.
Everything you need is committed under `tools/modkit/`; nothing is assumed to live in a chat or a sandbox.

| You are doing | Read |
|---|---|
| Work on creating-minamalism (the Create port) | [`docs/AGENT_GUIDE.md`](docs/AGENT_GUIDE.md): owner rules, status, workflow |
| A hand-off job (M-tasks) | [`docs/handoff/README.md`](docs/handoff/README.md) |
| Porting another mod (Create or not) | the recipe below |
| Every modkit command in detail | [`tools/modkit/MODKIT.md`](tools/modkit/MODKIT.md) |
| 26.1.2 API facts | [`docs/PORTING_NOTES.md`](docs/PORTING_NOTES.md) |

Owner rules that apply everywhere: commit as `Kragnoth` (`git -c user.name=Kragnoth -c user.email=kragnoth@users.noreply.github.com`),
work on a branch unless told otherwise, don't launch the game, keep token use low (use the tools below instead of
reading big sources), stop when returns diminish.

## What lives where (`tools/modkit/`)

| Path | What | Rebuild |
|---|---|---|
| `modkit.py` | the CLI (`M="python3 tools/modkit/modkit.py"`) | - |
| `mapdb/1.21.1-26.1.2.jsonl.gz` | **API map**: every Minecraft/NeoForge member that changed 1.21.1 -> 26.1.2, with status (removed, private, resignatured, inherited, deprecated, callers_moved), how much vanilla uses it, ranked replacements with confidence 0-1 and evidence | `$M mapdb-build` (13 s, from jars) |
| `mapdb/*.same.tsv.gz` | the 41k used members that did **not** change (so "unchanged" is a real answer) | same |
| `mapdb/*.hier.tsv.gz` | 26.1.2 class hierarchy (supertype checks) | same |
| `mapdb/Extract.java`, `build.py` | how the map is built (ASM over the jars, call-site diffing) | - |
| `convert/Resolve.java`, `convert.py` | **converter**: javac-exact resolution of an old source tree + map-driven rewrite | - |
| `modkit_rules.json` (repo root), built-in rules | regex rewrites (`xform`) for patterns the map can't express (GUI, events) | edit by hand |
| `modkit_learned.json`, `learned_ports.json` | rewrites learned from finished ports (Create, Sophisticated*, Mekanism, AE2) | `$M learn` |

## Porting a mod 1.21.1 -> 26.1.2 (any mod)

```bash
M="python3 tools/modkit/modkit.py"
# 0. java 25 on PATH for the tools; the old project's Gradle may need java 21 (--java-home)
# 1. old compile classpath, from a checkout of the mod's 1.21.1 branch (runs createMinecraftArtifacts once)
$M oldcp /path/to/mod-1.21.1 --out /tmp/oldcp.txt --java-home /usr/lib/jvm/java-21-openjdk-amd64
# 2. convert the whole tree (seconds): exact resolution + map edits by confidence + xform rules
$M convert /path/to/mod-1.21.1/src/main/java --out /tmp/ported --cp @/tmp/oldcp.txt
# 3. measure against 26.1.2 (classpath of the mod's 26.1.2 branch / build setup)
$M oldcp /path/to/mod-26.1.2 --out /tmp/newcp.txt
$M errcount /tmp/ported --cp @/tmp/newcp.txt
# 4. finish by hand/LLM: only the marked lines
grep -rn "// PORT?" /tmp/ported      # needs a decision; candidates + confidence in the comment
grep -rn "// PORT~" /tmp/ported      # applied below 0.90: glance at it
# 5. one member at a time
$M map Entity.hurt Inventory.items ResourceLocation
```

`/tmp/ported/PORT_REPORT.md` lists every flag (highest confidence first) and every applied member edit. Copy the
result into the 26.1.2 branch, fix the flagged lines, build, then delete the `// PORT~` markers you checked.

What the tools do **not** do: redesigns with no one-to-one member (e.g. `TieredItem`/`ArmorItem` -> data
components, `VillagerTradesEvent` -> trade data, `IItemHandler` -> transfer API, NBT overrides -> `ValueInput`/
`ValueOutput` bodies). `$M map` says "no replacement found" for those and names the vanilla callers to read;
`docs/PORTING_NOTES.md` covers the common ones.

Reference result (Hallmarked, 84 files): 456 -> 196 javac errors in 8 s, no wrong edits in the audit.

## Tools for the Create port specifically
`brief`, `scope`, `port`, `task`, `register`, `check`, `port-assets`, `port-data`, `fly`: see `docs/AGENT_GUIDE.md`
section 5. `port` and `migrate` use the API map automatically.
