package dev.mrcatcraft.mixin;

import dev.mrcatcraft.fate.FateBalance;
import dev.mrcatcraft.fate.FateLootHelper;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ResultSlot.class)
public abstract class CraftingResultSlotMixin {

    @Inject(method = "checkTakeAchievements", at = @At("HEAD"))
    private void forgedFate$rollCraftedItemState(ItemStack stack, CallbackInfo ci) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        FateLootHelper.applyIfEligible(stack, FateBalance.SourceType.CRAFTING, net.minecraft.util.RandomSource.create());
    }
}