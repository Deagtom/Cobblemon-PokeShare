package dev.pokeshare.client;

import com.cobblemon.mod.common.api.moves.Move;
import com.cobblemon.mod.common.api.gui.GuiUtilsKt;
import com.cobblemon.mod.common.util.math.SimpleMathExtensionsKt;
import com.cobblemon.mod.common.client.gui.MoveCategoryIcon;
import com.cobblemon.mod.common.client.gui.TypeIcon;
import com.cobblemon.mod.common.client.gui.summary.widgets.ModelWidget;
import com.cobblemon.mod.common.client.gui.summary.widgets.MarkingsWidget;
import com.cobblemon.mod.common.client.gui.summary.widgets.screens.SummaryTab;
import com.cobblemon.mod.common.client.gui.summary.widgets.screens.info.InfoWidget;
import com.cobblemon.mod.common.client.gui.summary.widgets.screens.stats.StatWidget;
import com.cobblemon.mod.common.pokemon.Pokemon;
import dev.pokeshare.SnapshotPayload;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import java.util.List;

/** A detached inspection screen: no party, storage, move mutation, or Summary actions. */
public final class SharedPokemonScreen extends Screen {
    private static final int W = 211, H = 179, WHITE = 0xFFEEEEEE;
    private static final int PANEL_X = 77, PANEL_Y = 12;
    private static final String[] TABS = {"info", "moves", "stats"};
    private final SnapshotPayload packet;
    private final Pokemon pokemon;
    private final List<Move> moves;
    private int tab, statTab, selectedMove = -1;
    private int left, top;
    private StatWidget stats;

    SharedPokemonScreen(SnapshotPayload packet) {
        super(Text.translatable("pokeshare.screen.title"));
        this.packet = packet;
        this.pokemon = packet.pokemon();
        this.moves = List.copyOf(pokemon.getMoveSet().getMoves());
    }

    @Override protected void init() { rebuild(); }

    private boolean fits() { return width >= W + 4 && height >= H + 4; }

    private void rebuild() {
        clearChildren();
        stats = null;
        left = (width - W) / 2;
        top = (height - H) / 2;
        if (!fits()) {
            addDrawableChild(ButtonWidget.builder(Text.translatable("gui.back"), b -> close())
                    .dimensions(Math.max(2, width / 2 - 40), Math.max(2, height / 2 + 12), 80, 20).build());
            return;
        }
        // Use the native Summary tabs, with enough separation to avoid overlapping hitboxes.
        for (int i = 0; i < TABS.length; i++) {
            final int next = i;
            SummaryTab widget = new SummaryTab(left + 78 + i * 41, top - 1, null,
                    NativeUi.texture("summary/summary_tab_icon_" + TABS[i]), b -> {
                if (stats != null) statTab = stats.getStatTabIndex();
                tab = next;
                rebuild();
            });
            widget.toggleTab(i == tab);
            widget.setTooltip(Tooltip.of(Text.translatable("pokeshare.tab." + TABS[i])));
            addDrawableChild(widget);
        }
        ModelWidget model = HoverCard.model(pokemon, left + 6, top + 32);
        addDrawable(model); // render only; never forwards mouse actions to the model
        addDrawable(new MarkingsWidget(left + 29, top + 102, pokemon, false));
        if (tab == 0) addDrawable(new InfoWidget(left + PANEL_X, top + PANEL_Y, pokemon));
        if (tab == 2) {
            stats = new StatWidget(left + PANEL_X, top + PANEL_Y, pokemon, statTab);
            addDrawableChild(stats); // changes displayed stat page, not Pokémon data
        }
        var back = new com.cobblemon.mod.common.client.gui.summary.SummaryButton(left + W - 26, top + 164,
                26, 13, b -> close(), Text.empty(), NativeUi.texture("common/back_button"), null,
                b -> true, b -> true, true, false, false, false, 1F, 1F);
        back.setTooltip(Tooltip.of(Text.translatable("gui.back")));
        addDrawableChild(back);
    }

    @Override public boolean shouldPause() { return false; }

