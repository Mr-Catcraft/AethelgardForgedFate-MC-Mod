package dev.mrcatcraft.fate;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import java.util.Locale;

public enum WeaponToolCategory {
    SWORD,
    AXE,
    PICKAXE,
    SHOVEL,
    HOE,
    TRIDENT,
    SPEAR,
    MACE,
    BOW,
    CROSSBOW,
    HELMET,
    CHESTPLATE,
    LEGGINGS,
    BOOTS,
    OTHER;

    public static WeaponToolCategory classify(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return OTHER;
        }
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);

        if (path.contains("sword")) return SWORD;
        if (path.contains("axe") && !path.contains("pickaxe")) return AXE;
        if (path.contains("pickaxe")) return PICKAXE;
        if (path.contains("shovel")) return SHOVEL;
        if (path.contains("hoe")) return HOE;
        if (path.contains("trident")) return TRIDENT;
        if (path.contains("spear")) return SPEAR;
        if (path.contains("mace")) return MACE;
        if (path.contains("bow") && !path.contains("crossbow")) return BOW;
        if (path.contains("crossbow")) return CROSSBOW;
        if (path.contains("helmet") || path.contains("cap") || path.contains("hood")) return HELMET;
        if (path.contains("chestplate") || path.contains("tunic")) return CHESTPLATE;
        if (path.contains("leggings") || path.contains("pants")) return LEGGINGS;
        if (path.contains("boots")) return BOOTS;
        return OTHER;
    }

    public boolean isSupported() {
        return this != OTHER;
    }

    public boolean isMiningTool() {
        return this == PICKAXE || this == SHOVEL || this == HOE;
    }

    public boolean isRangedWeapon() {
        return this == BOW || this == CROSSBOW;
    }

    public boolean isArmor() {
        return this == HELMET || this == CHESTPLATE || this == LEGGINGS || this == BOOTS;
    }
}