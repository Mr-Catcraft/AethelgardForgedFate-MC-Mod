package dev.mrcatcraft.fate;

import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

public final class FateLootHelper {

    private FateLootHelper() {
    }

    public static ItemStack applyIfEligible(ItemStack stack, FateBalance.SourceType source, RandomSource random) {
        if (stack == null || stack.isEmpty()) {
            return stack;
        }
        if (!WeaponToolCategory.classify(stack).isSupported()) {
            return stack;
        }
        if (stack.has(FateComponents.ITEM_STATE)) {
            return stack;
        }
        stack.set(FateComponents.ITEM_STATE, FateBalance.rollInitialState(source, random));
        return stack;
    }

    public static FateBalance.SourceType resolveLootSource(Identifier lootTableId) {
        if (lootTableId == null) {
            return FateBalance.SourceType.DUNGEON_STANDARD;
        }
        if (lootTableId.getPath().contains("ancient_city")) {
            return FateBalance.SourceType.ANCIENT_CITY;
        }
        if (lootTableId.getPath().contains("end_city")) {
            return FateBalance.SourceType.END_CITY;
        }
        if (lootTableId.getPath().contains("trial_chambers")) {
            return FateBalance.SourceType.TRIAL_CHAMBERS;
        }
        if (lootTableId.getPath().contains("fishing")) {
            return FateBalance.SourceType.FISHING;
        }
        return FateBalance.SourceType.DUNGEON_STANDARD;
    }
}