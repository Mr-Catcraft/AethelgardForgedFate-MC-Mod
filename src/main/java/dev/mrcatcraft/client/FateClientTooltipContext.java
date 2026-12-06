package dev.mrcatcraft.client;

import net.minecraft.world.item.ItemStack;

public final class FateClientTooltipContext {

    private static final ThreadLocal<ItemStack> ACTIVE_STACK = new ThreadLocal<>();

    private FateClientTooltipContext() {}

    public static void setActiveStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            ACTIVE_STACK.remove();
        } else {
            ACTIVE_STACK.set(stack);
        }
    }

    public static ItemStack getActiveStack() {
        return ACTIVE_STACK.get();
    }

    public static void clear() {
        ACTIVE_STACK.remove();
    }
}