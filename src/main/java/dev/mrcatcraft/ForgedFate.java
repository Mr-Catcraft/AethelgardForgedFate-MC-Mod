package dev.mrcatcraft;

import com.mojang.serialization.MapCodec;
import dev.mrcatcraft.fate.FateArmorEffectsService;
import dev.mrcatcraft.fate.FateBalance;
import dev.mrcatcraft.fate.FateComponents;
import dev.mrcatcraft.fate.FateLootHelper;
import dev.mrcatcraft.fate.FateProgressService;
import dev.mrcatcraft.fate.WeaponToolCategory;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ForgedFate implements ModInitializer {

    private static final RandomSource SHARED_RANDOM = RandomSource.create();
    private static final Map<UUID, Integer> LAST_HURT_TIME = new HashMap<>();

    private record FateRollLootFunction(FateBalance.SourceType sourceType) implements LootItemFunction {
        private static final MapCodec<FateRollLootFunction> CODEC = MapCodec.unit(() -> new FateRollLootFunction(FateBalance.SourceType.DUNGEON_STANDARD));

        @Override
        public ItemStack apply(ItemStack stack, LootContext context) {
            return FateLootHelper.applyIfEligible(stack, sourceType, context != null ? context.getRandom() : SHARED_RANDOM);
        }

        @Override
        public MapCodec<? extends LootItemFunction> codec() {
            return CODEC;
        }
    }

    @Override
    public void onInitialize() {
        FateProgressService.isBoss(null);
        FateComponents.init();

        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (level.isClientSide()) {
                return;
            }
            ItemStack mainHand = player.getMainHandItem();
            WeaponToolCategory category = WeaponToolCategory.classify(mainHand);
            if (!category.isMiningTool()) {
                return;
            }
            FateProgressService.recordProgress(mainHand, category, FateBalance.QuestType.BLOCKS_MINED, 1);
        });

        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            String path = key.identifier().getPath();
            if (!path.startsWith("chests/") || path.contains("ancient_city") || path.contains("end_city") || path.contains("trial_chambers")) {
                return;
            }

            LootItemFunction rollFunction = new FateRollLootFunction(FateLootHelper.resolveLootSource(key.identifier()));
            tableBuilder.modifyPools(poolBuilder -> poolBuilder.apply(rollFunction));
        });

        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (!(entity instanceof LivingEntity living) || !(entity instanceof Enemy)) {
                return;
            }
            ItemStack mainHand = living.getItemBySlot(EquipmentSlot.MAINHAND);
            if (mainHand.isEmpty() || mainHand.has(FateComponents.ITEM_STATE)) {
                return;
            }
            WeaponToolCategory category = WeaponToolCategory.classify(mainHand);
            if (!category.isSupported()) {
                return;
            }
            if (living.getRandom().nextFloat() < 0.25f) {
                FateLootHelper.applyIfEligible(mainHand, FateBalance.SourceType.MOB_EQUIPMENT, living.getRandom());
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var player : server.getPlayerList().getPlayers()) {
                FateArmorEffectsService.tickPlayerArmor(player);
                tickRangedHitTracking(player);

                if (server.getTickCount() % 20 == 0) {
                    for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                        FateLootHelper.applyIfEligible(player.getInventory().getItem(i), FateBalance.SourceType.DUNGEON_STANDARD, player.getRandom());
                    }
                }
            }
        });
    }

    private static void tickRangedHitTracking(ServerPlayer player) {
        if (player == null || !(player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return;
        }
        ItemStack rangedStack = findRangedWeapon(player);
        if (rangedStack.isEmpty()) {
            return;
        }
        WeaponToolCategory category = WeaponToolCategory.classify(rangedStack);
        if (!category.isRangedWeapon()) {
            return;
        }

        for (var entity : serverLevel.getAllEntities()) {
            if (!(entity instanceof LivingEntity target) || target == player || !target.isAlive()) {
                continue;
            }
            if (target.hurtTime > 0 && target.getLastDamageSource() != null) {
                var src = target.getLastDamageSource();
                if (src.getEntity() == player && src.getDirectEntity() instanceof Projectile) {
                    int stamp = (target.tickCount << 8) | (target.hurtTime & 0xFF);
                    Integer prev = LAST_HURT_TIME.put(target.getUUID(), stamp);
                    if (prev == null || prev != stamp) {
                        FateProgressService.recordProgress(rangedStack, category, FateBalance.QuestType.RANGED_HITS, 1);
                    }
                }
            }
        }
    }

    private static ItemStack findRangedWeapon(ServerPlayer player) {
        ItemStack main = player.getMainHandItem();
        if (WeaponToolCategory.classify(main).isRangedWeapon()) {
            return main;
        }
        ItemStack off = player.getOffhandItem();
        if (WeaponToolCategory.classify(off).isRangedWeapon()) {
            return off;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack candidate = player.getInventory().getItem(i);
            if (WeaponToolCategory.classify(candidate).isRangedWeapon()) {
                return candidate;
            }
        }
        return ItemStack.EMPTY;
    }
}