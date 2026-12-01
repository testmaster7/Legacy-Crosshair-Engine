package com.example.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.slf4j.LoggerFactory;
import java.awt.Color;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public class ExampleModClient implements ClientModInitializer {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("legacy-crosshair-engine.json");
    private static final ResourceLocation VANILLA = ResourceLocation.withDefaultNamespace("hud/crosshair");
    private static final ResourceLocation HEADER = ResourceLocation.fromNamespaceAndPath("legacy-crosshair-engine", "textures/gui/legacy_header.png");
    private static final String[] SHAPES = {"Vanilla", "Cross", "Dot", "Vanilla+", "Draw"};
    private static final String[] MODES = {"Vanilla adaptive", "Custom color", "Rainbow"};
    private static final int N = 17;
    private static Store store = new Store();
    static class Settings {
        boolean enabled = true;
        boolean target = false;
        boolean arrowIndicator = false;
        int shape = 0, size = 100, opacity = 100, mode = 0;
        int color = 0xFFFFFF, targetColor = 0xFF4040;
        boolean[] pixels = new boolean[N*N];
        Settings copy() {
            Settings s = new Settings();
            s.enabled=enabled; s.target=target; s.arrowIndicator=arrowIndicator; s.shape=shape; s.size=size;
            s.opacity=opacity; s.mode=mode; s.color=color; s.targetColor=targetColor;
            s.pixels=pixels.clone(); return s;
        }
        void validate() {
            shape=Math.max(0,Math.min(4,shape)); mode=Math.max(0,Math.min(2,mode));
            size=Math.max(10,Math.min(150,Math.round(size/5f)*5));
            opacity=Math.max(0,Math.min(100,opacity)); color &= 0xFFFFFF; targetColor &= 0xFFFFFF;
            if(pixels==null || pixels.length!=N*N) pixels=new boolean[N*N];
        }
    }
    static class Store {
        Settings active = new Settings();
        Settings[] profiles = new Settings[5];
        int accent = 0xA855F7;
    }
    static void load() {
        try {
            if(Files.exists(CONFIG)) {
                Store candidate=GSON.fromJson(Files.readString(CONFIG),Store.class);
                if(candidate!=null && candidate.active!=null) {
                    candidate.active.validate();
                    if(candidate.profiles==null || candidate.profiles.length!=5) candidate.profiles=new Settings[5];
                    for(Settings s:candidate.profiles) if(s!=null) s.validate();
                    store=candidate;
                }
            }
        } catch(Exception ex) { LoggerFactory.getLogger("LegacyCrosshair").warn("Could not load settings",ex); }
    }
    static boolean save() {
        try { Files.createDirectories(CONFIG.getParent()); Files.writeString(CONFIG,GSON.toJson(store)); return true; }
        catch(Exception ex) { LoggerFactory.getLogger("LegacyCrosshair").warn("Could not save settings",ex); return false; }
    }
    @Override public void onInitializeClient() {
        load();
        KeyMapping key=KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "Open Legacy Crosshair Engine", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, KeyMapping.CATEGORY_MISC));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while(key.consumeClick()) if(mc.player!=null && mc.screen==null) mc.setScreen(new Editor());
        });
    }
    private static boolean isTarget(Minecraft mc, Settings s) {
        return s.target && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Player;
    }
    private static boolean shouldOverride(Minecraft mc, Settings s) {
        return s.enabled && mc.player!=null && !mc.player.isSpectator()
                && mc.options.getCameraType().isFirstPerson()
                && !(s.shape==0 && s.mode==0 && s.size==100 && s.opacity==100 && !isTarget(mc,s));
    }
    // Called by the 1.21 GUI mixin in place of the newer HUD element registry.
    public static boolean renderCustomCrosshair(GuiGraphics g) {
        Minecraft mc=Minecraft.getInstance(); Settings s=store.active;
        if(!shouldOverride(mc,s)) return false;
        draw(g,g.guiWidth()/2f,g.guiHeight()/2f,s,1f,isTarget(mc,s),false);
        if(s.arrowIndicator) drawArrowIndicator(g,mc);
        return true;
    }
    public static void afterVanillaCrosshair(GuiGraphics g) {
        Minecraft mc=Minecraft.getInstance(); Settings s=store.active;
        if(s.enabled && s.arrowIndicator && !shouldOverride(mc,s)) drawArrowIndicator(g,mc);
    }
    static void drawArrowIndicator(GuiGraphics g, Minecraft mc) {
        if(mc.player==null || mc.player.isSpectator() || mc.screen!=null
                || !mc.options.getCameraType().isFirstPerson()) return;
        Player player=mc.player;
        ItemStack held=player.getMainHandItem();
        if(!held.is(Items.BOW) && !held.is(Items.CROSSBOW)) held=player.getOffhandItem();
        if(!held.is(Items.BOW) && !held.is(Items.CROSSBOW)) return;
        ItemStack selected=player.getProjectile(held);
        if(!selected.isEmpty() && !selected.is(ItemTags.ARROWS)) return;
        int count=0;
        if(!selected.isEmpty()) {
            boolean real=selected==player.getOffhandItem() || selected==player.getMainHandItem();
            var inv=player.getInventory();
            for(int i=0;!real && i<Math.min(36,inv.getContainerSize());i++) real=inv.getItem(i)==selected;
            if(real) count=Math.min(64,selected.getCount());
        } else selected=new ItemStack(Items.ARROW);
        g.pose().pushPose();
        g.pose().translate(g.guiWidth()/2f+4f,g.guiHeight()/2f+3f,0);
        g.pose().scale(0.65f,0.65f,1);
        g.renderItem(selected,0,0);
        g.drawString(mc.font,Integer.toString(count),16,5,0xFFFFFFFF,false);
        g.pose().popPose();
    }
    static int tint(Settings s,boolean target) {
        int rgb=target?s.targetColor:s.mode==2?(Color.HSBtoRGB((System.currentTimeMillis()%5000)/5000f,1,1)&0xFFFFFF):s.mode==0?0xFFFFFF:s.color;
        return (Math.round(s.opacity*255/100f)<<24)|rgb;
    }
    static void draw(GuiGraphics g,float x,float y,Settings s,float zoom,boolean target,boolean preview) {
        if(s.opacity==0) return;
        float factor=s.size/100f*zoom;
        int c=tint(s,target);
        boolean invert=s.mode==0 && !target && !preview;
        g.pose().pushPose();
        g.pose().translate(x,y,0); g.pose().scale(factor,factor,1); g.pose().translate(-0.5f,-0.5f,0);
        if(s.shape==0) {
            g.flush();
            RenderSystem.enableBlend();
            try {
                float a=(c>>>24)/255f;
                if(invert) {
                    RenderSystem.blendFuncSeparate(GL11.GL_ONE_MINUS_DST_COLOR,GL11.GL_ONE_MINUS_SRC_COLOR,GL11.GL_ONE,GL11.GL_ZERO);
                    g.setColor(a,a,a,1);
                } else {
                    RenderSystem.defaultBlendFunc();
                    g.setColor((c>>16&255)/255f,(c>>8&255)/255f,(c&255)/255f,a);
                }
                g.blitSprite(VANILLA,-7,-7,15,15);
            } finally {
                g.setColor(1,1,1,1);
                RenderSystem.defaultBlendFunc();
                RenderSystem.disableBlend();
            }
        } else if(s.shape==4) {
            for(int row=0;row<N;row++) {
                int col=0;
                while(col<N) {
                    if(!s.pixels[row*N+col]) { col++; continue; }
                    int start=col;
                    while(col<N && s.pixels[row*N+col]) col++;
                    rect(g,start-8,row-8,col-8,row-7,c,invert);
                }
            }
        } else if(s.shape==2) {
            rect(g,-1,-1,2,2,c,invert);
        } else {
            rect(g,-7,0,-2,1,c,invert); rect(g,3,0,8,1,c,invert);
            rect(g,0,-7,1,-2,c,invert); rect(g,0,3,1,8,c,invert);
            if(s.shape==3) rect(g,0,0,1,1,c,invert);
        }
        g.pose().popPose();
    }
    static void rect(GuiGraphics g,int x,int y,int x2,int y2,int c,boolean invert) {
        if(!invert) { g.fill(x,y,x2,y2,c); return; }
        g.flush();
        int strength=c>>>24;
        var matrix=g.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.disableDepthTest();
        try {
            RenderSystem.blendFuncSeparate(GL11.GL_ONE_MINUS_DST_COLOR,GL11.GL_ONE_MINUS_SRC_COLOR,GL11.GL_ONE,GL11.GL_ZERO);
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferBuilder b=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR);
            b.addVertex(matrix,x,y2,0).setColor(strength,strength,strength,255);
            b.addVertex(matrix,x2,y2,0).setColor(strength,strength,strength,255);
            b.addVertex(matrix,x2,y,0).setColor(strength,strength,strength,255);
            b.addVertex(matrix,x,y,0).setColor(strength,strength,strength,255);
            BufferUploader.drawWithShader(b.buildOrThrow());
        } finally {
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.enableDepthTest();
        }
    }
    static class Editor extends Screen {
        static final int W=900,H=510;
        static final int WHITE=0xFFF4EDFF,MUTED=0xFFB8A9CC,GOLD=0xFFFFD485;
        static final int TRACK_X=638,TRACK_W=210;
        static final int GRID=17,CELL=14,GRID_X=331,GRID_Y=117;
        Settings draft=store.active.copy();
        int tab=0, drag=0, lastX=-1,lastY=-1;
        boolean popup=false, paint=true, previewTarget=false;
        boolean[] beforeDraw;
        float h=0,s=0,v=1;
        String status="Ready";
        int accent=store.accent;
        Editor(){super(Component.literal("Legacy Crosshair Engine")); syncColor();}
        float scale(){return Math.min(width/(float)W,height/(float)H);}
        float ox(){return (width-W*scale())/2;}
        float oy(){return (height-H*scale())/2;}
        double vx(double x){return (x-ox())/scale();}
        double vy(double y){return (y-oy())/scale();}
        int ac(){return 0xFF000000|accent;}
        int activeColor(){return tab==2?draft.targetColor:draft.color;}
        void syncColor(){int c=activeColor(); float[] hsv=Color.RGBtoHSB(c>>16&255,c>>8&255,c&255,null); h=hsv[0];s=hsv[1];v=hsv[2];}
        void setColor(){int c=Color.HSBtoRGB(h,s,v)&0xFFFFFF; if(tab==2)draft.targetColor=c;else{draft.color=c;draft.mode=1;}}
        static float clamp(double n){return (float)Math.max(0,Math.min(1,n));}
        boolean hit(double x,double y,int a,int b,int w,int h){return x>=a&&x<a+w&&y>=b&&y<b+h;}
        void rounded(GuiGraphics g,int x,int y,int w,int h,int r,int color){
            g.fill(x+r,y,x+w-r,y+h,color); g.fill(x,y+r,x+r,y+h-r,color);g.fill(x+w-r,y+r,x+w,y+h-r,color);
            for(int i=0;i<r;i++){int inset=r-(int)Math.floor(Math.sqrt(r*r-(r-i-0.5)*(r-i-0.5)));g.fill(x+inset,y+i,x+r,y+i+1,color);g.fill(x+w-r,y+i,x+w-inset,y+i+1,color);g.fill(x+inset,y+h-i-1,x+r,y+h-i,color);g.fill(x+w-r,y+h-i-1,x+w-inset,y+h-i,color);}
        }
        void panel(GuiGraphics g,int x,int y,int w,int h){rounded(g,x,y,w,h,9,0xFF52396D);rounded(g,x+1,y+1,w-2,h-2,8,0xFF1B1428);}
        void text(GuiGraphics g,String t,int x,int y,int c){g.drawString(font,t,x,y,c);}
        void title(GuiGraphics g,String t,int x,int y){g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(1.4f,1.4f,1);text(g,t,0,0,GOLD);g.pose().popPose();}
        void button(GuiGraphics g,String t,int x,int y,int w,int h,boolean on){rounded(g,x,y,w,h,6,on?ac():0xFF59466B);rounded(g,x+1,y+1,w-2,h-2,5,on?0xFF50316F:0xFF262033);g.drawCenteredString(font,t,x+w/2,y+(h-8)/2,WHITE);}
        void toggle(GuiGraphics g,String label,int x,int y,boolean on){text(g,label,x,y+5,WHITE);rounded(g,814,y,38,19,9,on?ac():0xFF4D4459);rounded(g,on?834:816,y+2,16,15,7,WHITE);}
        void slider(GuiGraphics g,String label,int y,int value,int min,int max){text(g,label,506,y-3,WHITE);String val=value+"%";text(g,val,858-font.width(val),y-3,MUTED);int pos=TRACK_X+Math.round((value-min)/(float)(max-min)*TRACK_W);rounded(g,TRACK_X,y+13,TRACK_W,6,3,0xFF494253);if(pos>TRACK_X)g.fill(TRACK_X,y+13,pos,y+19,ac());rounded(g,pos-6,y+10,12,12,6,WHITE);}
        void picker(GuiGraphics g,int y){
            int x=514,sz=112;
            for(int i=0;i<48;i++){int a=x+i*sz/48,b=x+(i+1)*sz/48;int top=Color.HSBtoRGB(h,i/47f,1);g.fillGradient(a,y,b,y+sz,top,0xFF000000);}
            for(int i=0;i<48;i++){int a=y+i*sz/48,b=y+(i+1)*sz/48;g.fill(x+sz+9,a,x+sz+23,b,Color.HSBtoRGB(i/48f,1,1));}
            int px=x+Math.round(s*(sz-1)),py=y+Math.round((1-v)*(sz-1));g.fill(px-3,py-3,px+4,py+4,WHITE);g.fill(px-2,py-2,px+3,py+3,0xFF17131D);
            int hy=y+Math.round(h*(sz-1));g.fill(x+sz+7,hy-1,x+sz+25,hy+2,WHITE);
            int c=activeColor();text(g,String.format("HEX  #%06X",c),665,y+8,WHITE);rounded(g,665,y+26,180,34,6,0xFF514260);rounded(g,668,y+29,174,28,4,0xFF000000|c);
            text(g,"R "+(c>>16&255)+"   G "+(c>>8&255)+"   B "+(c&255),665,y+72,MUTED);
            text(g,"Drag to choose any color",665,y+91,MUTED);
        }
        @Override public void render(GuiGraphics g,int mx,int my,float delta){
            if(drag!=0){if(GLFW.glfwGetMouseButton(Minecraft.getInstance().getWindow().getWindow(),GLFW.GLFW_MOUSE_BUTTON_LEFT)==GLFW.GLFW_PRESS) update(vx(mx),vy(my));else endDrag();}
            g.fillGradient(0,0,width,height,0xFF100B18,0xFF231234);
            g.pose().pushPose();g.pose().translate(ox(),oy(),0);g.pose().scale(scale(),scale(),1);
            panel(g,12,10,876,50);
            g.pose().pushPose();g.pose().translate(23,13,0);g.pose().scale(0.49f,0.49f,1);
            g.flush();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
            g.blit(HEADER,0,0,0f,0f,662,89,662,89);
            RenderSystem.disableBlend();g.pose().popPose();
            String[] tabs={"Editor","Profiles","Combat","Theme"};for(int i=0;i<4;i++)button(g,tabs[i],472+i*100,21,92,28,tab==i);
            panel(g,12,70,466,385);title(g,"Preview",25,82);button(g,previewTarget?"Target preview":"Normal preview",327,78,137,24,previewTarget);
            rounded(g,24,112,442,273,7,0xFF100E19);
            for(int x=35;x<461;x+=16)g.fill(x,118,x+1,379,0xFF211B2D);
            for(int y=119;y<379;y+=16)g.fill(30,y,460,y+1,0xFF211B2D);
            Settings p=draft;if(!draft.enabled){p=new Settings();}draw(g,245,248,p,3f,previewTarget&&p.target,true);
            text(g,"Quick Presets",25,397,WHITE);for(int i=0;i<5;i++)button(g,SHAPES[i],25+i*88,413,82,30,draft.shape==i);
            panel(g,490,70,398,385);
            if(tab==0){title(g,"Crosshair settings",506,84);toggle(g,"Enable custom crosshair",506,113,draft.enabled);
                text(g,"Color mode",506,147,MUTED);button(g,MODES[draft.mode],640,138,212,25,true);
                slider(g,"Crosshair size",181,draft.size,10,150);slider(g,"Opacity",219,draft.opacity,0,100);
                title(g,"Color",506,261);picker(g,286);text(g,"Choose a color to switch to Custom mode.",514,414,MUTED);
            }else if(tab==1){title(g,"Saved profiles",506,84);text(g,"Save the current draft or load a saved slot.",506,111,MUTED);
                for(int i=0;i<5;i++){int y=140+i*53;rounded(g,506,y,364,44,6,0xFF251C34);text(g,"Profile "+(i+1),516,y+8,WHITE);text(g,store.profiles[i]==null?"Empty":SHAPES[store.profiles[i].shape]+" / "+store.profiles[i].size+"%",516,y+23,MUTED);button(g,"Save",663,y+9,57,26,false);button(g,"Load",724,y+9,57,26,false);button(g,"Delete",785,y+9,75,26,false);}
            }else if(tab==2){title(g,"Combat indicators",506,84);toggle(g,"Player target highlight",506,119,draft.target);text(g,"Uses the normal Minecraft targeting result.",506,153,MUTED);text(g,"No extended reach or extra detection.",506,168,MUTED);title(g,"Target color",506,197);picker(g,225);button(g,previewTarget?"Show normal preview":"Test target color",514,360,338,27,previewTarget);
                toggle(g,"Arrow indicator",506,400,draft.arrowIndicator);
                text(g,"Show selected arrows while holding a bow or crossbow.",506,429,MUTED);
            }else{title(g,"Interface theme",506,84);text(g,"Accent color",506,115,MUTED);int[] a={0xA855F7,0xE84CA5,0xFF5555,0x00C9EE,0x40D58D,0xFFC94C};for(int i=0;i<a.length;i++){int x=514+i*56;rounded(g,x,139,37,37,18,accent==a[i]?WHITE:0xFF514260);rounded(g,x+3,142,31,31,15,0xFF000000|a[i]);}text(g,"Theme is saved with Apply or Save.",506,201,MUTED);}
            text(g,status,20,478,0xFF60DF9F);button(g,"Reset",548,466,100,31,false);button(g,"Save",659,466,100,31,false);button(g,"Apply",770,466,118,31,true);
            if(popup){g.flush();g.pose().pushPose();g.pose().translate(0,0,200);drawPopup(g);g.flush();g.pose().popPose();}
            g.pose().popPose();
        }
        void drawPopup(GuiGraphics g){g.fill(0,0,W,H,0xA0000000);panel(g,310,78,280,333);title(g,"Draw Crosshair",325,91);
            for(int r=0;r<GRID;r++)for(int c=0;c<GRID;c++){int x=GRID_X+c*CELL,y=GRID_Y+r*CELL;g.fill(x,y,x+CELL,y+CELL,(r+c)%2==0?0xFF48414F:0xFF2A2534);if(draft.pixels[r*N+c])g.fill(x,y,x+CELL,y+CELL,0xFF000000|draft.color);}
            text(g,"Drag to paint or erase. Click a filled cell to erase.",322,361,MUTED);button(g,"Clear",322,376,76,24,false);button(g,"Cancel",405,376,76,24,false);button(g,"Done",488,376,88,24,true);}
        void openDraw(){beforeDraw=draft.pixels.clone();popup=true;}
        void endDrag(){drag=0;lastX=lastY=-1;}
        void update(double x,double y){switch(drag){case 1 -> draft.size=10+5*Math.round(clamp((x-TRACK_X)/TRACK_W)*28);case 2 -> draft.opacity=Math.round(clamp((x-TRACK_X)/TRACK_W)*100);case 3 -> {int py=tab==2?225:286;s=clamp((x-514)/111);v=1-clamp((y-py)/111);setColor();}case 4 -> {int py=tab==2?225:286;h=clamp((y-py)/111);setColor();}case 5 -> paintAt(x,y);default -> {}}}
        void paintAt(double x,double y){if(!hit(x,y,GRID_X,GRID_Y,GRID*CELL,GRID*CELL)){lastX=lastY=-1;return;}int a=(int)(x-GRID_X)/CELL,b=(int)(y-GRID_Y)/CELL;if(lastX<0){lastX=a;lastY=b;}int dx=Math.abs(a-lastX),dy=Math.abs(b-lastY),steps=Math.max(dx,dy);for(int i=0;i<=steps;i++){float t=steps==0?0:i/(float)steps;int cx=Math.round(lastX+(a-lastX)*t),cy=Math.round(lastY+(b-lastY)*t);draft.pixels[cy*N+cx]=paint;}lastX=a;lastY=b;}
        void capture(int id,double x,double y){drag=id;update(x,y);}
        void commit(boolean close){store.active=draft.copy();store.accent=accent;boolean ok=save();status=ok?"Saved and applied":"Applied; disk save failed";if(close&&ok)onClose();}
        @Override public boolean mouseClicked(double mx,double my,int button){if(button!=0)return super.mouseClicked(mx,my,button);double x=vx(mx),y=vy(my);
            if(popup){if(hit(x,y,GRID_X,GRID_Y,GRID*CELL,GRID*CELL)){int a=(int)(x-GRID_X)/CELL,b=(int)(y-GRID_Y)/CELL;paint=!draft.pixels[b*N+a];capture(5,x,y);}else if(hit(x,y,322,376,76,24))Arrays.fill(draft.pixels,false);else if(hit(x,y,405,376,76,24)){draft.pixels=beforeDraw;popup=false;}else if(hit(x,y,488,376,88,24)){draft.shape=4;popup=false;}return true;}
            for(int i=0;i<4;i++)if(hit(x,y,472+i*100,21,92,28)){tab=i;endDrag();syncColor();return true;}
            if(hit(x,y,327,78,137,24)){previewTarget=!previewTarget;return true;}
            for(int i=0;i<5;i++)if(hit(x,y,25+i*88,413,82,30)){if(i==4)openDraw();else draft.shape=i;return true;}
            if(hit(x,y,548,466,100,31)){draft=new Settings();syncColor();status="Draft reset";return true;}
            if(hit(x,y,659,466,100,31)){commit(false);return true;}if(hit(x,y,770,466,118,31)){commit(true);return true;}
            if(tab==0){if(hit(x,y,506,113,346,19)){draft.enabled=!draft.enabled;return true;}if(hit(x,y,640,138,212,25)){draft.mode=(draft.mode+1)%3;return true;}if(hit(x,y,TRACK_X-8,189,TRACK_W+16,18)){capture(1,x,y);return true;}if(hit(x,y,TRACK_X-8,227,TRACK_W+16,18)){capture(2,x,y);return true;}}
            if(tab==0||tab==2){int py=tab==2?225:286;if(hit(x,y,514,py,112,112)){capture(3,x,y);return true;}if(hit(x,y,635,py,14,112)){capture(4,x,y);return true;}}
            if(tab==2){if(hit(x,y,506,400,346,19)){draft.arrowIndicator=!draft.arrowIndicator;return true;}if(hit(x,y,506,119,346,19)){draft.target=!draft.target;return true;}if(hit(x,y,514,360,338,27)){previewTarget=!previewTarget;return true;}}
            if(tab==1){for(int i=0;i<5;i++){int a=149+i*53;if(hit(x,y,663,a,57,26)){store.profiles[i]=draft.copy();status=save()?"Profile saved":"Profile save failed";return true;}if(hit(x,y,724,a,57,26)){if(store.profiles[i]!=null){draft=store.profiles[i].copy();syncColor();status="Profile loaded into draft";}else status="Profile is empty";return true;}if(hit(x,y,785,a,75,26)){store.profiles[i]=null;status=save()?"Profile deleted":"Profile deletion could not save";return true;}}}
            if(tab==3){int[] a={0xA855F7,0xE84CA5,0xFF5555,0x00C9EE,0x40D58D,0xFFC94C};for(int i=0;i<a.length;i++)if(hit(x,y,514+i*56,139,37,37)){accent=a[i];return true;}}
            return true;}
        @Override public boolean mouseDragged(double mx,double my,int button,double dx,double dy){if(button==0&&drag!=0){update(vx(mx),vy(my));return true;}return super.mouseDragged(mx,my,button,dx,dy);}
        @Override public boolean mouseReleased(double mx,double my,int button){if(button==0){endDrag();return true;}return super.mouseReleased(mx,my,button);}
        @Override public boolean isPauseScreen(){return false;}
    }
}
