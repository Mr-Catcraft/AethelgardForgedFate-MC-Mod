package dev.mrcatcraft.mixin;

import dev.mrcatcraft.fate.FateProgressService;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class ServerPlayerCombatMixin {

    @Inject(method = "die", at = @At("HEAD"))
    private void forgedFate$onEntityDie(DamageSource source, CallbackInfo ci) {
        LivingEntity victim = (LivingEntity) (Object) this;
        if (victim.level().isClientSide() || source == null) {
            return;
        }
        if (source.getEntity() instanceof Player player) {
            FateProgressService.recordKill(player, victim);
        }
    }
}