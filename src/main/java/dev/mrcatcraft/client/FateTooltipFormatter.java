package dev.mrcatcraft.client;

import dev.mrcatcraft.fate.FateBalance;
import dev.mrcatcraft.fate.FateComponents;
import dev.mrcatcraft.fate.FateItemState;
import dev.mrcatcraft.fate.FateStatCalculator;
import dev.mrcatcraft.fate.Rarity;
import dev.mrcatcraft.fate.SubTier;
import dev.mrcatcraft.fate.WeaponToolCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class FateTooltipFormatter {

    private record EnchantEntry(Holder<Enchantment> holder, int level, String displayName) {}

    private FateTooltipFormatter() {}

    public static void applyToTooltip(ItemStack stack, List<Component> lines) {
        if (stack == null || stack.isEmpty() || lines == null) {
            return;
        }
        WeaponToolCategory category = WeaponToolCategory.classify(stack);
        if (!category.isSupported()) {
            return;
        }

        FateItemState state = stack.get(FateComponents.ITEM_STATE);
        if (state == null) {
            state = new FateItemState(Rarity.COMMON, SubTier.I, 0);
        }

        MutableComponent header = lines.isEmpty() ? stack.getHoverName().copy() : lines.getFirst().copy();

        Component openBracket = Component.literal(" [").withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY).withBold(false).withItalic(false));
        Component tierText = Component.translatable("rarity.aethelgard_forged_fate." + state.rarity().getSerializedName()).append(Component.literal(" " + state.tier().roman())).withStyle(Style.EMPTY.withColor(state.rarity().color()).withBold(state.rarity() == Rarity.LEGENDARY).withItalic(false));
        Component closeBracket = Component.literal("]").withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY).withBold(false).withItalic(false));

        lines.clear();
        lines.add(header.append(openBracket).append(tierText).append(closeBracket));
        lines.add(Component.empty());

        FateBalance.QuestRequirement quest = FateBalance.getQuestFor(category, state);
        if (quest != null) {
            MutableComponent questLine = switch (quest.type()) {
                case HOSTILE_KILLS -> Component.translatable("tooltip.aethelgard_forged_fate.quest.hostile_kills", state.progress(), quest.target());
                case BOSS_KILLS -> Component.translatable("tooltip.aethelgard_forged_fate.quest.boss_kills", state.progress(), quest.target());
                case BLOCKS_MINED -> Component.translatable("tooltip.aethelgard_forged_fate.quest.blocks_mined", state.progress(), quest.target());
                case RANGED_HITS -> Component.translatable("tooltip.aethelgard_forged_fate.quest.ranged_hits", state.progress(), quest.target());
                case BLOCKS_WALKED -> Component.translatable("tooltip.aethelgard_forged_fate.quest.blocks_walked", state.progress(), quest.target());
                case SNEAK_BLOCKS -> Component.translatable("tooltip.aethelgard_forged_fate.quest.sneak_blocks", state.progress(), quest.target());
                case DAMAGE_TAKEN -> Component.translatable("tooltip.aethelgard_forged_fate.quest.damage_taken", state.progress(), quest.target());
                case UNDERWATER_TICKS -> Component.translatable("tooltip.aethelgard_forged_fate.quest.underwater_ticks", state.progress(), quest.target());
            };
            lines.add(questLine.withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY)));
            lines.add(Component.empty());
        }

        ItemEnchantments enchants = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (!enchants.isEmpty()) {
            List<EnchantEntry> sorted = new ArrayList<>();
            for (var entry : enchants.entrySet()) {
                sorted.add(new EnchantEntry(entry.getKey(), entry.getIntValue(), entry.getKey().value().description().getString()));
            }
            sorted.sort(Comparator.comparing(e -> e.displayName().toLowerCase(Locale.ROOT)));

            for (EnchantEntry entry : sorted) {
                int lvl = entry.level();
                int maxLvl = entry.holder().value().getMaxLevel();
                String label = maxLvl <= 1 ? entry.displayName() : entry.displayName() + " " + toRoman(lvl);

                if (lvl >= maxLvl) {
                    lines.add(Component.literal(label).withStyle(Style.EMPTY.withBold(true).withColor(ChatFormatting.GOLD)));
                } else {
                    MutableComponent line = Component.literal(label + " ").withStyle(ChatFormatting.GRAY);
                    MutableComponent maxSuffix = Component.literal("(" + maxLvl + ")").withStyle(Style.EMPTY.withItalic(true).withColor(ChatFormatting.DARK_GRAY));
                    lines.add(line.append(maxSuffix));
                }
            }
            lines.add(Component.empty());
        }

        switch (category) {
            case BOOTS -> lines.add(buildBreakdownLine(
                    Component.translatable("tooltip.aethelgard_forged_fate.stat.walk_speed").getString(),
                    FateStatCalculator.calculateWalkSpeedPercent(state)));
            case LEGGINGS -> lines.add(buildBreakdownLine(
                    Component.translatable("tooltip.aethelgard_forged_fate.stat.sneak_speed").getString(),
                    FateStatCalculator.calculateSneakSpeedPercent(state)));
            case CHESTPLATE -> lines.add(buildBreakdownLine(
                    Component.translatable("tooltip.aethelgard_forged_fate.stat.bonus_health").getString(),
                    FateStatCalculator.calculateChestplateBonusHealth(state)));
            case HELMET -> lines.add(buildBreakdownLine(
                    Component.translatable("tooltip.aethelgard_forged_fate.stat.air_supply").getString(),
                    FateStatCalculator.calculateHelmetAirBonusSeconds(state)));
            case PICKAXE, SHOVEL, HOE -> {
                lines.add(buildBreakdownLine(
                        Component.translatable("tooltip.aethelgard_forged_fate.stat.damage").getString(),
                        FateStatCalculator.calculateAttackDamage(stack, state)));
                lines.add(buildBreakdownLine(
                        Component.translatable("tooltip.aethelgard_forged_fate.stat.attack_speed").getString(),
                        FateStatCalculator.calculateAttackSpeed(stack, state)));
                lines.add(buildBreakdownLine(
                        Component.translatable("tooltip.aethelgard_forged_fate.stat.mining_speed").getString(),
                        FateStatCalculator.calculateMiningSpeedFactor(stack, state)));
            }
            default -> {
                lines.add(buildBreakdownLine(
                        Component.translatable("tooltip.aethelgard_forged_fate.stat.damage").getString(),
                        FateStatCalculator.calculateAttackDamage(stack, state)));
                lines.add(buildBreakdownLine(
                        Component.translatable("tooltip.aethelgard_forged_fate.stat.attack_speed").getString(),
                        FateStatCalculator.calculateAttackSpeed(stack, state)));
            }
        }
    }

    private static Component buildBreakdownLine(String label, FateStatCalculator.StatBreakdown breakdown) {
        MutableComponent statLabel = Component.literal(label + ": ").withStyle(ChatFormatting.DARK_GRAY);
        MutableComponent totalValue = Component.literal(formatNum(breakdown.total())).withStyle(ChatFormatting.GRAY);
        MutableComponent openParen = Component.literal(" (").withStyle(ChatFormatting.GRAY);
        MutableComponent basePart = Component.literal(formatNum(breakdown.base())).withStyle(ChatFormatting.WHITE);
        MutableComponent sep1 = Component.literal(" + ").withStyle(ChatFormatting.GRAY);
        MutableComponent fatePart = Component.literal(formatNum(breakdown.fateBonus())).withStyle(ChatFormatting.AQUA);
        MutableComponent sep2 = Component.literal(" + ").withStyle(ChatFormatting.GRAY);
        MutableComponent enchPart = Component.literal(formatNum(breakdown.enchantBonus())).withStyle(ChatFormatting.LIGHT_PURPLE);
        MutableComponent closeParen = Component.literal(")").withStyle(ChatFormatting.GRAY);

        return statLabel.append(totalValue).append(openParen).append(basePart).append(sep1).append(fatePart).append(sep2).append(enchPart).append(closeParen);
    }

    private static String formatNum(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.01) {
            return Integer.toString((int) Math.rint(value));
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String toRoman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> Integer.toString(n);
        };
    }
}