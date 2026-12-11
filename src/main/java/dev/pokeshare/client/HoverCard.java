package dev.pokeshare.client;

import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.client.gui.summary.widgets.ModelWidget;
import com.cobblemon.mod.common.pokemon.Pokemon;
import dev.pokeshare.SnapshotPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.util.UUID;

/** Read-only hover: no widgets are registered as input targets. */
final class HoverCard {
    static final Stats[] STATS = {Stats.HP,Stats.ATTACK,Stats.DEFENCE,Stats.SPEED,Stats.SPECIAL_DEFENCE,Stats.SPECIAL_ATTACK};
    static final int WHITE=0xFFEEEEEE, RED=0xFFFF6262, BLUE=0xFF759CFF;
    private UUID displayed;
    private ModelWidget model;
    private boolean modelFailed;
    void reset() { displayed=null; model=null; modelFailed=false; }
    static int natureColor(Pokemon p, Stats stat) {
        var nature=p.getEffectiveNature();
        if (nature.getIncreasedStat()==stat && nature.getDecreasedStat()!=stat) return RED;
        if (nature.getDecreasedStat()==stat && nature.getIncreasedStat()!=stat) return BLUE;
        return WHITE;
    }
    static ModelWidget model(Pokemon p,int x,int y) {
        return new ModelWidget(x,y,66,66,p.asRenderablePokemon(),2F,325F,-10D,false,false,13);
    }
    void render(DrawContext ctx,MinecraftClient client,Screen screen,SnapshotPayload packet,int mx,int my,float delta) {
        final int w=300,h=151;
        if(screen.width<w+4 || screen.height<h+4) {
            ctx.drawTooltip(client.textRenderer, Text.translatable("pokeshare.hover.small"),mx,my);return;
        }
        int x=Math.max(2,Math.min(mx+12,screen.width-w-2));
        int y=Math.max(2,Math.min(my-h-8,screen.height-h-2));
        if(!packet.shareId().equals(displayed)) { reset(); displayed=packet.shareId(); }
        Pokemon p=packet.pokemon(); TextRenderer font=client.textRenderer;
        ctx.getMatrices().push(); ctx.getMatrices().translate(0,0,320);
        try {
            ctx.fill(x,y,x+w,y+h,0xFF202228);
            ctx.drawBorder(x,y,w,h,0xFF909398);
            ctx.fill(x+1,y+1,x+w-1,y+17,0xFF42454B);
            String name=p.getDisplayName(false).getString()+(p.getShiny()?" ★":"")+"  "+Text.translatable("pokeshare.level",p.getLevel()).getString();
            ctx.drawTextWithShadow(font,font.trimToWidth(name,w-12),x+6,y+5,WHITE);
            ctx.fill(x+5,y+21,x+73,y+91,0xFF15171A);
            if(!modelFailed) {
                try {
                    if(model==null) model=model(p,x+6,y+23);
                    model.setX(x+6); model.setY(y+23);
                    model.render(ctx,-1000,-1000,delta);
                } catch(RuntimeException ex) {
                    modelFailed=true;
                    dev.pokeshare.PokeShare.LOG.warn("Hover model could not render",ex);
                }
            }
            String owner=font.trimToWidth(packet.owner(),70);
            ctx.drawTextWithShadow(font,owner,x+5,y+94,0xFFB8C0CB);
            radar(ctx,font,p,x+126,y+76,true);
            radar(ctx,font,p,x+238,y+76,false);
            String ability=Text.translatable(p.getAbility().getDisplayName()).getString();
            String types=p.getPrimaryType().getDisplayName().getString();
            if(p.getSecondaryType()!=null) types+=" / "+p.getSecondaryType().getDisplayName().getString();
            ctx.drawTextWithShadow(font,font.trimToWidth(types+"  •  "+ability,w-12),x+5,y+120,WHITE);
            ctx.drawTextWithShadow(font,Text.translatable("pokeshare.hover.click"),x+5,y+137,0xFFB8C0CB);
        } finally { ctx.getMatrices().pop(); }
    }
    private static void radar(DrawContext ctx,TextRenderer font,Pokemon p,int cx,int cy,boolean iv) {
        int max=iv?31:252;
        int color=iv?0xFF5CC6D8:0xFFFFC363;
        int[] vx=new int[6],vy=new int[6];
        for(int ring=1;ring<=3;ring++) {
            int[] rx=new int[6],ry=new int[6];
            for(int i=0;i<6;i++) { double a=i*Math.PI/3; rx[i]=cx+(int)Math.round(Math.sin(a)*ring*9); ry[i]=cy-(int)Math.round(Math.cos(a)*ring*9); }
            for(int i=0;i<6;i++) line(ctx,rx[i],ry[i],rx[(i+1)%6],ry[(i+1)%6],0xFF52565F);
            if(ring==3) for(int i=0;i<6;i++)line(ctx,cx,cy,rx[i],ry[i],0xFF52565F);
        }
        ctx.drawCenteredTextWithShadow(font,(iv?"IV "+p.getIvs().total()+"/186":"EV "+p.getEvs().total()+"/510"),cx,cy-55,color);
        for(int i=0;i<6;i++) {
            double a=i*Math.PI/3;
            int value=(iv?p.getIvs():p.getEvs()).getOrDefault(STATS[i]);
            double radius=27*Math.max(0,Math.min(max,value))/max;
            vx[i]=cx+(int)Math.round(Math.sin(a)*radius); vy[i]=cy-(int)Math.round(Math.cos(a)*radius);
            int lx=cx+(int)Math.round(Math.sin(a)*38),ly=cy-(int)Math.round(Math.cos(a)*36)-4;
            String[] keys={"hp","atk","def","spe","spd","spa"};
            String label=Text.translatable("pokeshare.stat."+keys[i]).getString()+" "+value;
            ctx.drawCenteredTextWithShadow(font,label,lx,ly,natureColor(p,STATS[i]));
        }
        for(int i=0;i<6;i++)line(ctx,vx[i],vy[i],vx[(i+1)%6],vy[(i+1)%6],color);
        for(int i=0;i<6;i++)ctx.fill(vx[i]-1,vy[i]-1,vx[i]+2,vy[i]+2,color);
    }
    private static void line(DrawContext ctx,int x,int y,int x2,int y2,int color) {
        int dx=Math.abs(x2-x),sx=x<x2?1:-1,dy=-Math.abs(y2-y),sy=y<y2?1:-1,err=dx+dy;
        while(true) { ctx.fill(x,y,x+1,y+1,color); if(x==x2&&y==y2)break; int e=2*err; if(e>=dy){err+=dy;x+=sx;}if(e<=dx){err+=dx;y+=sy;} }
    }
}
