package dev.pokeshare.client;

import com.cobblemon.mod.common.client.gui.TypeIcon;
import com.cobblemon.mod.common.client.gui.summary.widgets.ModelWidget;
import com.cobblemon.mod.common.client.gui.summary.widgets.screens.stats.StatWidget;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.pokeshare.SnapshotPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.UUID;

/** Three native Cobblemon segments, rendered without registering any interactive widgets. */
final class HoverCard {
    private static final int PORTRAIT_W = 77, PORTRAIT_H = 144, PORTRAIT_TOP = 4;
    private static final int STAT_W = 134, STAT_H = 148;
    private static final float CHART_SCALE = 0.875F;
    private static final int CHART_W = (int) Math.ceil(STAT_W * CHART_SCALE);
    private static final int CHART_H = (int) Math.ceil(STAT_H * CHART_SCALE);
    private static final int PAD = 4, GAP = 3;
    private static final int CONTENT_H = Math.max(PORTRAIT_H - PORTRAIT_TOP, CHART_H);
    private static final int W = PAD * 2 + PORTRAIT_W + CHART_W * 2 + GAP * 2;
    private static final int H = PAD * 2 + CONTENT_H;
    private static final int WHITE = 0xFFEEEEEE;
    private UUID displayed;
    private ModelWidget model;
    private StatWidget ivs, stats;
    private boolean modelFailed, renderFailed;

    void reset() {
        displayed = null;
        model = null;
        ivs = null;
        stats = null;
        modelFailed = false;
        renderFailed = false;
    }

    // Also used by the detailed inspection screen; preserve its existing model settings.
    static ModelWidget model(Pokemon p, int x, int y) {
        return new ModelWidget(x, y, 66, 66, p.asRenderablePokemon(), 2F, 325F, -10D, false, false, 13);
    }

    void render(DrawContext ctx, MinecraftClient client, Screen screen, SnapshotPayload packet,
                int mx, int my, float delta) {
        if (screen.width < W + 4 || screen.height < H + 4) {
            ctx.drawTooltip(client.textRenderer, Text.translatable("pokeshare.hover.small"), mx, my);
            return;
        }
        if (!packet.shareId().equals(displayed)) {
            reset();
            displayed = packet.shareId();
        }
        if (renderFailed) {
            ctx.drawTooltip(client.textRenderer, Text.translatable("pokeshare.hover.click"), mx, my);
            return;
        }
        int x = Math.max(2, Math.min(mx + 12, screen.width - W - 2));
        int y = Math.max(2, Math.min(my - H - 8, screen.height - H - 2));
        int portraitX = x + PAD;
        int portraitY = y + PAD + (CONTENT_H - (PORTRAIT_H - PORTRAIT_TOP)) / 2 - PORTRAIT_TOP;
        int ivX = portraitX + PORTRAIT_W + GAP;
        int statX = ivX + CHART_W + GAP;
        int chartY = y + PAD + (CONTENT_H - CHART_H) / 2;
        Pokemon p = packet.pokemon();
        TextRenderer font = client.textRenderer;
        try {
            if (ivs == null) ivs = new StatWidget(ivX, chartY, p, 1);
            if (stats == null) stats = new StatWidget(statX, chartY, p, 0);
            // Draw one opaque native Summary backing behind all three segments.
            ctx.getMatrices().push();
            try {
                ctx.getMatrices().translate(0, 0, 300);
                renderBackground(ctx, x, y);
                ctx.draw();
            } finally {
                ctx.getMatrices().pop();
            }
            // Native StatWidget draws its polygon with raw vertices, outside DrawContext's
            // matrix. Offset the global model-view for both layers, then restore it.
            ctx.draw();
            var view = RenderSystem.getModelViewStack();
            view.pushMatrix();
            try {
                view.translate(0F, 0F, 320F);
                RenderSystem.applyModelViewMatrix();
                renderChart(ctx, font, ivs, ivX, chartY, Text.translatable("pokeshare.hover.iv"), delta);
                renderChart(ctx, font, stats, statX, chartY, Text.translatable("pokeshare.hover.stats"), delta);
                ctx.draw();
            } finally {
                view.popMatrix();
                RenderSystem.applyModelViewMatrix();
            }
            // Keep the proven absolute-coordinate ModelWidget rendering path from 0.2.1.
            ctx.getMatrices().push();
            try {
                ctx.getMatrices().translate(0, 0, 320);
                renderPortrait(ctx, font, p, portraitX, portraitY, delta);
                ctx.draw();
            } finally {
                ctx.getMatrices().pop();
            }
        } catch (RuntimeException ex) {
            renderFailed = true;
            dev.pokeshare.PokeShare.LOG.warn("Native hover could not render", ex);
        }
    }

