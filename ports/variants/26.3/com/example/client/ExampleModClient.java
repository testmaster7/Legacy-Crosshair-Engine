package com.example.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

import org.slf4j.LoggerFactory;
import java.awt.Color;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public class ExampleModClient implements ClientModInitializer {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("legacy-crosshair-engine.json");
    private static final Identifier VANILLA = Identifier.withDefaultNamespace("hud/crosshair");
    private static final Identifier SMALL = Identifier.fromNamespaceAndPath("legacy-crosshair-engine", "textures/gui/small.png");
    private static final String[] SHAPES = {"Vanilla", "Cross", "Dot", "Vanilla+", "Draw", "Small"};
    private static final String[] MODES = {"Vanilla adaptive", "Custom color", "Rainbow"};
    private static final int N = 17;
    static Store store = new Store();

    static class Settings {
        boolean enabled = true;
        boolean target = false;
        boolean arrowIndicator = false;
        int shape = 0, size = 100, opacity = 100, mode = 0;
        int color = 0xFFFFFF, targetColor = 0xFF4040;
        boolean[] pixels = new boolean[N*N];
        boolean pearl, pearlCustom, tracker;
        int ring=0xFFFFFF, ringSize=100;
        boolean trackerPlaced;
        float trackerX=0,trackerY=50;
        int trackerSize=100, trackerAlpha=100;
        int trackerColor=0xC695FF;
        Settings copy() { return GSON.fromJson(GSON.toJson(this),Settings.class); }
        void validate() {
            shape=Math.max(0,Math.min(5,shape)); mode=Math.max(0,Math.min(2,mode));
            size=Math.max(10,Math.min(150,Math.round(size/5f)*5));
            opacity=Math.max(0,Math.min(100,opacity)); color &= 0xFFFFFF; targetColor &= 0xFFFFFF;
            if(!trackerPlaced&&trackerX==0&&trackerY==0)trackerY=50;
            trackerPlaced=true;
            ring&=0xffffff;trackerColor&=0xffffff;
            ringSize=Math.clamp(ringSize,10,200);trackerSize=Math.clamp(trackerSize,50,200);
            trackerX=Math.clamp(trackerX,0,100);trackerY=Math.clamp(trackerY,0,100);trackerAlpha=Math.clamp(trackerAlpha,0,100);
            if(pixels==null || pixels.length!=N*N) pixels=new boolean[N*N];
        }
    }
    static class Store {
        Settings active = new Settings();
        Settings[] profiles = new Settings[7];
        String[] names = new String[7];
        int letters=0xf5efff, background=0x100c21, outline=0xc5a2ff, alpha=72, border=42, headings=0xdec1ff;
        int accent = 0xA855F7;
    }
    static void load() {
        try {
            if(Files.exists(CONFIG)) {
                Store candidate=GSON.fromJson(Files.readString(CONFIG),Store.class);
                if(candidate!=null && candidate.active!=null) {
                    candidate.active.validate();
                    candidate.profiles=candidate.profiles==null?new Settings[7]:Arrays.copyOf(candidate.profiles,7);
                    candidate.names=candidate.names==null?new String[7]:Arrays.copyOf(candidate.names,7);
                    candidate.alpha=Math.clamp(candidate.alpha,0,100);candidate.border=Math.clamp(candidate.border,0,100);
                    for(Settings s:candidate.profiles) if(s!=null) s.validate();
                    store=candidate;
                }
            }
        } catch(Exception ex) { LoggerFactory.getLogger("LegacyCrosshair").warn("Could not load settings",ex); }
    }
    static boolean save() {
        try { Files.createDirectories(CONFIG.getParent()); Path temp=CONFIG.resolveSibling(CONFIG.getFileName()+".tmp");
            Files.writeString(temp,GSON.toJson(store));
            Files.move(temp,CONFIG,java.nio.file.StandardCopyOption.REPLACE_EXISTING); return true; }
        catch(Exception ex) { LoggerFactory.getLogger("LegacyCrosshair").warn("Could not save settings",ex); return false; }
    }
    @Override public void onInitializeClient() {
        load();
        KeyMapping key=KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "legacy_crosshair_engine.open", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Hud.tick(mc,store.active);
            while(key.consumeClick()) if(mc.player!=null && mc.gui.screen()==null) mc.gui.setScreen(new Editor());
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("legacy-crosshair-engine","arrow_effects"),
                (g,ticks)->Hud.tracker(g,Minecraft.getInstance(),store.active));
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (g,ticks) -> {
            Minecraft mc=Minecraft.getInstance(); Settings s=store.active;

            original.extractRenderState(g,ticks);
            if(s.enabled && mc.player!=null && !mc.player.isSpectator() && mc.options.getCameraType().isFirstPerson() && !(mc.gui.screen() instanceof Editor)){
                if(s.arrowIndicator) drawArrowIndicator(g,mc);
                Hud.render(g,mc,s,ticks.getGameTimeDeltaPartialTick(false));
            }
        });
    }
    // Keep the vanilla attack meter and other mods' crosshair callbacks alive.
    public static boolean replaceCenter(GuiGraphicsExtractor g) {
        Minecraft mc=Minecraft.getInstance();
        Settings s=store.active;
        if(!s.enabled || mc.player==null || mc.player.isSpectator() || !mc.options.getCameraType().isFirstPerson()) return false;
        boolean target=s.target && (mc.crosshairPickEntity instanceof Player || (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Player));
        if(!target && s.shape==0 && s.mode==0 && s.size==100 && s.opacity==100) return false;
        draw(g,g.guiWidth()/2f,g.guiHeight()/2f,s,1f,target,false);
        return true;
    }
    static void drawArrowIndicator(GuiGraphicsExtractor g, Minecraft mc) {
        if(mc.player==null || mc.player.isSpectator() || mc.gui.screen()!=null
                || !mc.options.getCameraType().isFirstPerson()) return;
        Player player=mc.player;
        ItemStack held=player.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND);
        if(!held.is(Items.BOW) && !held.is(Items.CROSSBOW)) held=player.getItemInHand(net.minecraft.world.InteractionHand.OFF_HAND);
        if(!held.is(Items.BOW) && !held.is(Items.CROSSBOW)) return;
        ItemStack selected=Hud.ammo;
        if(selected==null)return;
        // Use Minecraft's native item model, including tipped-arrow color and resource packs.
        g.pose().pushMatrix();
        g.pose().translate(g.guiWidth()/2f+4f,g.guiHeight()/2f+3f);
        g.pose().scale(0.65f,0.65f);
        // Draw only the native item model, without a slot, backdrop or item decorations.
        g.item(selected,0,0);
        g.text(mc.font,Hud.count,16,5,0xFFFFFFFF,false);
        g.pose().popMatrix();
    }
    static int tint(Settings s,boolean target) {
        int rgb=target?s.targetColor:s.mode==2?(Color.HSBtoRGB((System.currentTimeMillis()%5000)/5000f,1,1)&0xFFFFFF):s.mode==0?0xFFFFFF:s.color;
        return (Math.round(s.opacity*255/100f)<<24)|rgb;
    }
    static void draw(GuiGraphicsExtractor g,float x,float y,Settings s,float zoom,boolean target,boolean preview) {
        if(s.opacity==0) return;
        float factor=s.size/100f*zoom;
        int c=tint(s,target);
        boolean invert=s.mode==0 && !target && !preview;
        g.pose().pushMatrix();
        g.pose().translate(x,y); g.pose().scale(factor,factor); g.pose().translate(-0.5f,-0.5f);
        if(target&&(s.shape==0||s.shape==5)){
            // Solid GUI geometry avoids texture tint and destination inversion.
            int r=s.shape==0?4:2;
            rect(g,-r,0,r+1,1,c,false);
            rect(g,0,-r,1,0,c,false);
            rect(g,0,1,1,r+1,c,false);
        } else if(s.shape==5) {
            g.blit(invert?RenderPipelines.CROSSHAIR:RenderPipelines.GUI_TEXTURED,SMALL,-7,-7,0f,0f,15,15,15,15,c);
        } else if(s.shape==0) {
            g.blitSprite(invert?RenderPipelines.CROSSHAIR:RenderPipelines.GUI_TEXTURED,VANILLA,-7,-7,15,15,c);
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
        g.pose().popMatrix();
    }
    static void rect(GuiGraphicsExtractor g,int x,int y,int x2,int y2,int c,boolean invert) {
        if(invert) g.fill(RenderPipelines.GUI_INVERT,x,y,x2,y2,c); else g.fill(x,y,x2,y2,c);
    }

    static class Editor extends Screen {
        static final int W=900,H=510,GRID=N,CELL=14,GRID_X=331,GRID_Y=117;
        static final String[] TABS={"Editor","Profiles","Combat","Theme"};
        final Store theme=GSON.fromJson(GSON.toJson(store),Store.class);
        Settings draft=theme.active;
        int tab,selected,drag,lastX=-1,lastY=-1,focus;
        boolean popup,paint=true,previewTarget,placing,moving;
        int combat;
        float grabX,grabY,oldX,oldY;
        static final String SAMPLE=net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.e633a54d", "Rival  Weakness  ~12s");
        boolean[] beforeDraw;
        String status=net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.4b2e983", "Ready"),input="";
        float h,s,v;
        int WHITE,MUTED,GOLD;
        record Action(int x,int y,int w,int h,Runnable run){}
        final java.util.ArrayList<Action> actions=new java.util.ArrayList<>();
        java.util.function.IntConsumer slide;
        int min,max,step;
        double pointer;
        Editor(){super(Component.literal("Legacy Crosshair Engine"));syncColor();}
        float scale(){return Math.min(width/(float)W,height/(float)H);}
        float ox(){return (width-W*scale())/2;}
        float oy(){return (height-H*scale())/2;}
        double vx(double x){return (x-ox())/scale();}
        double vy(double y){return (y-oy())/scale();}
        int ac(){return 0xff000000|theme.accent;}
        int activeColor(){
            return switch(tab){
                case 2->combat==2?draft.trackerColor:combat==0?draft.targetColor:draft.ring;
                case 3->switch(selected){case 0->theme.letters;case 1->theme.headings;case 2->theme.background;case 3->theme.outline;default->theme.accent;};
                default->draft.color;
            };
        }
        void select(int i){selected=i;focus=0;syncColor();}
        void syncColor(){
            int c=activeColor();float[] hsv=Color.RGBtoHSB(c>>16&255,c>>8&255,c&255,null);
            h=hsv[0];s=hsv[1];v=hsv[2];
        }
        void assign(int c){
            c&=0xffffff;
            switch(tab){
                case 2->{if(combat==2)draft.trackerColor=c;else if(combat==0)draft.targetColor=c;else{draft.ring=c;draft.pearlCustom=true;}}
                case 3->{switch(selected){case 0->theme.letters=c;case 1->theme.headings=c;case 2->theme.background=c;case 3->theme.outline=c;default->theme.accent=c;}}
                default->{draft.color=c;draft.mode=1;}
            }
        }
        void setColor(){assign(Color.HSBtoRGB(h,s,v));}
        static float clamp(double n){return (float)Math.max(0,Math.min(1,n));}
        boolean hit(double x,double y,int a,int b,int w,int h){return x>=a&&x<a+w&&y>=b&&y<b+h;}
        void bind(int x,int y,int w,int h,Runnable r){actions.add(new Action(x,y,w,h,r));}
        void rounded(GuiGraphicsExtractor g,int x,int y,int w,int h,int r,int c){
            if((c>>>24)==0)return;
            g.fill(x+2,y,x+w-2,y+1,c);g.fill(x,y+1,x+w,y+h-1,c);g.fill(x+2,y+h-1,x+w-2,y+h,c);
        }
        int bg(){return theme.alpha*255/100<<24|theme.background;}
        int border(){return theme.border*255/100<<24|theme.outline;}
        void box(GuiGraphicsExtractor g,int x,int y,int w,int h,int edge,int fill){
            rounded(g,x+1,y+1,w-2,h-2,2,fill);
            if((edge>>>24)==0)return;
            g.fill(x+2,y,x+w-2,y+1,edge);g.fill(x+2,y+h-1,x+w-2,y+h,edge);
            g.fill(x,y+1,x+1,y+h-1,edge);g.fill(x+w-1,y+1,x+w,y+h-1,edge);
        }
        void panel(GuiGraphicsExtractor g,int x,int y,int w,int h){box(g,x,y,w,h,border(),bg());}
        void text(GuiGraphicsExtractor g,String t,int x,int y,int c){g.text(font,t,x,y,c);}
        void title(GuiGraphicsExtractor g,String t,int x,int y){
            g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(1.4f,1.4f);text(g,t,0,0,GOLD);g.pose().popMatrix();
        }
        void button(GuiGraphicsExtractor g,String t,int x,int y,int w,int h,boolean on){
            box(g,x,y,w,h,on?ac():border(),on?0x72000000|theme.accent:0x29000000|theme.outline);
            g.centeredText(font,t,x+w/2,y+(h-8)/2,WHITE);
        }
        void action(GuiGraphicsExtractor g,String label,int x,int y,int w,boolean on,Runnable r){
            button(g,label,x,y,w,24,on);bind(x,y,w,24,r);
        }
        void toggle(GuiGraphicsExtractor g,int y,String name,boolean on,Runnable run){
            box(g,506,y,366,25,border(),0x20000000);
            text(g,name,515,y+9,WHITE);
            rounded(g,826,y+5,36,15,3,on?ac():0xff564e63);
            rounded(g,on?847:828,y+7,13,11,3,0xffffffff);bind(506,y,366,25,run);
        }
        void swatch(GuiGraphicsExtractor g,int x,int y,int w,String name,int index,int c){
            box(g,x,y,w,24,index==selected?ac():border(),index==selected?0x42000000|theme.accent:0x20000000);
            text(g,name,x+8,y+8,WHITE);g.fill(x+w-25,y+5,x+w-8,y+19,0xff000000|c);
            bind(x,y,w,24,()->select(index));
        }
        void slider(GuiGraphicsExtractor g,int y,String name,int value,int lo,int hi,int increment,java.util.function.IntConsumer setter){
            box(g,506,y,366,25,border(),0x20000000);
            text(g,name,515,y+9,WHITE);text(g,value+"%",833,y+9,WHITE);
            int pos=631+Math.round(186f*(value-lo)/(hi-lo));
            g.fill(631,y+10,817,y+15,0xff625971);if(pos>631)g.fill(631,y+10,pos,y+15,ac());
            rounded(g,pos-3,y+6,7,13,2,0xffffffff);
            bind(623,y,203,25,()->{slide=setter;min=lo;max=hi;step=increment;capture(1,pointer,0);});
        }
        void picker(GuiGraphicsExtractor g,int y){
            int x=514,sz=112; // 48 gradient strips; no thousands of individual fills.
            for(int i=0;i<48;i++){int a=x+i*sz/48,b=x+(i+1)*sz/48;int top=Color.HSBtoRGB(h,i/47f,1);g.fillGradient(a,y,b,y+sz,top,0xFF000000);}
            for(int i=0;i<48;i++){int a=y+i*sz/48,b=y+(i+1)*sz/48;g.fill(x+sz+9,a,x+sz+23,b,Color.HSBtoRGB(i/48f,1,1));}
            int px=x+Math.round(s*(sz-1)),py=y+Math.round((1-v)*(sz-1));g.fill(px-3,py-3,px+4,py+4,WHITE);g.fill(px-2,py-2,px+3,py+3,0xFF17131D);
            int hy=y+Math.round(h*(sz-1));g.fill(x+sz+7,hy-1,x+sz+25,hy+2,WHITE);
            int c=activeColor();
            text(g,"HEX",665,y+4,MUTED);
            button(g,"#"+(focus==1?input+"_":String.format("%06X",c)),665,y+18,180,25,focus==1);
            rounded(g,665,y+49,180,26,4,0xff000000|c);
            text(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.c3cd1d1a", "Click HEX to type or paste."),665,y+85,MUTED);
            text(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.8217cf15", "Enter to set the color."),665,y+100,MUTED);
            bind(665,y+18,180,25,()->{focus=1;input="";});
            bind(514,y,112,112,()->capture(3,pointer,pointerY));
            bind(635,y,14,112,()->capture(4,pointer,pointerY));
        }
        double pointerY;
        void controls(GuiGraphicsExtractor g){
            title(g,new String[]{net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.88612681", "Crosshair settings"),net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.c81d100a", "Profiles"),net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.78a3eb14", "Combat"),net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.4d085a9", "Theme")}[tab],506,85);
            switch(tab){
                case 0->{
                    toggle(g,112,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.1401d710", "Enable custom crosshair"),draft.enabled,()->draft.enabled=!draft.enabled);
                    action(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.823bb168", "Color mode: {}").replace("{}",Lang.tr(MODES[draft.mode])),506,144,366,true,()->draft.mode=(draft.mode+1)%3);
                    slider(g,176,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.5834295f", "Crosshair size"),draft.size,10,150,5,n->draft.size=n);
                    slider(g,208,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.17b08feb", "Opacity"),draft.opacity,0,100,1,n->draft.opacity=n);
                    text(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.1c02a4d5", "Choose a color to use custom mode."),514,251,MUTED);
                }
                case 1->{
                    for(int i=0;i<7;i++){
                        int k=i,y=113+i*46;
                        String name=theme.names[i]==null?net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.35180d59", "Profile {}").replace("{}",String.valueOf(i+1)):theme.names[i];
                        box(g,506,y,366,41,border(),0x25000000);
                        text(g,font.plainSubstrByWidth(focus==2&&selected==k?input+"_":name,144),512,y+6,WHITE);
                        var p=theme.profiles[i];
                        text(g,p==null?net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.3ff952d", "Empty"):Lang.tr(SHAPES[p.shape])+" / "+p.size+"%",512,y+23,MUTED);
                        Runnable rename=()->{selected=k;focus=2;input=theme.names[k]==null?"":theme.names[k];status=net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.81632fc", "Type a name, then press Enter");};
                        bind(506,y,146,41,rename);
                        action(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.91b0235e", "Rename"),655,y+8,60,focus==2&&selected==k,rename);
                        action(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.27359d", "Save"),718,y+8,45,false,()->{theme.profiles[k]=draft.copy();saveProfiles(net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.997d9930", "Profile saved"));});
                        action(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.243906", "Load"),766,y+8,45,false,()->{if(p!=null){draft=p.copy();status=net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.d926d5ca", "Loaded {} - Apply to use").replace("{}",name);}else status=net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.63563db6", "Empty profile");});
                        action(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.79cb71cb", "Delete"),814,y+8,54,false,()->{theme.profiles[k]=null;theme.names[k]=null;saveProfiles(net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.1d455482", "Profile deleted"));});
                    }
                    return;
                }
                case 2->{
                    action(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.3ffdf68", "Enemy"),506,107,116,combat==0,()->{combat=0;select(0);});
                    action(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.496bc26", "Pearl"),631,107,116,combat==1,()->{combat=1;select(0);});
                    action(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.7566f9aa", "Arrows"),756,107,116,combat==2,()->{combat=2;select(0);});
                    if(combat==2){
                        toggle(g,136,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.567760c0", "Arrow effect tracker"),draft.tracker,()->draft.tracker=!draft.tracker);
                        slider(g,165,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.3621def4", "Text size"),draft.trackerSize,50,200,5,n->draft.trackerSize=n);
                        slider(g,194,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.a691b038", "Text opacity"),draft.trackerAlpha,0,100,1,n->draft.trackerAlpha=n);
                        action(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.b4f8a209", "Move tracker"),506,227,178,true,()->{
                            oldX=draft.trackerX;oldY=draft.trackerY;placing=true;moving=false;endDrag();
                        });
                        action(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.b7467c9e", "Reset to middle left"),692,227,180,false,()->{draft.trackerX=0;draft.trackerY=50;});
                        toggle(g,256,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.2e15d86d", "Arrow stack counter"),draft.arrowIndicator,()->draft.arrowIndicator=!draft.arrowIndicator);
                        text(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.45223cb8", "Tracker text color"),514,289,WHITE);
                    }else if(combat==1){
                        toggle(g,145,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.5e247625", "Pearl cooldown"),draft.pearl,()->draft.pearl=!draft.pearl);
                        slider(g,181,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.85f063d1", "Ring size"),draft.ringSize,10,200,5,n->draft.ringSize=n);
                        action(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.ba0a1b58", "Ring: {}").replace("{}",(draft.pearlCustom?net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.c8f00a14", "Custom color"):net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.8e24d99b", "Vanilla adaptive"))),506,217,366,true,()->draft.pearlCustom=!draft.pearlCustom);
                        text(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.70df5774", "Choosing a color enables custom mode."),514,265,MUTED);
                    }else{
                        toggle(g,145,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.2f855e85", "Highlight enemy player"),draft.target,()->draft.target=!draft.target);
                        text(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.423b97e", "Choose the highlight color below."),514,189,MUTED);
                        text(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.2bdd424e", "It stays the same with any held item."),514,206,MUTED);
                        action(g,previewTarget?net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.76220b4a", "Show normal"):net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.ed6e0110", "Preview enemy"),506,237,366,previewTarget,()->previewTarget=!previewTarget);
                        text(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.1026f4ab", "Enemy color"),514,282,WHITE);
                    }
                }
                case 3->{
                    swatch(g,506,111,178,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.27b94d", "Text"),0,theme.letters);
                    swatch(g,692,111,180,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.c162a6d1", "Headings"),1,theme.headings);
                    swatch(g,506,142,178,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.276a314e", "Background"),2,theme.background);
                    swatch(g,692,142,180,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.7cb6491", "Outlines"),3,theme.outline);
                    swatch(g,506,173,366,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.1d8bc0d9", "Sliders and switches"),4,theme.accent);
                    slider(g,205,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.bfc89cf", "Panel opacity"),theme.alpha,0,100,1,n->theme.alpha=n);
                    slider(g,237,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.805cf20d", "Outline opacity"),theme.border,0,100,1,n->theme.border=n);
                }
            }
            picker(g,304);
        }
        void preview(GuiGraphicsExtractor g){
            panel(g,12,70,466,385);
            title(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.50417ba8", "Preview"),25,83);
            action(g,previewTarget?net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.4ab59c59", "Target preview"):net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.14c031af", "Normal preview"),325,77,137,previewTarget,()->previewTarget=!previewTarget);
            box(g,24,112,442,273,border(),0x22000000);
            if(tab==0||tab==1){
                for(int x=35;x<461;x+=16)g.fill(x,118,x+1,379,0x16ffffff);
                for(int y=119;y<379;y+=16)g.fill(30,y,460,y+1,0x16ffffff);
            }
            {
                draw(g,245,248,draft,3f,previewTarget&&draft.target,true);
                if(tab==2&&combat==1){
                    Hud.ring(g,draft,245,248,1-(System.nanoTime()/1000000L%1800)/1500f,3);
                    g.centeredText(font,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.27a66fdf", "Cooldown sample"),245,365,WHITE);
                }
                if(tab==2&&combat==2){
                    float k=draft.trackerSize/100f;
                    String example=net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.e633a54d", "Rival  Weakness  ~12s");
                    g.pose().pushMatrix();g.pose().translate(33+Math.max(0,424-font.width(example)*k)*draft.trackerX/100f,122+(250-10*k)*draft.trackerY/100f);
                    g.pose().scale(k,k);
                    if(draft.trackerAlpha>0)text(g,example,0,0,draft.trackerAlpha*255/100<<24|draft.trackerColor);
                    g.pose().popMatrix();
                    g.centeredText(font,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.4ea882a1", "Sample only - durations are estimates."),245,356,MUTED);
                }
            }
            text(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.67a12e21", "Quick presets"),25,396,WHITE);
            int[] order={0,1,2,3,5,4};
            for(int i=0;i<6;i++){int id=order[i];action(g,Lang.tr(SHAPES[id]),25+i*74,414,68,draft.shape==id,()->{if(id==4)openDraw();else draft.shape=id;});}
        }
        float spanX(){return Math.max(0,width-10-font.width(SAMPLE)*draft.trackerSize/100f);}
        float spanY(){return Math.max(0,height-10-11*draft.trackerSize/100f);}
        void position(double mx,double my){
            draft.trackerX=spanX()==0?0:100*clamp((mx-5-grabX)/spanX());
            draft.trackerY=spanY()==0?0:100*clamp((my-5-grabY)/spanY());
        }
        void placement(GuiGraphicsExtractor g,int mx,int my){
            if(moving)position(mx,my);
            float x=5+spanX()*draft.trackerX/100,y=5+spanY()*draft.trackerY/100,z=draft.trackerSize/100f;
            g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(z,z);
            text(g,SAMPLE,0,0,0xff000000|draft.trackerColor);
            g.pose().popMatrix();
            g.centeredText(font,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.e3507e33", "Drag and release to place   /   Esc to cancel"),width/2,y<25?height-16:8,0xffffffff);
        }
        @Override public void extractBackground(GuiGraphicsExtractor g,int x,int y,float delta){}
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
            actions.clear();
            if(placing){placement(g,mx,my);return;}
            WHITE=0xff000000|theme.letters;MUTED=WHITE;GOLD=0xff000000|theme.headings;
            g.pose().pushMatrix();g.pose().translate(ox(),oy());g.pose().scale(scale(),scale());
            panel(g,12,10,876,50);title(g,"Legacy Crosshair Engine",27,29);
            for(int i=0;i<TABS.length;i++){
                int k=i;action(g,Lang.tr(TABS[i]),362+i*128,23,120,tab==i,()->{tab=k;endDrag();select(0);});
            }
            preview(g);panel(g,490,70,398,385);controls(g);
            text(g,status,20,478,WHITE);
            action(g,tab==3?net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.de50d798", "Reset theme"):net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.4b32d2f", "Reset"),548,467,100,false,()->{
                if(tab==3){Store d=new Store();theme.alpha=d.alpha;theme.border=d.border;theme.letters=d.letters;
                    theme.outline=d.outline;theme.background=d.background;theme.headings=d.headings;theme.accent=d.accent;}
                else draft=new Settings();
                syncColor();status=net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.1c7dd5f0", "Draft reset");
            });
            action(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.27359d", "Save"),659,467,100,false,()->commit(false));
            action(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.3c8934e", "Apply"),770,467,118,true,()->commit(true));
            if(popup)drawPopup(g);
            g.pose().popMatrix();
        }
        void drawPopup(GuiGraphicsExtractor g){g.nextStratum();g.fill(0,0,W,H,0xA0000000);panel(g,310,78,280,333);title(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.a9d4b046", "Draw Crosshair"),325,91);
            for(int r=0;r<GRID;r++)for(int c=0;c<GRID;c++){int x=GRID_X+c*CELL,y=GRID_Y+r*CELL;g.fill(x,y,x+CELL,y+CELL,(r+c)%2==0?0xFF48414F:0xFF2A2534);if(r==8&&c==8&&!draft.pixels[r*N+c])g.fill(x+4,y+4,x+10,y+10,0xffff3030);if(draft.pixels[r*N+c])g.fill(x,y,x+CELL,y+CELL,0xFF000000|draft.color);}
            text(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.585d001e", "Red center guide is not part of the drawing."),322,361,MUTED);button(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.3e2c62d", "Clear"),322,376,76,24,false);button(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.77df1a9a", "Cancel"),405,376,76,24,false);button(g,net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.2097a2", "Done"),488,376,88,24,true);}
        void openDraw(){beforeDraw=draft.pixels.clone();popup=true;}
        void endDrag(){drag=0;lastX=lastY=-1;}
        void update(double x,double y){
            switch(drag){
                case 1->slide.accept(min+step*Math.round(clamp((x-631)/186)*((max-min)/step)));
                case 3->{s=clamp((x-514)/111);v=1-clamp((y-304)/111);setColor();}
                case 4->{h=clamp((y-304)/111);setColor();}
                case 5->paintAt(x,y);
            }
        }
        void paintAt(double x,double y){if(!hit(x,y,GRID_X,GRID_Y,GRID*CELL,GRID*CELL)){lastX=lastY=-1;return;}int a=(int)(x-GRID_X)/CELL,b=(int)(y-GRID_Y)/CELL;if(lastX<0){lastX=a;lastY=b;}int dx=Math.abs(a-lastX),dy=Math.abs(b-lastY),steps=Math.max(dx,dy);for(int i=0;i<=steps;i++){float t=steps==0?0:i/(float)steps;int cx=Math.round(lastX+(a-lastX)*t),cy=Math.round(lastY+(b-lastY)*t);draft.pixels[cy*N+cx]=paint;}lastX=a;lastY=b;}
        void capture(int id,double x,double y){drag=id;update(x,y);}
        void saveProfiles(String message){
            store.profiles=theme.profiles.clone();store.names=theme.names.clone();
            status=save()?message:net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.eab236e1", "Could not save profiles");
        }
        void commit(boolean close){
            draft.validate();theme.active=draft.copy();
            store=GSON.fromJson(GSON.toJson(theme),Store.class);
            if(!store.active.tracker)Tracking.clearTimers();
            boolean ok=save();status=ok?net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.622e46fb", "Saved and applied"):net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.c07df46f", "Could not write config");
            if(close&&ok)onClose();
        }
        void finishInput(){
            if(focus==1){
                if(input.length()==6){assign(Integer.parseInt(input,16));syncColor();status=net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.ed6d2e05", "Color set");}
                else if(!input.isEmpty())status=net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.f8ba9762", "Use six hex digits");
            }
            if(focus==2&&!input.isBlank()){
                theme.names[selected]=input.strip();saveProfiles(net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.1f6d54f", "Profile renamed"));
            }
            focus=0;
        }
        void append(String a){
            if(focus==1){String clean=a.replaceAll("[^0-9a-fA-F]","");input=(input+clean).substring(0,Math.min(6,input.length()+clean.length()));}
            else if(focus==2){
                String clean=a.replaceAll("[\\p{Cntrl}§]","");
                String next=input+clean;
                input=next.substring(0,next.offsetByCodePoints(0,Math.min(24,next.codePointCount(0,next.length()))));
            }
        }
        @Override public boolean charTyped(net.minecraft.client.input.CharacterEvent e){
            if(focus==0)return super.charTyped(e);
            if(e.isAllowedChatCharacter())append(e.codepointAsString());return true;
        }
        @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent e){
            int k=e.key();
            if(placing){
                if(k==InputConstants.KEY_ESCAPE){placing=moving=false;draft.trackerX=oldX;draft.trackerY=oldY;}
                return true;
            }
            if(popup&&k==InputConstants.KEY_ESCAPE){draft.pixels=beforeDraw;popup=false;endDrag();return true;}
            if(focus==0)return super.keyPressed(e);
            if(k==InputConstants.KEY_ESCAPE){focus=0;status=net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.93da4931", "Cancelled");}
            else if(k==InputConstants.KEY_RETURN||k==InputConstants.KEY_NUMPADENTER)finishInput();
            else if(k==InputConstants.KEY_BACKSPACE&&!input.isEmpty())input=input.substring(0,input.offsetByCodePoints(input.length(),-1));
            else if(e.isPaste()){input="";append(Minecraft.getInstance().keyboardHandler.getClipboard());}
            else if(k==InputConstants.KEY_A&&e.hasControlDown())input="";
            return true;
        }
        @Override public boolean mouseClicked(MouseButtonEvent e,boolean dbl){
            if(e.button()!=InputConstants.MOUSE_BUTTON_LEFT)return super.mouseClicked(e,dbl);
            if(placing){
                float px=5+spanX()*draft.trackerX/100,py=5+spanY()*draft.trackerY/100;
                float w=font.width(SAMPLE)*draft.trackerSize/100f,h=11*draft.trackerSize/100f;
                boolean inside=e.x()>=px&&e.x()<=px+w&&e.y()>=py&&e.y()<=py+h;
                grabX=inside?(float)e.x()-px:w/2;grabY=inside?(float)e.y()-py:h/2;
                moving=true;position(e.x(),e.y());return true;
            }
            double x=vx(e.x()),y=vy(e.y());pointer=x;pointerY=y;
            if(popup){if(hit(x,y,GRID_X,GRID_Y,GRID*CELL,GRID*CELL)){int a=(int)(x-GRID_X)/CELL,b=(int)(y-GRID_Y)/CELL;paint=!draft.pixels[b*N+a];capture(5,x,y);}else if(hit(x,y,322,376,76,24))Arrays.fill(draft.pixels,false);else if(hit(x,y,405,376,76,24)){draft.pixels=beforeDraw;popup=false;}else if(hit(x,y,488,376,88,24)){draft.shape=4;popup=false;}return true;}
            finishInput();
            for(int i=actions.size()-1;i>=0;i--){
                Action a=actions.get(i);
                if(hit(x,y,a.x,a.y,a.w,a.h)){a.run.run();return true;}
            }
            return true;
        }
        @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){if(placing&&moving){position(e.x(),e.y());return true;}if(e.button()==InputConstants.MOUSE_BUTTON_LEFT&&drag!=0){update(vx(e.x()),vy(e.y()));return true;}return super.mouseDragged(e,dx,dy);}
        @Override public boolean mouseReleased(MouseButtonEvent e){if(e.button()==InputConstants.MOUSE_BUTTON_LEFT){
            if(placing&&moving){
                position(e.x(),e.y());placing=moving=false;draft.trackerPlaced=true;
                status=net.minecraft.locale.Language.getInstance().getOrDefault("legacy_crosshair_engine.ui.c1aa3fed", "Tracker placed. Click Apply to save.");
            }
            endDrag();return true;}return super.mouseReleased(e);}
        @Override public boolean isPauseScreen(){return false;}
    }
}
