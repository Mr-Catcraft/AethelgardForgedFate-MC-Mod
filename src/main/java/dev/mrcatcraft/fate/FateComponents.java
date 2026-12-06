package dev.mrcatcraft.fate;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class FateComponents {

    public static final DataComponentType<FateItemState> ITEM_STATE = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE,
            Identifier.fromNamespaceAndPath("aethelgard_forged_fate", "item_state"),
            DataComponentType.<FateItemState>builder().persistent(FateItemState.CODEC).networkSynchronized(FateItemState.STREAM_CODEC).build()
    );

    public static final DataComponentType<Integer> ANVIL_WORK_PENALTY = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE,
            Identifier.fromNamespaceAndPath("aethelgard_forged_fate", "anvil_work_penalty"),
            DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build()
    );

    private FateComponents() {}

    public static void init() {}

    public static FateItemState getOrCreateState(ItemStack stack, FateBalance.SourceType source, net.minecraft.util.RandomSource random) {
        if (stack.get(ITEM_STATE) != null) {
            return stack.get(ITEM_STATE);
        }
        FateItemState created = FateBalance.rollInitialState(source, random);
        stack.set(ITEM_STATE, created);
        return created;
    }
}