package dev.mrcatcraft.fate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record FateItemState(Rarity rarity, SubTier tier, int progress) {

    public static final Codec<FateItemState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Rarity.CODEC.fieldOf("rarity").forGetter(FateItemState::rarity),
            SubTier.CODEC.fieldOf("tier").forGetter(FateItemState::tier),
            Codec.INT.optionalFieldOf("progress", 0).forGetter(FateItemState::progress)
    ).apply(instance, FateItemState::new));

    public static final StreamCodec<FriendlyByteBuf, FateItemState> STREAM_CODEC = StreamCodec.composite(
            Rarity.STREAM_CODEC, FateItemState::rarity,
            SubTier.STREAM_CODEC, FateItemState::tier,
            ByteBufCodecs.VAR_INT, FateItemState::progress,
            FateItemState::new
    );
}