# UCUCraft Skills

Optional player professions with class scrolls, smithing, rune carving, and specialist trim enchanting.

Targets Paper 26.4 and Java 25. Build from this checkout with `sh gradlew build`.

## Commands

`/skills` (alias `/sk`). With no arguments it shows the help, which lists only what the sender may use.

| Command | Who | Effect |
|---|---|---|
| `/skills help` | everyone | List the commands |
| `/skills class` | everyone | Your class, level and XP |
| `/skills class remove` | everyone | Forget your class |
| `/skills stance [assault\|guard]` | everyone | Show or switch Warrior stance (level 3) |
| `/skills minigame <id>` | everyone | Play a minigame |
| `/skills scroll [class]` | admin | Get a class scroll |
| `/skills set <class> [player]` | admin | Assign a class |
| `/skills addxp <amount> [player]` | admin | Grant XP |
| `/skills damage [on\|off]` | admin | Show the final damage of each of your hits in the action bar |
| `/skills reload` | admin | Reload config and language |

## Permissions

| Permission | Default | Grants |
|---|---|---|
| `ucucraft.skills.use` | true | Player commands |
| `ucucraft.skills.admin` | op | Admin commands |

## Messages

Chat messages use the `[Skills]` prefix in blue (`[Навички]` in Ukrainian). Hunter aim, rune procs, trim table hints, minigame prompts and the damage readout use the action bar and mark it for the [Weather season line](https://github.com/ucucraft/ucucraft-map/blob/main/CONVENTIONS.md#sharing-the-action-bar). The sequence memory minigame shows its sequence as a title, an exception the conventions allow for gameplay displays. `lang/en.yml` and `lang/uk.yml` hold the text; pick one with `language` in `config.yml`. New keys are added to an existing file on startup and edited values are kept.

[Architecture](docs/architecture.md) · [Profession guides](docs)
