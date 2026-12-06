package dev.mrcatcraft.fate;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import java.util.concurrent.atomic.AtomicReference;

public final class FateStatCalculator {

    public static final double MAX_CHESTPLATE_BONUS_HEALTH = 10.0;

    public record StatBreakdown(double base, double fateBonus, double enchantBonus) {
        public double total() {
            return base + fateBonus + enchantBonus;
        }
    }

    private FateStatCalculator() {}

    public static StatBreakdown calculateAttackDamage(ItemStack stack, FateItemState state) {
        return new StatBreakdown(extractBaseAttackDamage(stack), state == null ? 0.0 : state.rarity().flatDamageBonus() + state.tier().flatDamageBonus(), extractEnchantAttackBonus(stack, state));
    }

    public static StatBreakdown calculateAttackSpeed(ItemStack stack, FateItemState state) {
        double base = extractBaseAttackSpeed(stack);
        return new StatBreakdown(base, state == null ? 0.0 : base * (state.rarity().speedBonusRatio() * 0.5 + state.tier().speedBonusRatio() * 0.5), 0.0);
    }

    public static StatBreakdown calculateMiningSpeedFactor(ItemStack stack, FateItemState state) {
        return new StatBreakdown(1.0, state == null ? 0.0 : state.rarity().speedBonusRatio() + state.tier().speedBonusRatio(), extractEnchantMiningBonus(stack));
    }

    public static StatBreakdown calculateWalkSpeedPercent(FateItemState state) {
        return new StatBreakdown(100.0, state == null ? 0.0 : (state.rarity().id() * 2.0) + (state.tier().level() * 1.2), 0.0);
    }

    public static StatBreakdown calculateSneakSpeedPercent(FateItemState state) {
        return new StatBreakdown(100.0, state == null ? 0.0 : (state.rarity().id() * 4.0) + (state.tier().level() * 2.5), 0.0);
    }

    public static StatBreakdown calculateChestplateBonusHealth(FateItemState state) {
        if (state == null) {
            return new StatBreakdown(0.0, 0.0, 0.0);
        }
        return new StatBreakdown(0.0, Math.min(MAX_CHESTPLATE_BONUS_HEALTH, (state.rarity().id() * 1.5) + (state.tier().level() * 0.6)), 0.0);
    }

    public static StatBreakdown calculateHelmetAirBonusSeconds(FateItemState state) {
        if (state == null) {
            return new StatBreakdown(15.0, 0.0, 0.0);
        }
        return new StatBreakdown(15.0, (state.rarity().id() * 2.5) + (state.tier().level() * 1.5), 0.0);
    }

    private static double extractBaseAttackDamage(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 1.0;
        }
        ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        AtomicReference<Double> weaponBonus = new AtomicReference<>(0.0);

        modifiers.forEach(EquipmentSlotGroup.bySlot(EquipmentSlot.MAINHAND), (attribute, modifier, display) -> {
            if (attribute.is(Attributes.ATTACK_DAMAGE) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                weaponBonus.updateAndGet(v -> v + modifier.amount());
            }
        });

        double totalBase = 1.0 + weaponBonus.get();
        if (totalBase > 1.0) {
            return totalBase;
        }

        return switch (WeaponToolCategory.classify(stack)) {
            case SWORD -> 7.0;
            case AXE -> 9.0;
            case MACE, BOW, CROSSBOW -> 6.0;
            case TRIDENT, SPEAR -> 8.0;
            case PICKAXE, SHOVEL, HOE -> 3.0;
            default -> 1.0;
        };
    }

    private static double extractBaseAttackSpeed(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 4.0;
        }
        ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        AtomicReference<Double> speedBonus = new AtomicReference<>(0.0);

        modifiers.forEach(EquipmentSlotGroup.bySlot(EquipmentSlot.MAINHAND), (attribute, modifier, display) -> {
            if (attribute.is(Attributes.ATTACK_SPEED) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                speedBonus.updateAndGet(v -> v + modifier.amount());
            }
        });

        double baseSpeed = 4.0 + speedBonus.get();
        if (baseSpeed > 0.2) {
            return Math.max(0.2, baseSpeed);
        }

        return switch (WeaponToolCategory.classify(stack)) {
            case SWORD -> 1.6;
            case AXE, SHOVEL, BOW, CROSSBOW -> 1.0;
            case MACE -> 0.6;
            case TRIDENT, SPEAR -> 1.1;
            case PICKAXE -> 1.2;
            default -> 4.0;
        };
    }

    private static double extractEnchantAttackBonus(ItemStack stack, FateItemState state) {
        if (stack == null || stack.isEmpty()) {
            return 0.0;
        }
        ItemEnchantments enchants = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        double bonus = 0.0;
        double scale = state == null ? 1.0 : (1.0 + state.tier().level() * 0.03);

        for (var entry : enchants.entrySet()) {
            int level = entry.getIntValue();
            String path = entry.getKey().unwrapKey().map(k -> k.identifier().getPath()).orElse("");

            if (path.contains("sharpness")) {
                bonus += (0.5 * level + 0.5) * scale;
            } else if (path.contains("power")) {
                bonus += (level * 1.25) * scale;
            } else if (path.contains("impaling")) {
                bonus += (level * 1.5) * scale;
            }
        }
        return bonus;
    }

    private static double extractEnchantMiningBonus(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0.0;
        }
        ItemEnchantments enchants = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        double bonus = 0.0;
        for (var entry : enchants.entrySet()) {
            String path = entry.getKey().unwrapKey().map(k -> k.identifier().getPath()).orElse("");
            if (path.contains("efficiency")) {
                int lvl = entry.getIntValue();
                bonus += lvl * lvl + 1.0;
            }
        }
        return bonus;
    }
}