package dev.pokeshare.client;

import com.cobblemon.mod.common.client.gui.summary.SummaryButton;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.MutableText;
import net.minecraft.util.Identifier;

/** References Cobblemon resources at runtime; no textures are bundled by PokeShare. */
final class NativeUi {
    private NativeUi() {}

    static Identifier texture(String path) {
        return Identifier.of("cobblemon", "textures/gui/" + path + ".png");
    }

    static void sprite(DrawContext ctx, String path, int x, int y, int w, int h,
                       int u, int v, int rw, int rh, int tw, int th) {
        ctx.drawTexture(texture(path), x, y, w, h, (float) u, (float) v, rw, rh, tw, th);
    }

    static void sprite(DrawContext ctx, String path, int x, int y, int w, int h) {
        sprite(ctx, path, x, y, w, h, 0, 0, w, h, w, h);
    }

    static SummaryButton button(int x, int y, MutableText label, ButtonWidget.PressAction action,
                                java.util.function.BooleanSupplier enabled) {
        return new SummaryButton(x, y, 54, 15, action, label,
                texture("summary/summary_evolve_button"), null,
                b -> enabled.getAsBoolean(), b -> enabled.getAsBoolean(),
                true, false, false, false, 0.75F, 1F);
    }

    static void text(DrawContext ctx, TextRenderer font, String value, int x, int y,
                     int maxWidth, float scale, int color, boolean centered) {
        if (maxWidth <= 0) return;
        String fitted = font.trimToWidth(value, (int) (maxWidth / scale));
        ctx.getMatrices().push();
        try {
            ctx.getMatrices().translate(x, y, 0);
            ctx.getMatrices().scale(scale, scale, 1F);
            int dx = centered ? -font.getWidth(fitted) / 2 : 0;
            ctx.drawTextWithShadow(font, fitted, dx, 0, color);
        } finally {
            ctx.getMatrices().pop();
        }
    }
}
