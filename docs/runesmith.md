# Runesmith (РУНАР)

The ordinary table can give several compatible enchantments on one item. Each tops out at level I, including for Runesmiths and operators. Mending, Silk Touch and Infinity are rune-only. Runesmiths carve an enchantment 2, 2, 1, 1 or 0 levels below its vanilla maximum for the five material tiers (`runes.levels-below-max`): Sharpness III/III/IV/IV/V, Protection II/II/III/III/IV. A partial success grants one level less. No path passes the vanilla maximum, and every path follows vanilla compatibility: the enchantment must suit the item and must not conflict with the enchantments already on it. Anyone can use finished runed gear.

Every vanilla enchantment except the curses has a template. Enchantments that go to IV or V, plus the three rune-only ones, use the 18 vanilla trim patterns so they can be carved. The rest use paper patterns at the trim table. [Every template and where it drops](enchantment-sources.md)

`enchanting.enabled` controls the ordinary enchantment gate. `enchanting.overrides` sets individual caps and `enchanting.banned` also limits carving and transfer. Everyone can still apply a purely cosmetic armor trim using a normal result-slot click.

A Runesmith of any level can use trim templates at an enchanting table for compatible enchantments up to III or the vanilla maximum, whichever is lower, subject to individual overrides. A plain sword can combine Spire (Sharpness) and Wild (Fire Aspect). [Controls and costs](../../ucucraft-map/PROGRESSION.md#building-a-sword-with-trims)

## Carving

A runesmith shift-clicking the result slot at a smithing table with a registered pattern + a mapped material + an
eligible item runs a **minigame** (`runes.minigame.id`, default `sequence`, i.e. the sequence-memory
game) — the runesmith's forge:

- **lose the minigame** → the material is consumed and the item takes a vanilla **curse** (Binding or
  Vanishing, `runes.curse.enchantments`), strippable only by a level-3 runesmith
- **win the minigame** → rolls `runes.levels.<class level>` (`base-chance + hit-bonus * hitRatio`,
  same shape as `smithing.levels`): success grants the material's full level, a miss on that roll
  still succeeds but **one level lower** (a partial)

Before anything is consumed, the carve is refused if vanilla would refuse the enchantment: wrong item
type, or a conflict with an enchantment already on the item (Sharpness with Smite, Protection with
Fire Protection, Silk Touch with Fortune, Mending with Infinity, Riptide with Loyalty, and so on).
Transfer checks the target the same way. A carve never lowers an enchantment level the item already
has.

A normal click applies a cosmetic trim, including for runesmiths.

Weapons/tools/bows (level 2+) never reach the smithing table at all — vanilla's trim slot only
accepts armour — so they run the same forge through a sneak-right-click instead (weapon in main
hand, template in off hand, material drawn from anywhere in the inventory). See the level table.

## Level abilities

| Level | Ability |
|---|---|
| 1 | **Carving** — tier 1–2 runes on **armour**, at a vanilla smithing table (template + material + armour piece, shift-click the result). **Read the rune** — plain right-click any runed item to see its rune, modifier, upgrade count and remaining rerolls; regular players (and non-runed items) see only the vanilla tooltip. |
| 2 | **Weapons, tools and bows** (`runes.non-armor`, rendered as lore only — vanilla trims are armour-only, and vanilla's smithing table *only* accepts armour in that slot, so this doesn't go through the table at all: sneak-right-click with the weapon/tool/bow in the main hand and the template in the off hand; the material is drawn from wherever it is in your inventory). Tier 3. **Template duplication** (sneak-right-click a single template alone) at `runes.duplication.cost` plus a trim material — see below. |
| 3 | **Upgrade** — re-carve the same pattern with a better material, keeping the rune, up to `runes.max-upgrades`. **Transfer** a rune (sneak-right-click the source, target in off hand). **Strip curse** (sneak-right-click a cursed item). Tier 4. |
| 4 | Tier 5 and every `min-class-level: 4` rune — Mending, Silk Touch, Infinity sit here. **Resonance** (passive): `runes.resonance.chance` for a held/worn runed item to act one level higher. |

### Template duplication has a budget

Duplication isn't free copying: it also spends a trim material (drawn from anywhere in the
inventory, same as a non-armor carve) on top of the flat `runes.duplication.cost`, and only works
on a single template (`amount == 1` — split the stack first). The **first** time a given template
is duplicated, that material's tier picks a copy budget from `runes.duplication.max-copies`
(higher tier = more copies) and stamps it on that exact item's PDC; every later duplication of the
same template spends the same budget down by one regardless of what material is used then, and the
template is refused once its budget hits 0. The freshly-made copy is flagged and can never itself
be duplicated — no chains, so the budget is the only lever, not "copy the copy."

