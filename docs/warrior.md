# Warrior

Levels 1 and 2 give a charged-hit bonus against hostile mobs. At Warrior level 3, choose one of two stances with `/skills stance assault` or `/skills stance guard`. Use `/skills stance` to check the current choice.

| Stance | Effect |
|---|---|
| Assault (default) | Fully charged, direct sword and axe hits against hostile mobs deal 2.5% extra damage per Warrior level, up to 10%. |
| Guard | With a shield in the offhand, direct melee hits from hostile mobs deal 5% less damage. |

Only the selected perk applies from level 3 onward. Switching has a ten-second cooldown. The choice and cooldown persist through reconnects and server restarts. Removing or reassigning the class resets both. PvP, sweep attacks and projectiles use their normal damage.

The percentages and switch cooldown are configurable under `warrior` in [config.yml](../src/main/resources/config.yml).
