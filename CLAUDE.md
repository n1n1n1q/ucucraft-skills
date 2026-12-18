# UcucraftSkills — agent guide

Paper **26.4** plugin, Java **25**, Gradle (Kotlin DSL). Adds player classes/specialties
("skills") with level progression, a scroll item that grants a class, per-class bonuses, and a
minigame module that revamps regular mechanics.

This file is the map for anyone (human or AI) extending the plugin. Read it before touching code.

Start with `docs/architecture.md` and the guide for the profession being changed. Ordinary enchantments cap at I. Runesmith trim levels and carved levels have separate rules. Skills checks Items tags and supplies the blacksmith service.

[Architecture](docs/architecture.md) · [Profession guides](docs) · [Workspace map](https://github.com/ucucraft/ucucraft-map/blob/main/WORKSPACE_MAP.md)

## Golden rules
1. Reuse Paper/Adventure and the JDK. Don't reinvent what a standard library already does.
2. Keep it simple. Small classes, small public surfaces, no speculative abstraction.
3. Few comments — only brief javadoc on public interfaces.
4. **Every user-facing string lives in `lang/*.yml`.** Never hardcode a message in Java.
5. **Every tunable lives in `config.yml`.** Classes are code-registered but read numbers from config.
6. The message prefix is the `prefix` key of the language file and is applied by `LangManager`. Never hardcode it.
7. Action bars go through `util.ActionBars`, which marks the bar for the Weather season line. Follow the [plugin conventions](https://github.com/ucucraft/ucucraft-map/blob/main/CONVENTIONS.md).

Stock configs and language files from 0.1.0 and 0.2.0 update automatically. Customized files keep their values. Check the shipped config for balance changes. Existing player profiles keep their class and level.

## Build & run
```
# JDK 25 required. On this machine:
export JAVA_HOME="C:\Users\basys\scoop\apps\openjdk25\current"   # PowerShell: $env:JAVA_HOME=...
gradle build            # -> build/libs/ucucraft-skills-<version>.jar
```
Adjust the Paper API build in `build.gradle.kts` (`paperApiVersion`) to your server.

> Note: the Gradle **wrapper** (`gradlew`/`gradlew.bat`) fails here because the repo path
> contains non-ASCII characters (`Документы`) that cmd.exe/Git Bash mangle in the wrapper script.
> Use a system-installed `gradle`, or move the repo to an ASCII path. Compilation is unaffected.

## Architecture
`SkillsPlugin#onEnable` constructs and wires every module. Modules talk only through public
methods; none reaches into another's internals.

| Package | Responsibility |
|---|---|
| `config` | `ConfigManager` — typed access to `config.yml`. |
| `lang` | `LangManager` — loads `lang/<language>.yml`, adds missing keys from the bundled copy, renders MiniMessage, applies the prefix from the language file. |
| `data` | `DataStore` (interface) + `YamlDataStore`; `PlayerProfile` holds class/level/xp. |
| `classes` | `SkillClass`, `SkillClassRegistry`, `ClassManager` (assign/xp/level/bonuses), `BonusType`. |
| `item` | `ScrollItem` (builds/identifies the scroll via PDC), `ScrollListener`. |
| `minigame` | `Minigame`, `MinigameSession`, `MinigameResult`, `MinigameManager` + `games/`. |
| `smithing` | Hammer forging at anvils, class access for UcucraftItems, modifier rolls and item attributes. |
| `hunter` | Hunter (ranged): reuses the smithing modifier system for bows/crossbows via `HunterManager`; combat abilities in `HunterCombat`/`HunterCrossbow`; `GlowService`/`GlowPolicy` expose the highlight ability as a Bukkit service. |
| `thief` | Thief (stealth): `ThiefManager` (lockpicking), `ThiefCombat` (fall/backstab), `ThiefPickpocket`, `ThiefSmoke`; soft-dep hooks `Lockpick` (ucucraft-items) and `CountriesHook` (Countries API). |
| `warrior` | WarriorCombat handles charged melee hits and shield defense against hostile mobs. Level 3 unlocks mutually exclusive Assault and Guard stances. |
| `runes` | Runesmith (enchanting): data-driven `Rune`/`RuneRegistry` (`runes/*.yml`, one per vanilla trim pattern), `RuneRoller`, `RuneService` (PDC + trim/enchant/lore), `RunesmithManager` (carve/upgrade/duplicate/transfer/strip/read), `ResonanceService` (level-4 passive), `EnchantmentGate` (vanilla enchant cap, enabled by default). |
| `command` | `SkillsCommand` — the single `/skills` entry point. |

Persistence goes through `DataStore`; only `YamlDataStore` exists today. To add SQLite/MySQL,
implement `DataStore` and swap the instance in `SkillsPlugin` — nothing else changes.

## Accessibility principle ("deaf players nerfed, skills compensate")
Prefer **visual** mechanics. The rhythm minigame is a fully visual timing bar (marker + green target
on the action bar, pressed with space) — no hearing needed. When a mechanic *does* lean on a sound
cue, pair it with an on-screen equivalent: classes expose an accessibility bonus (config
`classes.<id>.visual-cue-level`, hook `ClassManager#accessibilityCueLevel(player)`) that a mechanic
can read to add a visual cue a non-hearing player compensates through their class.

## Extending
- Add a class → `docs/adding-a-class.md`
- Add a minigame → `docs/adding-a-minigame.md`
- Minigame catalogue & design → `docs/minigames.md`
- Overall layout & data flow → `docs/architecture.md`
- Blacksmith class & bonus rolls → `docs/blacksmith.md`
- Hunter class (bows/crossbows, ranged abilities, glow API) → `docs/hunter.md`
- Thief class (lockpicking, backstab, pickpocket, smoke; Countries/items soft-deps) → `docs/thief.md`
- Warrior melee perks → `docs/warrior.md`
- Runesmith class (enchant carving via armor trims, the six-path enchant cap) → `docs/runesmith.md`
- Which template grants which enchantment, and where each drops → `docs/enchantment-sources.md`
- Weapon/tool/armor modifiers (data-driven) → `docs/modifiers.md`

## Deliberately not done yet (next milestones)
- Making the scroll obtainable (loot/crafting/villager trade).
- Full class roster + balancing; special items and abilities per class.
- Wiring minigames in front of real vanilla mechanics (mining/fishing/combat) — see
  `docs/minigames.md` for the intended hook.
- SQLite/MySQL storage, GUI class-selection menu.
- `plugin.yml` still uses the classic command block; migrating to `paper-plugin.yml` + Brigadier
  is optional and can come later.

- Known bugs and what is still to test live in [TESTING.md](TESTING.md), one GitHub issue per entry. Add an entry when you find a bug or leave something untested, then run `scripts/sync_issues.py` from ucucraft/.github to open its issue.