    @Override public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        super.renderBackground(ctx, mx, my, delta);
        if (!fits()) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("pokeshare.hover.small"), width / 2, height / 2 - 12, WHITE);
            return;
        }
        // The native base includes three panels. Draw only the first two, excluding the party.
        NativeUi.sprite(ctx, "summary/portrait_background", left + 6, top + 32, 66, 66);
        NativeUi.sprite(ctx, "summary/summary_base", left, top, W, 161, 0, 0, W, 161, 331, 161);
        renderPortrait(ctx);
        if (tab == 1) renderMoves(ctx, mx, my);
        NativeUi.text(ctx, textRenderer, Text.translatable("pokeshare.screen.readonly").getString()
                        + " · " + packet.owner(), left + 3, top + 167, W - 34, 0.8F, WHITE, false);
    }

    private void renderPortrait(DrawContext ctx) {
        NativeUi.text(ctx, textRenderer, Text.translatable("pokeshare.level", pokemon.getLevel()).getString(),
                left + 3, top + 5, 37, 0.8F, WHITE, false);
        Identifier ball = pokemon.getCaughtBall().getName();
        Identifier ballTexture = Identifier.of(ball.getNamespace(), "textures/item/poke_balls/" + ball.getPath() + ".png");
        ctx.drawTexture(ballTexture, left + 3, top + 15, 8, 8, 0F, 0F, 16, 16, 16, 16);
        NativeUi.text(ctx, textRenderer, pokemon.getDisplayName(false).getString(), left + 13, top + 16, 59, 0.8F, WHITE, false);
        switch (pokemon.getGender()) {
            case MALE -> NativeUi.text(ctx, textRenderer, "♂", left + 39, top + 5, 12, 0.8F, 0xFF75B8FF, true);
            case FEMALE -> NativeUi.text(ctx, textRenderer, "♀", left + 39, top + 5, 12, 0.8F, 0xFFFF759C, true);
            default -> { }
        }
        if (pokemon.getShiny()) NativeUi.sprite(ctx, "summary/icon_shiny", left + 63, top + 34, 8, 8, 0, 0, 16, 16, 16, 16);
        var item = pokemon.heldItem();
        if (!item.isEmpty()) ctx.drawItem(item, left + 3, top + 104);
        NativeUi.text(ctx, textRenderer, Text.translatable("pokeshare.held_item").getString(), left + 23, top + 114, 42, 0.65F, WHITE, false);
        NativeUi.sprite(ctx, pokemon.getSecondaryType() == null ? "summary/type_spacer" : "summary/type_spacer_double",
                left + 6, top + 126, 66, 12, 0, 0, 132, 24, 132, 24);
        new TypeIcon(left + 39, top + 123, pokemon.getPrimaryType(), pokemon.getSecondaryType(), true, false, 15F, 7.5F, 1F).render(ctx);
    }

    private int moveX() { return left + PANEL_X + 13; }
    private int moveY(int index) { return top + PANEL_Y + 6 + index * 25; }
    private int moveAt(double mx, double my) {
        if (mx < moveX() || mx >= moveX() + 108) return -1;
        for (int i = 0; i < Math.min(4, moves.size()); i++) {
            if (my >= moveY(i) && my < moveY(i) + 22) return i;
        }
        return -1;
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (fits() && tab == 1 && button == 0) {
            int index = moveAt(mx, my);
            if (index >= 0) { selectedMove = index; return true; }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void renderMoves(DrawContext ctx, int mx, int my) {
        int x = left + PANEL_X, y = top + PANEL_Y;
        NativeUi.sprite(ctx, "summary/summary_moves_base", x, y, 134, 148);
        int hovered = moveAt(mx, my);
        for (int i = 0; i < Math.min(4, moves.size()); i++) {
            Move m = moves.get(i);
            int rx = moveX(), ry = moveY(i);
            if (i == selectedMove) NativeUi.sprite(ctx, "summary/summary_move_selected_overlay", rx - 1, ry - 1, 110, 24);
            // Match the hue conversion and texture rendering used by Cobblemon's MoveSlotWidget.
            var rgb = SimpleMathExtensionsKt.toRGB(m.getType().getHue());
            ctx.draw();
            GuiUtilsKt.blitk(ctx.getMatrices(), NativeUi.texture("summary/summary_move"), rx, ry,
                    22, 108, 0, i == hovered ? 22 : 0, 108, 44, 0,
                    rgb.getFirst(), rgb.getSecond(), rgb.getThird(), 1, true, 1F);
            NativeUi.sprite(ctx, "summary/summary_move_overlay", rx, ry, 108, 22);
            NativeUi.sprite(ctx, "summary/summary_move_overlay_bar", rx + 60, ry + 13, 47, 8);
            new TypeIcon(rx + 2, ry + 2, m.getType(), null, false, false, 15F, 7.5F, 1F).render(ctx);
            NativeUi.text(ctx, textRenderer, m.getDisplayName().getString(), rx + 28, ry + 3, 78, 0.8F, WHITE, false);
            new MoveCategoryIcon(rx + 66, ry + 13.5, m.getDamageCategory(), 1F).render(ctx);
            NativeUi.text(ctx, textRenderer, m.getCurrentPp() + "/" + m.getMaxPp(), rx + 93, ry + 13, 26, 0.7F, WHITE, true);
        }
        int index = hovered >= 0 ? hovered : selectedMove;
        Move m = index >= 0 && index < moves.size() ? moves.get(index) : null;
        String[] icons = {"power", "accuracy", "effect"};
        Double[] chances = m == null ? null : m.getEffectChances();
        String effect = chances == null || chances.length == 0 || chances[0] == null ? "—" : chances[0].intValue() + "%";
        String[] vals = {m == null || m.getPower() <= 0 ? "—" : Integer.toString((int)m.getPower()),
                m == null || m.getAccuracy() <= 0 ? "—" : Integer.toString((int)m.getAccuracy()), effect};
        for (int i = 0; i < 3; i++) {
            int yy = y + 113 + 11 * i;
            NativeUi.sprite(ctx, "summary/summary_moves_icon_" + icons[i], x + 7, yy + 2, 5, 5, 0, 0, 10, 10, 10, 10);
            NativeUi.text(ctx, textRenderer, Text.translatable("pokeshare.move." + icons[i]).getString(), x + 15, yy + 2, 31, 0.6F, WHITE, false);
            NativeUi.text(ctx, textRenderer, vals[i], x + 56, yy + 2, 20, 0.65F, WHITE, true);
        }
        if (m != null) {
            var lines = textRenderer.wrapLines(m.getDescription(), 94);
            ctx.getMatrices().push();
            try {
                ctx.getMatrices().translate(x + 72, y + 113, 0);
                ctx.getMatrices().scale(0.6F, 0.6F, 1F);
                for (int i = 0; i < Math.min(lines.size(), 5); i++) ctx.drawTextWithShadow(textRenderer, lines.get(i), 0, i * 9, WHITE);
            } finally { ctx.getMatrices().pop(); }
        }
    }

    @Override public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        if (!fits()) return;
        NativeUi.sprite(ctx, "common/back_button_icon", left + W - 19, top + 167, 11, 6, 0, 0, 21, 11, 21, 11);
        var item = pokemon.heldItem();
        if (!item.isEmpty() && mx >= left + 3 && mx < left + 19 && my >= top + 104 && my < top + 120) {
            ctx.drawTooltip(textRenderer, item.getName(), mx, my);
        }
    }
}
