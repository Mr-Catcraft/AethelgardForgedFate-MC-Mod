package dev.mrcatcraft.mixin;

import dev.mrcatcraft.client.FateClientTooltipContext;
import dev.mrcatcraft.fate.FateComponents;
import dev.mrcatcraft.fate.FateItemState;
import dev.mrcatcraft.fate.Rarity;
import dev.mrcatcraft.fate.WeaponToolCategory;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TooltipRenderUtil.class)
public abstract class TooltipRenderMixin {

    @Inject(method = "extractTooltipBackground", at = @At("TAIL"), require = 0)
    private static void forgedFate$drawRarityTooltipBorder(GuiGraphicsExtractor graphics, int x, int y, int width, int height, Identifier tooltipStyle, CallbackInfo ci) {
        ItemStack stack = FateClientTooltipContext.getActiveStack();
        if (stack == null || stack.isEmpty()) {
            return;
        }
        if (!WeaponToolCategory.classify(stack).isSupported()) {
            FateClientTooltipContext.clear();
            return;
        }
        FateItemState state = stack.get(FateComponents.ITEM_STATE);
        if (state == null) {
            FateClientTooltipContext.clear();
            return;
        }

        Rarity rarity = state.rarity();
        int rgb = rarity.color();
        int left = x - 3;
        int top = y - 3;
        int right = x + width + 3;
        int bottom = y + height + 3;

        boolean isHighTier = rarity == Rarity.EPIC || rarity == Rarity.LEGENDARY;
        boolean isLegend = rarity == Rarity.LEGENDARY;

        double timeSec = System.nanoTime() / 1_000_000_000.0;
        float breath = isHighTier ? (float) (0.5 + 0.5 * Math.sin(timeSec * (isLegend ? 2.6 : 2.1))) : 0.0f;

        int lightRgb = blendRgb(rgb, 0xFFFFFF, isLegend ? 0.55f : (rarity == Rarity.EPIC ? 0.38f : 0.20f));
        int deepRgb = blendRgb(rgb, 0x120A1A, 0.32f);
        drawGradientBorder(graphics, left, top, right, bottom, lightRgb, rgb, deepRgb, isHighTier, breath);

        if (isHighTier) {
            drawSmoothWaveGlint(graphics, left, top, right, bottom, timeSec, rgb, isLegend ? 0xFFF4C2 : blendRgb(rgb, 0xF3D5FF, 0.45f), isLegend);
        }

        FateClientTooltipContext.clear();
    }

    @Unique
    private static void drawGradientBorder(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, int topColor, int midColor, int bottomColor, boolean isHighTier, float breath) {
        int h = Math.max(1, bottom - top);
        int topEdge = isHighTier ? blendRgb(topColor, 0xFFFFFF, breath * 0.22f) : topColor;
        int botEdge = isHighTier ? blendRgb(bottomColor, midColor, 0.25f + breath * 0.25f) : bottomColor;

        graphics.fill(left, top, right, top + 1, 0xFF000000 | topEdge);
        graphics.fill(left, bottom - 1, right, bottom, 0xFF000000 | botEdge);

        int steps = Math.min(h, 24);
        for (int i = 0; i < steps; i++) {
            float t = steps == 1 ? 0.0f : (float) i / (steps - 1);
            int c = blendRgb(topEdge, botEdge, t);
            int yStart = top + (i * h) / steps;
            int yEnd = top + ((i + 1) * h) / steps;
            graphics.fill(left, yStart, left + 1, yEnd, 0xFF000000 | c);
            graphics.fill(right - 1, yStart, right, yEnd, 0xFF000000 | c);
        }
    }

    @Unique
    private static void drawSmoothWaveGlint(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, double timeSec, int baseRgb, int waveRgb, boolean isLegend) {
        int spanX = Math.max(1, right - left);
        int spanY = Math.max(1, bottom - top);
        double speed = isLegend ? 2.4 : 1.7;
        double phase = timeSec * speed;

        for (int px = left; px < right; px++) {
            double u = (double) (px - left) / Math.max(1, spanX - 1);
            float wTop = (float) Math.pow(0.5 + 0.5 * Math.sin(u * Math.PI * 2.0 - phase), isLegend ? 4.0 : 5.0);
            float wBot = (float) Math.pow(0.5 + 0.5 * Math.sin((1.0 - u) * Math.PI * 2.0 - phase), isLegend ? 4.0 : 5.0);

            if (wTop > 0.04f) {
                int c = blendRgb(baseRgb, waveRgb, wTop * (isLegend ? 0.85f : 0.65f));
                int a = Math.min(0xE6, Math.round(wTop * (isLegend ? 0xD0 : 0x98)));
                graphics.fill(px, top, px + 1, top + 1, (a << 24) | c);
            }
            if (wBot > 0.04f) {
                int c = blendRgb(baseRgb, waveRgb, wBot * (isLegend ? 0.70f : 0.50f));
                int a = Math.min(0xCC, Math.round(wBot * (isLegend ? 0xA8 : 0x78)));
                graphics.fill(px, bottom - 1, px + 1, bottom, (a << 24) | c);
            }
        }

        for (int py = top + 1; py < bottom - 1; py++) {
            double v = (double) (py - top) / Math.max(1, spanY - 1);
            float wSide = (float) Math.pow(0.5 + 0.5 * Math.sin(v * Math.PI * 2.0 - phase * 0.85), isLegend ? 4.5 : 5.5);

            if (wSide > 0.05f) {
                int c = blendRgb(baseRgb, waveRgb, wSide * (isLegend ? 0.75f : 0.55f));
                int a = Math.min(0xC8, Math.round(wSide * (isLegend ? 0x9C : 0x6E)));
                graphics.fill(left, py, left + 1, py + 1, (a << 24) | c);
                graphics.fill(right - 1, py, right, py + 1, (a << 24) | c);
            }
        }
    }

    @Unique
    private static int blendRgb(int rgbA, int rgbB, float ratio) {
        float clamped = Math.max(0.0f, Math.min(1.0f, ratio));
        int r1 = (rgbA >> 16) & 0xFF;
        int g1 = (rgbA >> 8) & 0xFF;
        int b1 = rgbA & 0xFF;

        int r2 = (rgbB >> 16) & 0xFF;
        int g2 = (rgbB >> 8) & 0xFF;
        int b2 = rgbB & 0xFF;

        int r = Math.round(r1 + (r2 - r1) * clamped);
        int g = Math.round(g1 + (g2 - g1) * clamped);
        int b = Math.round(b1 + (b2 - b1) * clamped);
        return (r << 16) | (g << 8) | b;
    }
}