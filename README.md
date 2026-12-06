# Aethelgard: Forged Fate

A Fabric mod for Minecraft 26.3 that replaces static gear stats with rarity tiers, sub-tier progression quests, slot-specific armor mechanics, uncapped anvil combining, and custom tooltip borders.

[![License](https://img.shields.io/badge/license-GPL--3.0-blue)](LICENSE)
[![Version](https://img.shields.io/badge/version-1.0.0-green)]()
[![Platform](https://img.shields.io/badge/platform-Fabric-lightgrey)]()

## What It Is

Forged Fate expands vanilla weapons, tools, and armor with an RPG-style progression system persisted directly on item stacks via Fabric Data Components (`FateComponents`). Instead of treating gear as static items after crafting or looting, eligible gear rolls a rarity (`Common` through `Legend`) and sub-tier (`I` through `V`) and advances through category-specific objectives.

Rather than inflating base armor points and turning late-game armor into invulnerability, each armor slot ties progression and bonuses to distinct movement and survival mechanics. High-tier items also receive animated rarity borders on tooltips, while the anvil removes enchantment level caps and the 39-level cost ceiling.

## Features

- **Rarity & Sub-Tier Progression:** Five rarities (`Common`, `Uncommon`, `Rare`, `Epic`, `Legend`) and five sub-tiers (`I`–`V`) stored persistently on eligible weapons, tools, and armor without custom packet sync logic.
- **Category-Specific Quests:** Melee weapons track hostile mob kills (and boss kills at higher tiers), ranged weapons track projectile hits, mining tools track mined blocks, and armor pieces track slot-specific actions.
- **Slot-Specific Armor Mechanics:**
    - **Boots:** Advance by walking distance and grant a walk speed bonus.
    - **Leggings:** Advance by sneaking distance and grant a sneak speed bonus.
    - **Chestplate:** Advances by damage taken and grants up to `+10.0` bonus max health (removed when unequipped and compatible with golden apple health buffs).
    - **Helmet:** Advances while underwater and increases underwater air supply.
- **Loot & World Integration:** Rolls initial rarity and sub-tier when generating structure chest loot (including Ancient Cities, End Cities, and Trial Chambers), equipping hostile mobs, or scanning player inventories.
- **Stat Breakdown & Animated Tooltip Border:** Displays rarity/sub-tier tags, active quest progress, sorted enchantments, and stat breakdowns with gray total values, paired with a client-side gradient tooltip border and smooth wave animation on `Epic` and `Legend` items.
- **Uncapped Anvil Combining:** Allows combining matching items or enchanted books to raise enchantment levels past standard limits and sets experience costs without the 39-level cap.

## Usage

Forged Fate operates automatically through gameplay and loot generation without adding chat commands:

- **Loot & Crafting:** Obtain supported weapons, tools, or armor from structure chests, hostile mobs, or inventories to roll a rarity and sub-tier.
- **Quest Progression:** Equip or use the item to complete its active objective (`Hostile mobs slain`, `Bosses defeated`, `Blocks mined`, `Ranged hits`, `Blocks walked`, `Sneaking distance`, `Damage taken`, or `Underwater time`) until reaching tier `V`.
- **Anvil Upgrades:** Combine compatible gear or enchanted books in an anvil to stack and upgrade enchantment levels without a level cap or 39-level cutoff.

## Configuration

Version `1.0.0` uses built-in code balance constants (`FateBalance` and `FateStatCalculator`) and does not ship an external config file yet. Key balance behavior includes:

- **Source Weighting:** Structure pools (`ancient_city`, `end_city`, `trial_chambers`, standard chests) and mob gear bias rarity and starting sub-tier rolls differently.
- **Chestplate Bonus Health Cap:** Capped at `10.0` health points (`MAX_CHESTPLATE_BONUS_HEALTH = 10.0`) regardless of higher rarity/tier scaling.
- **Tooltip Visuals:** Localized strings are defined under `assets/aethelgard_forged_fate/lang/` (`en_us.json` and `ru_ru.json`), while border gradients and `Epic`/`Legend` animations are controlled in `TooltipRenderMixin`.

## Compatibility

- Minecraft: `26.3`
- Platform: `Fabric` (Fabric Loom `1.19.7`)
- Java: `25`

Client-side tooltip rendering mixins (`ItemStackTooltipMixin` and `TooltipRenderMixin`) target Minecraft `26.3` rendering classes (`GuiGraphicsExtractor` and `TooltipRenderUtil`) and may conflict with other mods that heavily overhaul tooltip rendering or `AnvilMenu#createResult`.

## Technologies

- Language: `Java 25`
- Build System: `Gradle` with `Fabric Loom`
- Key Dependencies: `Fabric Loader`, `Fabric API`, `Sponge Mixin`

## License

This project is licensed under the [GNU General Public License v3.0](LICENSE).