package dev.mrcatcraft.fate;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

import java.util.function.IntFunction;

public enum Rarity implements StringRepresentable {
    COMMON("common", 0, 0xA0A0A0, 0.0, 0.00, 1.00),
    UNCOMMON("uncommon", 1, 0x55FF55, 1.0, 0.08, 1.10),
    RARE("rare", 2, 0x5599FF, 2.2, 0.16, 1.25),
    EPIC("epic", 3, 0xC455FF, 3.8, 0.26, 1.45),
    LEGENDARY("legendary", 4, 0xFFAA00, 5.8, 0.38, 1.70);

    public static final Codec<Rarity> CODEC = StringRepresentable.fromEnum(Rarity::values);
    public static final IntFunction<Rarity> BY_ID = ByIdMap.continuous(Rarity::id, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, Rarity> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Rarity::id);

    private final String name;
    private final int id;
    private final int color;
    private final double flatDamageBonus;
    private final double speedBonusRatio;
    private final double questMultiplier;

    Rarity(String name, int id, int color, double flatDamageBonus, double speedBonusRatio, double questMultiplier) {
        this.name = name;
        this.id = id;
        this.color = color;
        this.flatDamageBonus = flatDamageBonus;
        this.speedBonusRatio = speedBonusRatio;
        this.questMultiplier = questMultiplier;
    }

    public int id() {
        return id;
    }

    public int color() {
        return color;
    }

    public double flatDamageBonus() {
        return flatDamageBonus;
    }

    public double speedBonusRatio() {
        return speedBonusRatio;
    }

    public double questMultiplier() {
        return questMultiplier;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}