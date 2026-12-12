package dev.pokeshare.client;

import com.cobblemon.mod.common.api.moves.Move;
import com.cobblemon.mod.common.api.mark.Mark;
import com.cobblemon.mod.common.client.gui.summary.widgets.ModelWidget;
import com.cobblemon.mod.common.client.gui.summary.widgets.screens.info.InfoWidget;
import com.cobblemon.mod.common.client.gui.summary.widgets.screens.stats.StatWidget;
import com.cobblemon.mod.common.pokemon.Pokemon;
import dev.pokeshare.SnapshotPayload;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import java.util.List;

/** Detached inspection UI. Never calls Summary, store APIs, or any mutation packet. */
public final class SharedPokemonScreen extends Screen {
    private final SnapshotPayload packet;
    private final Pokemon pokemon;
    private int tab,statTab,markPage;
    private int left,top;
    private StatWidget stats;
    private static final int W=256,H=194;
    private static final int WHITE=0xFFEEEEEE;
    SharedPokemonScreen(SnapshotPayload packet) {
        super(Text.translatable("pokeshare.screen.title")); this.packet=packet;this.pokemon=packet.pokemon();
    }
    @Override protected void init() { rebuild(); }
    private void rebuild() {
        clearChildren();stats=null;
        left=(width-W)/2;top=(height-H)/2;
        if(width<W+4||height<H+4) {
            addDrawableChild(ButtonWidget.builder(Text.translatable("gui.back"),b->close()).dimensions(Math.max(2,width/2-40),Math.max(2,height/2+12),80,20).build());return;
        }
        String[] tabs={"info","moves","stats","marks"};
        for(int i=0;i<4;i++) {
            final int t=i;
            ButtonWidget b=ButtonWidget.builder(Text.translatable("pokeshare.tab."+tabs[i]),button->{if(stats!=null)statTab=stats.getStatTabIndex();tab=t;rebuild();})
                    .dimensions(left+4+i*62,top+4,62,20).build();
            b.active=tab!=i;addDrawableChild(b);
        }
        ModelWidget model=HoverCard.model(pokemon,left+16,top+45);
        // Draw only, so the model cannot receive clicks or keyboard input.
        addDrawable(model);
        if(tab==0) addDrawable(new InfoWidget(left+114,top+27,pokemon));
        if(tab==2) {stats=new StatWidget(left+114,top+27,pokemon,statTab);addDrawableChild(stats);}
        if(tab==3 && pokemon.getMarks().size()>8) {
            addDrawableChild(ButtonWidget.builder(Text.literal("<"),b->{markPage=Math.max(0,markPage-1);rebuild();}).dimensions(left+116,top+153,22,18).build());
            addDrawableChild(ButtonWidget.builder(Text.literal(">"),b->{markPage=Math.min((pokemon.getMarks().size()-1)/8,markPage+1);rebuild();}).dimensions(left+224,top+153,22,18).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.back"),b->close()).dimensions(left+180,top+174,68,16).build());
    }
    @Override public boolean shouldPause(){return false;}
    @Override public void renderBackground(DrawContext ctx,int mx,int my,float delta) {
        // Screen.render draws registered widgets after this background pass.
        super.renderBackground(ctx,mx,my,delta);
        if(width<W+4||height<H+4) {
            ctx.drawCenteredTextWithShadow(textRenderer,Text.translatable("pokeshare.hover.small"),width/2,height/2-12,WHITE);return;
        }
        ctx.fill(left,top,left+W,top+H,0xFF34363A);ctx.drawBorder(left,top,W,H,0xFF999B9F);
        ctx.fill(left+4,top+27,left+110,top+171,0xFF48494E);
        ctx.fill(left+8,top+42,left+106,top+115,0xFF24262A);
        String name=pokemon.getDisplayName(false).getString()+(pokemon.getShiny()?" ★":"");
        ctx.drawTextWithShadow(textRenderer,textRenderer.trimToWidth(name,98),left+8,top+31,WHITE);
        ctx.drawTextWithShadow(textRenderer,Text.translatable("pokeshare.level",pokemon.getLevel()),left+8,top+118,WHITE);
        ctx.drawTextWithShadow(textRenderer,textRenderer.trimToWidth(packet.owner(),96),left+8,top+130,0xFFC6D2DE);
        var item=pokemon.heldItem();
        if(!item.isEmpty()) {ctx.drawItem(item,left+8,top+146);ctx.drawTextWithShadow(textRenderer,textRenderer.trimToWidth(item.getName().getString(),74),left+28,top+151,WHITE);}
        ctx.drawTextWithShadow(textRenderer,Text.translatable("pokeshare.screen.readonly"),left+5,top+180,0xFFC1D9CE);
        if(tab==1)renderMoves(ctx,mx,my);
        if(tab==3)renderMarks(ctx);
    }
    private void renderMoves(DrawContext ctx,int mx,int my) {
        int x=left+114,y=top+27;
        ctx.fill(x,y,x+134,y+146,0xFF292A2E);
        List<Move> moves=pokemon.getMoveSet().getMoves();
        for(int i=0;i<Math.min(4,moves.size());i++) {
            Move m=moves.get(i);int rowY=y+4+i*34;
            int color=0xFF000000|(m.getType().getPrimaryColor()&0xFFFFFF);
            ctx.fill(x+3,rowY,x+131,rowY+30,color);
            ctx.fill(x+5,rowY+2,x+129,rowY+28,0xB0222222);
            ctx.drawTextWithShadow(textRenderer,textRenderer.trimToWidth(m.getDisplayName().getString(),120),x+7,rowY+4,WHITE);
            ctx.drawTextWithShadow(textRenderer,"PP "+m.getCurrentPp()+"/"+m.getMaxPp()+"  P "+(int)m.getPower()+"  A "+(int)m.getAccuracy(),x+7,rowY+16,WHITE);
        }
    }
    private void renderMarks(DrawContext ctx) {
        int x=left+114,y=top+27;ctx.fill(x,y,x+134,y+146,0xFF292A2E);
        List<Mark> marks=pokemon.getMarks().stream().sorted(java.util.Comparator.comparing(Mark::getSortOrder)).toList();
        if(marks.isEmpty())ctx.drawTextWithShadow(textRenderer,Text.translatable("pokeshare.marks.empty"),x+5,y+8,WHITE);
        for(int i=0;i<8 && markPage*8+i<marks.size();i++) {
            Mark m=marks.get(markPage*8+i);
            // Mark has two JVM getName methods with different return types; use its unambiguous identifier here.
            String name=m.getIdentifier().getPath();
            if(m.equals(pokemon.getActiveMark()))name="★ "+name;
            ctx.drawTextWithShadow(textRenderer,textRenderer.trimToWidth(name,124),x+5,y+6+i*14,WHITE);
        }
    }
}
