# Thief (ЗЛОДІЙ)

A stealth/utility class. Its power is entirely ability-driven — no attribute passive — and unlocks
one ability per level. Grant it like any class: `/skills set thief [player]` or a `thief` scroll.

Code: [`classes/impl/ThiefClass.java`](../src/main/java/com/ucucraft/skills/classes/impl/ThiefClass.java)
and the [`thief`](../src/main/java/com/ucucraft/skills/thief/) package. All numbers live under
`thief:` in `config.yml`; all strings under `thief:` in `lang/*.yml`.

## Soft dependencies

Both are optional; the plugin runs without them (declared as `softdepend` in `plugin.yml`).

- **ucucraft-items** — provides the lockpick. Detected by its item-id PDC
  ([`Lockpick`](../src/main/java/com/ucucraft/skills/thief/Lockpick.java)), no compile-time link.
- **Countries** — its [public API](../../ucucraft-countries/src/main/java/com/ucucraft/countries/api)
  is compiled against (the sibling Countries build, `compileOnly`) and resolved at runtime through
  [`CountriesHook`](../src/main/java/com/ucucraft/skills/thief/CountriesHook.java). When absent, the
  members-in-chunk rule is simply skipped.

## Level abilities

| Level | Ability |
|---|---|
| 1 | Sneak to land safely from up to six blocks. |
| 2 | A sneaking attack from behind deals 10% extra damage. |
| 3 | Sneak and swap hands for a smoke screen with a 60-second cooldown. It provides two seconds of invisibility and a short burst of Speed I. |

**Intrusion stealth (with Countries).** Stepping onto another country's land normally sends its
citizens an anonymous "someone is intruding" alert. A Thief delays it by
`thief.stealth.delay-seconds-per-level` (3) seconds per level, up to `max-delay-seconds` (60).
From `silent-level` (5) entry sets off no alert at all; breaking, placing or opening something
still does, and a breach charge always does. [`ThiefStealth`](../src/main/java/com/ucucraft/skills/thief/ThiefStealth.java)
registers this with Countries' `IntrusionStealth` service, and stacks with the Shadows path's delay.

Lockpicking and pickpocketing each have an opt-in `enabled` switch under `thief.lockpick` and `thief.pickpocket`. Enabling them adds container entry at level 1 and player inventory theft at level 3.

## Notes

- Lockpicking runs whatever minigame id is set in `thief.lockpick.minigame` (default `sequence-memory`);
  it reuses the existing minigame framework, so the loud-sound risk is layered on top separately.
- The members-in-chunk rule counts online members of the **owning** country standing in the chest's
  chunk. Wilderness or an empty claim counts as zero (no target); a missing Countries plugin skips the
  check entirely.
- `/skills reload` re-reads config and language live.