    private static void renderBackground(DrawContext ctx, int x, int y) {
        // Sample the original Summary border and dark backing, not new colors/textures.
        NativeUi.sprite(ctx, "summary/summary_base", x, y, W, H,
                78, 12, 1, 1, 331, 161);
        NativeUi.sprite(ctx, "summary/summary_base", x + 1, y + 1, W - 2, H - 2,
                100, 5, 1, 1, 331, 161);
    }

    private static void renderChart(DrawContext ctx, TextRenderer font, StatWidget widget,
                                    int x, int y, Text label, float delta) {
        widget.setX(x);
        widget.setY(y);
        // The global model-view transforms both the native raw polygon vertices and
        // the GUI textures/text. A DrawContext-only scale would split those layers.
        ctx.draw();
        var view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        try {
            view.translate((float) x, (float) y, 0F);
            view.scale(CHART_SCALE, CHART_SCALE, 1F);
            view.translate((float) -x, (float) -y, 0F);
            RenderSystem.applyModelViewMatrix();
            // Scissor coordinates are screen-space (the global transform is not
            // included in DrawContext's scissor transform).
            ctx.enableScissor(x, y, x + CHART_W, y + (int) Math.ceil(140 * CHART_SCALE));
            try {
                widget.render(ctx, -1000, -1000, delta);
                ctx.draw();
            } finally {
                ctx.disableScissor();
            }
            // Keep the original bottom edge, replacing the interactive native tabs.
            NativeUi.sprite(ctx, "summary/summary_stats_chart_base", x, y + 140,
                    STAT_W, 8, 0, 140, STAT_W, 8, STAT_W, STAT_H);
            NativeUi.text(ctx, font, label.getString(), x + STAT_W / 2, y + 141,
                    STAT_W - 8, 0.75F, WHITE, true);
            ctx.draw();
        } finally {
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    private void renderPortrait(DrawContext ctx, TextRenderer font, Pokemon p, int x, int y, float delta) {
        // Crop the actual Summary base, leaving the marking row empty and the type panel intact.
        NativeUi.sprite(ctx, "summary/portrait_background", x + 6, y + 32, 66, 66);
        NativeUi.sprite(ctx, "summary/summary_base", x, y, PORTRAIT_W, 144,
                0, 0, PORTRAIT_W, 144, 331, 161);
        NativeUi.text(ctx, font, Text.translatable("pokeshare.level", p.getLevel()).getString(),
                x + 3, y + 5, 37, 0.8F, WHITE, false);
        Identifier ball = p.getCaughtBall().getName();
        Identifier ballTexture = Identifier.of(ball.getNamespace(), "textures/item/poke_balls/" + ball.getPath() + ".png");
        ctx.drawTexture(ballTexture, x + 3, y + 15, 8, 8, 0F, 0F, 16, 16, 16, 16);
        NativeUi.text(ctx, font, p.getDisplayName(false).getString(), x + 13, y + 16, 59, 0.8F, WHITE, false);
        switch (p.getGender()) {
            case MALE -> NativeUi.text(ctx, font, "♂", x + 39, y + 5, 12, 0.8F, 0xFF75B8FF, true);
            case FEMALE -> NativeUi.text(ctx, font, "♀", x + 39, y + 5, 12, 0.8F, 0xFFFF759C, true);
            default -> { }
        }
        if (p.getShiny()) NativeUi.sprite(ctx, "summary/icon_shiny", x + 63, y + 34, 8, 8, 0, 0, 16, 16, 16, 16);
        var item = p.heldItem();
        if (!item.isEmpty()) ctx.drawItem(item, x + 3, y + 104);
        NativeUi.text(ctx, font, Text.translatable("pokeshare.held_item").getString(),
                x + 23, y + 114, 42, 0.65F, WHITE, false);
        NativeUi.sprite(ctx, p.getSecondaryType() == null ? "summary/type_spacer" : "summary/type_spacer_double",
                x + 6, y + 126, 66, 12, 0, 0, 132, 24, 132, 24);
        ctx.draw();
        new TypeIcon(x + 39, y + 123, p.getPrimaryType(), p.getSecondaryType(), true, false, 15F, 7.5F, 1F).render(ctx);
        if (!modelFailed) {
            try {
                if (model == null) model = model(p, x + 6, y + 32);
                model.setX(x + 6);
                model.setY(y + 32);
                model.render(ctx, -1000, -1000, delta);
            } catch (RuntimeException ex) {
                modelFailed = true;
                dev.pokeshare.PokeShare.LOG.warn("Hover model could not render", ex);
            }
        }
    }
}
