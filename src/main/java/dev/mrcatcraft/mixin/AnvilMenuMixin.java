package dev.mrcatcraft.mixin;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin extends ItemCombinerMenu {

    @Shadow
    @Final
    private DataSlot cost;

    @Shadow
    private String itemName;

    @Shadow
    private int repairItemCountCost;

    public AnvilMenuMixin(@Nullable MenuType<?> menuType, int containerId, Inventory inventory, ContainerLevelAccess access, ItemCombinerMenuSlotDefinition slotDefinition) {
        super(menuType, containerId, inventory, access, slotDefinition);
    }

    @Inject(method = "createResult", at = @At("RETURN"))
    private void forgedFate$uncapAnvilEnchantments(CallbackInfo ci) {
        Container inputSlots = this.inputSlots;
        Container resultSlots = this.resultSlots;

        ItemStack left = inputSlots.getItem(0);
        ItemStack right = inputSlots.getItem(1);
        if (left.isEmpty() || right.isEmpty()) {
            return;
        }

        boolean rightIsBook = right.is(Items.ENCHANTED_BOOK);
        if (!rightIsBook && !ItemStack.isSameItem(left, right)) {
            return;
        }

        ItemEnchantments leftEnchants = left.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        ItemEnchantments rightEnchants = rightIsBook ? right.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY) : right.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);

        if (rightEnchants.isEmpty()) {
            return;
        }

        Map<Holder<Enchantment>, Integer> merged = new HashMap<>();
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : leftEnchants.entrySet()) {
            merged.put(entry.getKey(), entry.getIntValue());
        }

        int totalCost = 0;
        boolean changed = false;

        for (Object2IntMap.Entry<Holder<Enchantment>> entry : rightEnchants.entrySet()) {
            Holder<Enchantment> ench = entry.getKey();
            int rightLvl = entry.getIntValue();
            int currentLvl = merged.getOrDefault(ench, 0);

            int nextLvl;
            if (currentLvl == 0) {
                nextLvl = rightLvl;
            } else if (currentLvl == rightLvl) {
                nextLvl = currentLvl + 1;
            } else {
                nextLvl = Math.max(currentLvl, rightLvl);
            }

            if (nextLvl != currentLvl) {
                merged.put(ench, nextLvl);
                changed = true;
            }
            totalCost += Math.max(1, nextLvl * 2);
        }

        if (!changed) {
            return;
        }

        ItemStack output = left.copy();
        if (this.itemName != null && !this.itemName.isBlank()) {
            output.set(DataComponents.CUSTOM_NAME, Component.literal(this.itemName));
        }

        EnchantmentHelper.updateEnchantments(output, mutable -> {
            mutable.removeIf(_ -> true);
            for (Map.Entry<Holder<Enchantment>, Integer> entry : merged.entrySet()) {
                mutable.set(entry.getKey(), entry.getValue());
            }
        });

        this.repairItemCountCost = 0;
        this.cost.set(Math.max(1, totalCost));
        resultSlots.setItem(0, output);
        this.broadcastChanges();
    }
}