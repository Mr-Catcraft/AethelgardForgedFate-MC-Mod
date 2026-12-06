package dev.mrcatcraft.fate;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class FateArmorEffectsService {

    private static final Identifier BOOTS_SPEED_ID = Identifier.fromNamespaceAndPath("aethelgard_forged_fate", "boots_walk_speed");
    private static final Identifier LEGGINGS_SNEAK_ID = Identifier.fromNamespaceAndPath("aethelgard_forged_fate", "leggings_sneak_speed");
    private static final Identifier CHEST_HEALTH_ID = Identifier.fromNamespaceAndPath("aethelgard_forged_fate", "chestplate_bonus_health");

    private static final Map<UUID, Vec3> LAST_POS = new HashMap<>();
    private static final Map<UUID, Double> WALK_ACCUMULATOR = new HashMap<>();
    private static final Map<UUID, Double> SNEAK_ACCUMULATOR = new HashMap<>();

    private FateArmorEffectsService() {}

    public static void tickPlayerArmor(ServerPlayer player) {
        if (player == null) {
            return;
        }

        UUID id = player.getUUID();
        Vec3 currentPos = player.position();
        Vec3 prevPos = LAST_POS.put(id, currentPos);
        double horizontalDist = 0.0;
        if (prevPos != null && prevPos.distanceToSqr(currentPos) < 25.0) {
            double dx = currentPos.x - prevPos.x;
            double dz = currentPos.z - prevPos.z;
            horizontalDist = Math.sqrt(dx * dx + dz * dz);
        }

        applyWalkSpeed(player, id, player.getItemBySlot(EquipmentSlot.FEET), horizontalDist);
        applySneakSpeed(player, id, player.getItemBySlot(EquipmentSlot.LEGS), horizontalDist, player.isShiftKeyDown());
        applyChestplateBonusHealth(player, player.getItemBySlot(EquipmentSlot.CHEST));
        applyHelmetAirAndProgress(player, player.getItemBySlot(EquipmentSlot.HEAD));
    }

    private static void applyWalkSpeed(ServerPlayer player, UUID id, ItemStack boots, double horizontalDist) {
        AttributeInstance attr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (attr == null) {
            return;
        }
        attr.removeModifier(BOOTS_SPEED_ID);

        if (WeaponToolCategory.classify(boots) == WeaponToolCategory.BOOTS) {
            FateItemState state = boots.get(FateComponents.ITEM_STATE);
            if (state != null) {
                double ratio = FateStatCalculator.calculateWalkSpeedPercent(state).fateBonus() / 100.0;
                if (ratio > 0.0) {
                    attr.addTransientModifier(new AttributeModifier(BOOTS_SPEED_ID, ratio, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
                if (!state.tier().isMax() && horizontalDist > 0.0) {
                    double acc = WALK_ACCUMULATOR.getOrDefault(id, 0.0) + horizontalDist;
                    int wholeBlocks = (int) Math.floor(acc);
                    if (wholeBlocks > 0) {
                        acc -= wholeBlocks;
                        FateProgressService.recordProgress(boots, WeaponToolCategory.BOOTS, FateBalance.QuestType.BLOCKS_WALKED, wholeBlocks);
                    }
                    WALK_ACCUMULATOR.put(id, acc);
                }
            }
        } else {
            WALK_ACCUMULATOR.remove(id);
        }
    }

    private static void applySneakSpeed(ServerPlayer player, UUID id, ItemStack leggings, double horizontalDist, boolean sneaking) {
        AttributeInstance attr = player.getAttribute(Attributes.SNEAKING_SPEED);
        if (attr != null) {
            attr.removeModifier(LEGGINGS_SNEAK_ID);
        }

        if (WeaponToolCategory.classify(leggings) == WeaponToolCategory.LEGGINGS) {
            FateItemState state = leggings.get(FateComponents.ITEM_STATE);
            if (state != null) {
                if (attr != null) {
                    double ratio = FateStatCalculator.calculateSneakSpeedPercent(state).fateBonus() / 100.0;
                    if (ratio > 0.0) {
                        attr.addTransientModifier(new AttributeModifier(LEGGINGS_SNEAK_ID, ratio, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
                    }
                }
                if (!state.tier().isMax() && sneaking && horizontalDist > 0.0) {
                    double acc = SNEAK_ACCUMULATOR.getOrDefault(id, 0.0) + horizontalDist;
                    int wholeBlocks = (int) Math.floor(acc);
                    if (wholeBlocks > 0) {
                        acc -= wholeBlocks;
                        FateProgressService.recordProgress(leggings, WeaponToolCategory.LEGGINGS, FateBalance.QuestType.SNEAK_BLOCKS, wholeBlocks);
                    }
                    SNEAK_ACCUMULATOR.put(id, acc);
                }
            }
        } else {
            SNEAK_ACCUMULATOR.remove(id);
        }
    }

    private static void applyChestplateBonusHealth(ServerPlayer player, ItemStack chestplate) {
        AttributeInstance maxHealthAttr = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealthAttr == null) {
            return;
        }
        maxHealthAttr.removeModifier(CHEST_HEALTH_ID);

        if (WeaponToolCategory.classify(chestplate) == WeaponToolCategory.CHESTPLATE) {
            FateItemState state = chestplate.get(FateComponents.ITEM_STATE);
            if (state != null) {
                double bonusHp = Math.min(FateStatCalculator.MAX_CHESTPLATE_BONUS_HEALTH, FateStatCalculator.calculateChestplateBonusHealth(state).fateBonus());
                if (bonusHp > 0.0) {
                    maxHealthAttr.addTransientModifier(new AttributeModifier(CHEST_HEALTH_ID, bonusHp, AttributeModifier.Operation.ADD_VALUE));
                    if (player.getHealth() > player.getMaxHealth()) {
                        player.setHealth(player.getMaxHealth());
                    }
                }
            }
        } else if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void applyHelmetAirAndProgress(ServerPlayer player, ItemStack helmet) {
        if (WeaponToolCategory.classify(helmet) != WeaponToolCategory.HELMET) {
            return;
        }
        FateItemState state = helmet.get(FateComponents.ITEM_STATE);
        if (state == null) {
            return;
        }
        if (player.isUnderWater()) {
            FateStatCalculator.StatBreakdown airBreakdown = FateStatCalculator.calculateHelmetAirBonusSeconds(state);
            int maxAirTicks = (int) Math.round(airBreakdown.total() * 20.0);
            if (player.getAirSupply() > maxAirTicks) {
                player.setAirSupply(maxAirTicks);
            } else if (airBreakdown.fateBonus() > 0.0 && player.tickCount % 20 == 0 && player.getAirSupply() < player.getMaxAirSupply()) {
                player.setAirSupply(Math.min(maxAirTicks, player.getAirSupply() + 10));
            }
            FateProgressService.recordProgress(helmet, WeaponToolCategory.HELMET, FateBalance.QuestType.UNDERWATER_TICKS, 1);
        }
    }
}