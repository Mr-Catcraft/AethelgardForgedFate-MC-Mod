package dev.mrcatcraft.mixin;

import dev.mrcatcraft.fate.FateBalance;
import dev.mrcatcraft.fate.FateComponents;
import dev.mrcatcraft.fate.FateItemState;
import dev.mrcatcraft.fate.FateProgressService;
import dev.mrcatcraft.fate.FateStatCalculator;
import dev.mrcatcraft.fate.WeaponToolCategory;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityEquipmentMixin {

    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true, name = "damage")
    private float forgedFate$applyFateDamageBonus(float amount, ServerLevel level, DamageSource source) {
        if (source == null || !(source.getEntity() instanceof LivingEntity attacker)) {
            return amount;
        }

        ItemStack stack = attacker.getMainHandItem();
        if (!WeaponToolCategory.classify(stack).isSupported()) {
            return amount;
        }

        FateItemState state = stack.get(FateComponents.ITEM_STATE);
        if (state == null) {
            return amount;
        }

        FateStatCalculator.StatBreakdown breakdown = FateStatCalculator.calculateAttackDamage(stack, state);
        double extra = Math.max(0.0, breakdown.fateBonus() + breakdown.enchantBonus());

        if (!(attacker instanceof net.minecraft.world.entity.player.Player)) {
            extra *= 0.45;
        }
        return amount + (float) extra;
    }

    @Inject(method = "hurtServer", at = @At("RETURN"))
    private void forgedFate$recordChestplateDamage(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() || amount <= 0.0f) {
            return;
        }
        LivingEntity victim = (LivingEntity) (Object) this;
        ItemStack chest = victim.getItemBySlot(EquipmentSlot.CHEST);
        if (WeaponToolCategory.classify(chest) != WeaponToolCategory.CHESTPLATE) {
            return;
        }
        FateProgressService.recordProgress(chest, WeaponToolCategory.CHESTPLATE, FateBalance.QuestType.DAMAGE_TAKEN, Math.max(1, Math.round(amount)));
    }
}