package dev.mrcatcraft.fate;

import net.minecraft.util.RandomSource;

public final class FateBalance {

    private FateBalance() {}

    public enum SourceType {CRAFTING, DUNGEON_STANDARD, ANCIENT_CITY, END_CITY, TRIAL_CHAMBERS, FISHING, MOB_EQUIPMENT}

    public record QuestRequirement(QuestType type, int target) { }

    public enum QuestType {HOSTILE_KILLS, BOSS_KILLS, BLOCKS_MINED, RANGED_HITS, BLOCKS_WALKED, SNEAK_BLOCKS, DAMAGE_TAKEN, UNDERWATER_TICKS}

    public static FateItemState rollInitialState(SourceType source, RandomSource random) {
        Rarity rarity = rollRarity(source, random);
        return new FateItemState(rarity, rollSubTier(source, rarity, random), 0);
    }

    private static Rarity rollRarity(SourceType source, RandomSource random) {
        return switch (source) {
            case CRAFTING -> {
                int r = random.nextInt(100);
                if (r < 70) yield Rarity.COMMON;
                if (r < 90) yield Rarity.UNCOMMON;
                yield Rarity.RARE;
            }
            case DUNGEON_STANDARD -> {
                int r = random.nextInt(100);
                if (r < 42) yield Rarity.COMMON;
                if (r < 69) yield Rarity.UNCOMMON;
                if (r < 86) yield Rarity.RARE;
                if (r < 96) yield Rarity.EPIC;
                yield Rarity.LEGENDARY;
            }
            case TRIAL_CHAMBERS -> {
                int r = random.nextInt(100);
                if (r < 20) yield Rarity.COMMON;
                if (r < 48) yield Rarity.UNCOMMON;
                if (r < 74) yield Rarity.RARE;
                if (r < 91) yield Rarity.EPIC;
                yield Rarity.LEGENDARY;
            }
            case END_CITY -> {
                int r = random.nextInt(100);
                if (r < 20) yield Rarity.UNCOMMON;
                if (r < 50) yield Rarity.RARE;
                if (r < 80) yield Rarity.EPIC;
                yield Rarity.LEGENDARY;
            }
            case ANCIENT_CITY -> {
                int r = random.nextInt(100);
                if (r < 15) yield Rarity.UNCOMMON;
                if (r < 40) yield Rarity.RARE;
                if (r < 73) yield Rarity.EPIC;
                yield Rarity.LEGENDARY;
            }
            case FISHING -> {
                int r = random.nextInt(100);
                if (r < 35) yield Rarity.COMMON;
                if (r < 67) yield Rarity.UNCOMMON;
                if (r < 86) yield Rarity.RARE;
                if (r < 96) yield Rarity.EPIC;
                yield Rarity.LEGENDARY;
            }
            case MOB_EQUIPMENT -> {
                int r = random.nextInt(100);
                if (r < 50) yield Rarity.COMMON;
                if (r < 75) yield Rarity.UNCOMMON;
                if (r < 90) yield Rarity.RARE;
                if (r < 97) yield Rarity.EPIC;
                yield Rarity.LEGENDARY;
            }
        };
    }

    private static SubTier rollSubTier(SourceType source, Rarity rarity, RandomSource random) {
        int r = random.nextInt(100);
        if (source == SourceType.ANCIENT_CITY || source == SourceType.END_CITY || source == SourceType.TRIAL_CHAMBERS) {
            if (r < 25) return SubTier.I;
            if (r < 55) return SubTier.II;
            if (r < 80) return SubTier.III;
            if (r < 94) return SubTier.IV;
            return SubTier.V;
        }
        if (r < 65) return SubTier.I;
        if (r < 87) return SubTier.II;
        if (r < 96) return SubTier.III;
        if (r < 99) return SubTier.IV;
        return SubTier.V;
    }

    public static QuestRequirement getQuestFor(WeaponToolCategory category, FateItemState state) {
        if (state.tier().isMax() || !category.isSupported()) {
            return null;
        }

        double mult = state.rarity().questMultiplier();

        if (state.tier() == SubTier.IV && state.rarity().id() >= Rarity.RARE.id() && !category.isArmor()) {
            return new QuestRequirement(QuestType.BOSS_KILLS, Math.min(8, Math.max(1, (int) Math.round(3.0 * (state.rarity().id() - 1)))));
        }

        return switch (category) {
            case BOOTS -> {
                int baseWalk = switch (state.tier()) {
                    case I -> 500;
                    case II -> 1200;
                    case III -> 2500;
                    case IV -> 4500;
                    case V -> 0;
                };
                yield new QuestRequirement(QuestType.BLOCKS_WALKED, Math.max(100, (int) Math.round(baseWalk * mult)));
            }
            case LEGGINGS -> {
                int baseSneak = switch (state.tier()) {
                    case I -> 200;
                    case II -> 500;
                    case III -> 1000;
                    case IV -> 1800;
                    case V -> 0;
                };
                yield new QuestRequirement(QuestType.SNEAK_BLOCKS, Math.max(50, (int) Math.round(baseSneak * mult)));
            }
            case CHESTPLATE -> {
                int baseDmg = switch (state.tier()) {
                    case I -> 150;
                    case II -> 350;
                    case III -> 700;
                    case IV -> 1200;
                    case V -> 0;
                };
                yield new QuestRequirement(QuestType.DAMAGE_TAKEN, Math.max(40, (int) Math.round(baseDmg * mult)));
            }
            case HELMET -> {
                int baseTicks = switch (state.tier()) {
                    case I -> 600;
                    case II -> 1400;
                    case III -> 2600;
                    case IV -> 4200;
                    case V -> 0;
                };
                yield new QuestRequirement(QuestType.UNDERWATER_TICKS, Math.max(200, (int) Math.round(baseTicks * mult)));
            }
            case PICKAXE, SHOVEL, HOE -> {
                int baseBlocks = switch (state.tier()) {
                    case I -> 250;
                    case II -> 600;
                    case III -> 1200;
                    case IV -> 2200;
                    case V -> 0;
                };
                yield new QuestRequirement(QuestType.BLOCKS_MINED, Math.max(50, (int) Math.round(baseBlocks * mult)));
            }
            case BOW, CROSSBOW -> {
                int baseHits = switch (state.tier()) {
                    case I -> 100;
                    case II -> 250;
                    case III -> 500;
                    case IV -> 900;
                    case V -> 0;
                };
                yield new QuestRequirement(QuestType.RANGED_HITS, Math.max(25, (int) Math.round(baseHits * mult)));
            }
            default -> {
                int baseKills = switch (state.tier()) {
                    case I -> 120;
                    case II -> 300;
                    case III -> 650;
                    case IV -> 1000;
                    case V -> 0;
                };
                yield new QuestRequirement(QuestType.HOSTILE_KILLS, Math.max(30, (int) Math.round(baseKills * mult)));
            }
        };
    }
}