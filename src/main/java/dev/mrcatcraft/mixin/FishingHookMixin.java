package dev.mrcatcraft.mixin;

import dev.mrcatcraft.fate.FateBalance;
import dev.mrcatcraft.fate.FateLootHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FishingHook.class)
public abstract class FishingHookMixin {

    @Inject(method = "retrieve", at = @At("RETURN"))
    private void forgedFate$rollFishingLoot(ItemStack rodStack, CallbackInfoReturnable<Integer> cir) {
        FishingHook hook = (FishingHook) (Object) this;
        Player owner = hook.getPlayerOwner();
        if (owner == null || owner.level().isClientSide()) {
            return;
        }
        for (var itemEntity : hook.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, hook.getBoundingBox().inflate(2.5), itemEntity -> itemEntity.tickCount <= 2)) {
            FateLootHelper.applyIfEligible(itemEntity.getItem(), FateBalance.SourceType.FISHING, owner.getRandom());
        }
    }
}