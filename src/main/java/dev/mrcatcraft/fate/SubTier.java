package dev.mrcatcraft.fate;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;

import java.util.function.IntFunction;

public enum SubTier {
    I(1, "I", 0.0, 0.00),
    II(2, "II", 0.4, 0.03),
    III(3, "III", 0.9, 0.06),
    IV(4, "IV", 1.5, 0.10),
    V(5, "V", 2.2, 0.15);

    public static final Codec<SubTier> CODEC = Codec.INT.xmap(SubTier::fromLevel, SubTier::level);
    public static final IntFunction<SubTier> BY_INDEX = ByIdMap.continuous(t -> t.level() - 1, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, SubTier> STREAM_CODEC = ByteBufCodecs.idMapper(BY_INDEX, t -> t.level() - 1);

    private final int level;
    private final String roman;
    private final double flatDamageBonus;
    private final double speedBonusRatio;

    SubTier(int level, String roman, double flatDamageBonus, double speedBonusRatio) {
        this.level = level;
        this.roman = roman;
        this.flatDamageBonus = flatDamageBonus;
        this.speedBonusRatio = speedBonusRatio;
    }

    public static SubTier fromLevel(int level) {
        return switch (level) {
            case 2 -> II;
            case 3 -> III;
            case 4 -> IV;
            case 5 -> V;
            default -> I;
        };
    }

    public int level() {
        return level;
    }

    public String roman() {
        return roman;
    }

    public double flatDamageBonus() {
        return flatDamageBonus;
    }

    public double speedBonusRatio() {
        return speedBonusRatio;
    }

    public boolean isMax() {
        return this == V;
    }

    public SubTier next() {
        return isMax() ? V : fromLevel(this.level + 1);
    }
}