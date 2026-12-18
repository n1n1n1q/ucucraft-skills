# Testing and known bugs

This file feeds the repo's GitHub issues. Each `###` entry under **Known bugs** becomes a Bug issue, and each one under **To test** a Testing issue. After adding entries, run `python3 scripts/sync_issues.py <path to this checkout>` from [ucucraft/.github](https://github.com/ucucraft/.github). It opens the missing issues and writes their numbers after the headings. When an issue is closed, remove its entry.

## Known bugs

No known bugs.

## To test

### Classes: scrolls, levels and XP · #2

**Kind:** Needs testing · **Environment:** scratch Paper 26.4 server, real client

- [ ] A class scroll assigns the class; `/skills class` shows class, level and XP; `/skills class remove` forgets it
- [ ] `/skills set`, `/skills addxp` and `/skills reload` as admin
- [ ] The action bar shares space with the Weather season line

### Warrior, Hunter and Thief · #3

**Kind:** Needs testing · **Environment:** real client; Countries for the Thief

- [ ] Warrior stances at level 3 (`/skills stance assault|guard`) and their damage, checked with `/skills damage on`
- [ ] Hunter aim in the action bar
- [ ] Thief stealth and the delay of the Countries intruder alert

### Blacksmith and modifiers · #4

**Kind:** Needs testing · **Environment:** with UcucraftItems

- [ ] The forge at the anvil with the hammer, following [docs/blacksmith.md](docs/blacksmith.md)
- [ ] Modifier tiers roll as described in [docs/modifiers.md](docs/modifiers.md), names and lore show the modifier

### Runesmith and the enchanting gate · #5

**Kind:** Needs testing

- [ ] Ordinary enchanting gives at most level I through every path (table, anvil, villagers, loot, fishing)
- [ ] Trim table upgrades and carved runes go past the gate, as in [docs/runesmith.md](docs/runesmith.md)
- [ ] `enchanting.enabled` and `runes.enabled` work independently
- [ ] Shimmer (with UcucraftItems) gives back templates as in [docs/runesmith.md](docs/runesmith.md#shimmer-reclaims-templates): one roll per carve, upgrade and table template; none from a rune-cursed item; the thrower sees how many came back
- [ ] A reclaimed template is refused by duplication; lapis Unbreaking I plus one table level gives one roll, not two

### Minigames · #6

**Kind:** Needs testing

- [ ] typing, clicking, rhythm and sequence through `/skills minigame <id>`
- [ ] The sequence game's title and the other prompts in the action bar