### Resonance's scope

Resonance is a genuine mechanic, not just a sound cue, but it's scoped to what Bukkit's public API
can actually pre-compute rather than a full NMS-accurate "every enchant acts one level higher":
Fortune's drops are recomputed with the bumped level, Sharpness/Smite/Bane-family melee damage gets
the vanilla per-level flat bonus (+0.5), Protection gets an extra ~4% reduction, and Mending (which
has no vanilla levels to bump) has its repair amount scaled by `runes.resonance.mend-bonus` instead.
Every proc still plays its sound and a trim-coloured particle even for runes outside that set, so the
passive is never silently inert — it just doesn't mechanically double-dip for enchant families Bukkit
gives no pre-effect hook for.

## Shimmer reclaims templates

UcucraftItems' shimmer takes thrown gear apart. Skills hears it (`ShimmerDissolveEvent`) and gives back
some of the templates the item consumed:

| Spent on the item | Rolls |
|---|---|
| Carved rune | 1, plus 1 per upgrade |
| Trim-table levels | 1 per template the table consumed for that enchantment |
| Cosmetic trim (no rune) | 1 |
| Rune-curse on the item | none: the curse eats them all |

Each roll succeeds at `runes.shimmer.template-chance` (40%), plus
`runesmith-bonus-per-level` (5%) per Runesmith level of the player who threw the item, capped at
`max-chance` (60%). Wear then scales half the chance (`durability-weight` 0.5), so a worn-out item
rolls at half odds. Materials, XP and lapis levels never come back.

Each template that comes back is flagged as a copy, the same flag duplication sets, so it can't be
duplicated. Shimmer can't reset a duplication budget. The table counts the templates it consumes on
the item (`table_spent`), so an ordinary level I from lapis never earns a roll. Gear trimmed before
the count existed rolls once per earned level, minus one.

Balance: at 40% a template lasts 1.67 uses on average, at a level-4 Runesmith's 60% 2.5 uses. A
template stays scarce and keeps its trade value. Recycling never pays for itself: the item comes apart
at its durability, the material and XP are gone, and the copy can't be duplicated.

Anything shimmer leaves whole (gear without a recipe) loses its rune and table records along with its
enchantments, and keeps a rune-curse.

## Notes

- The ordinary cap applies to table rolls, anvils, villager offers, loot, fishing, mob drops and grindstone results. Existing ordinary gear and books are capped on login and when they enter a player's inventory. An item's recorded trim and carved rune levels survive transfer. [EnchantmentGate](../src/main/java/com/ucucraft/skills/runes/EnchantmentGate.java)
- The rune lives in the item's PDC; the trim and the applied `Enchantment` are rendered from it, so
  an anvil can never quietly change the real level — see
  [`RuneService`](../src/main/java/com/ucucraft/skills/runes/RuneService.java).
- Every rune maps to a **vanilla** enchantment — no custom registrations, so nothing else on the
  server needs to know runes exist.
- A carving records its enchantment on the item (`rune_enchantment`). Remapping a pattern changes
  future carvings only. Items carved before 0.10 resolve through `runes.legacy-enchantments`.
- Accessibility: the carve minigame is visual, so it needs no compensation; the resonance proc has a
  sound, so `classes.runesmith.visual-cue-level` must stay > 0 (see [CLAUDE.md](../CLAUDE.md)).

## Reload

`/skills reload` re-reads config, language and `runes/`; the gate and rune definitions update live.
Already carved items keep the enchantment they were carved with.
