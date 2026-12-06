package dev.mrcatcraft.fate;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class FateProgressService {

    private FateProgressService() {}

    public static boolean isBoss(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        EntityType<?> type = entity.getType();
        return type == EntityTypes.ENDER_DRAGON || type == EntityTypes.WITHER || type == EntityTypes.WARDEN || type == EntityTypes.ELDER_GUARDIAN;
    }

    public static void recordKill(Player attacker, LivingEntity target) {
        if (attacker == null || target == null) {
            return;
        }
        ItemStack stack = attacker.getMainHandItem();
        if (stack.isEmpty()) {
            return;
        }
        WeaponToolCategory category = WeaponToolCategory.classify(stack);
        if (!category.isSupported()) {
            return;
        }

        if (isBoss(target)) {
            recordProgress(stack, category, FateBalance.QuestType.BOSS_KILLS, 1);
        }
        if (target instanceof Enemy || isBoss(target)) {
            recordProgress(stack, category, FateBalance.QuestType.HOSTILE_KILLS, 1);
        }
    }

    public static void recordProgress(ItemStack stack, WeaponToolCategory category, FateBalance.QuestType questType, int delta) {
        if (stack == null || stack.isEmpty() || delta <= 0 || category == null || !category.isSupported()) {
            return;
        }

        FateItemState state = stack.get(FateComponents.ITEM_STATE);
        if (state == null || state.tier().isMax()) {
            return;
        }

        FateBalance.QuestRequirement req = FateBalance.getQuestFor(category, state);
        if (req == null || req.type() != questType) {
            return;
        }

        long nextProgressLong = (long) state.progress() + delta;
        int target = req.target();
        SubTier currentTier = state.tier();
        Rarity currentRarity = state.rarity();

        while (nextProgressLong >= target && !currentTier.isMax()) {
            nextProgressLong -= target;
            SubTier nextTier = currentTier.next();
            if (nextTier == null) {
                nextProgressLong = 0;
                break;
            }
            currentTier = nextTier;
            FateItemState shifted = new FateItemState(currentRarity, currentTier, 0);
            FateBalance.QuestRequirement nextReq = FateBalance.getQuestFor(category, shifted);
            if (nextReq == null || currentTier.isMax()) {
                nextProgressLong = 0;
                break;
            }
            target = nextReq.target();
        }

        stack.set(FateComponents.ITEM_STATE, new FateItemState(currentRarity, currentTier, currentTier.isMax() ? 0 : (int) Math.max(0L, nextProgressLong)));
    }
}