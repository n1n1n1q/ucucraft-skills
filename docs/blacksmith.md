# Blacksmith

A level-one blacksmith can craft a reusable hammer with five iron ingots and two sticks. The top row is three ingots, the middle row is ingot–stick–ingot, and the bottom row has one stick in the center.

Hold a melee weapon, tool or piece of armor in the main hand and the hammer in the offhand. Sneak and right-click an anvil to apply a positive modifier immediately. Forge rolls use `smithing.levels` and fall back to tier one. Each item allows five rolls by default, including its first. A strike on an old debuffed item removes the debuff. Anyone can equip the finished gear. Bows and crossbows use the Hunter's fletching table.

[UcucraftItems](../../ucucraft-items/src/main/resources/config.yml) supplies the hammer and checks the live BlacksmithAccess service for crafting. The vanilla crafter cannot automate the recipe. [SmithingManager](../src/main/java/com/ucucraft/skills/smithing/SmithingManager.java) supplies eligibility and performs the forge operation. Ordinary gear crafting never starts a minigame.
