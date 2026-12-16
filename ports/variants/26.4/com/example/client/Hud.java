package com.example.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.example.client.ExampleModClient.Settings;

final class Hud {
    private static Arc playArc,previewArc;
    private static final ItemStack PEARL=new ItemStack(Items.ENDER_PEARL),EMPTY_ARROW=new ItemStack(Items.ARROW);
    static String count="0";
    static ItemStack ammo;

    private static Object world,local;
    private static int previousCount=-1;
    static void tick(Minecraft mc,Settings s){
        var p=mc.player;
        if(world!=mc.level||local!=p){
            Tracking.clear();world=mc.level;local=p;
        }
        ammo=null;
        if(p==null||p.isSpectator()){Tracking.clear();return;}
        if(!mc.isPaused()&&s.tracker)Tracking.tick();
        if(!s.enabled||!s.arrowIndicator)return;
        ItemStack a=p.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND),b=p.getItemInHand(net.minecraft.world.InteractionHand.OFF_HAND);
        ItemStack held=(a.is(Items.BOW)||a.is(Items.CROSSBOW))?a:b;
        if(!held.is(Items.BOW)&&!held.is(Items.CROSSBOW))return;
        ItemStack selected=p.getProjectile(held);
        if(!selected.isEmpty()&&!selected.is(net.minecraft.tags.ItemTags.ARROWS))return;
        ammo=selected.isEmpty()?EMPTY_ARROW:selected;
        int n=0;
        if(!selected.isEmpty()){
            boolean real=selected==a||selected==b;
            for(int i=0;i<36&&!real;i++)real=p.getInventory().getItem(i)==selected;
            if(real)n=Math.min(64,selected.getCount());
        }
        if(previousCount!=n){count=Integer.toString(n);previousCount=n;}
    }
    static void render(GuiGraphicsExtractor g,Minecraft mc,Settings s,float partial){
        float cooldown=s.pearl?mc.player.getCooldowns().getCooldownPercent(PEARL,partial):0;
        if(cooldown>0)ring(g,s,g.guiWidth()/2f,g.guiHeight()/2f,cooldown,1);
    }
    static void tracker(GuiGraphicsExtractor g,Minecraft mc,Settings s){
        if(mc.player==null||mc.gui.hud.isHidden()||mc.gui.screen() instanceof ExampleModClient.Editor)return;
        if(!s.tracker||Tracking.clock.lines.isEmpty()||s.trackerAlpha==0)return;
        var lines=Tracking.clock.lines;
        float z=s.trackerSize/100f;
        int w=0;
        if(s.trackerX!=0)for(int i=0;i<lines.size();i++)w=Math.max(w,mc.font.width(lines.get(i).text));
        float startX=5+Math.max(0,g.guiWidth()-10-w*z)*s.trackerX/100f;
        float startY=5+Math.max(0,g.guiHeight()-10-lines.size()*11*z)*s.trackerY/100f;
        g.pose().pushMatrix();g.pose().translate(startX,startY);g.pose().scale(z,z);
        for(int i=0;i<lines.size()&&startY+i*11*z<g.guiHeight()-5;i++)
            g.text(mc.font,lines.get(i).text,0,i*11,(s.trackerAlpha*255/100<<24)|s.trackerColor,true);
        g.pose().popMatrix();
    }
    static void ring(GuiGraphicsExtractor g,Settings s,float x,float y,float remaining,float zoom){
        if(remaining<=0)return;
        boolean preview=zoom!=1;
        float density=preview?2f:Minecraft.getInstance().getWindow().getGuiScale();
        int r=Math.max(3,Math.round(10*density*s.ringSize/100f));
        Arc a=preview?previewArc:playArc;
        if(a==null||a.radius!=r){
            a=new Arc(r);
            if(preview)previewArc=a;else playArc=a;
        }
        int end=a.length(remaining);
        int color=s.pearlCustom?0xff000000|s.ring:0xffffffff;
        g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(zoom/density,zoom/density);
        // Each sampled pixel is drawn once. Overlapping invert passes cancel out.
        for(int i=0;i<end;){
            int l=a.x[i],t=a.y[i],right=l+1,b=t+1;
            i++;
            while(i<end&&a.y[i]==t&&(a.x[i]==right||a.x[i]==l-1)){
                if(a.x[i]==right)right++;else l--;i++;
            }
            if(right==l+1)while(i<end&&a.x[i]==l&&(a.y[i]==b||a.y[i]==t-1)){
                if(a.y[i]==b)b++;else t--;i++;
            }
            ExampleModClient.rect(g,l,t,right,b,color,!s.pearlCustom);
        }
        g.pose().popMatrix();
    }
}
