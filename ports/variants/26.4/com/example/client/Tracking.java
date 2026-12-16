package com.example.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ChargedProjectiles;
import java.util.*;
import static com.example.client.ExampleModClient.store;

/** Match ammo captured before consumption to server-spawned projectiles.
 * Only damage attributed to our own projectile starts an effect timer. */
public final class Tracking {
    private record Shot(ItemStack ammo,long expires){}
    private static final ArrayDeque<Shot> fired=new ArrayDeque<>();
    private static final Map<Integer,Shot> flying=new LinkedHashMap<>();
    static final EffectClock clock=new EffectClock();
    static long now;

    static void clear(){
        fired.clear();flying.clear();clock.lines.clear();
    }
    static void tick(){
        now++;

        if(!store.active.tracker){
            if(!fired.isEmpty()||!flying.isEmpty()||!clock.lines.isEmpty())clearTimers();
            return;
        }
        while(!fired.isEmpty()&&fired.peek().expires<now)fired.remove();
        if(now%20==0&&!flying.isEmpty())flying.values().removeIf(a->a.expires<now);
        clock.tick(now);
    }
    static void clearTimers(){fired.clear();flying.clear();clock.lines.clear();}
    private static void enqueue(ItemStack ammo){
        if(!ammo.is(net.minecraft.tags.ItemTags.ARROWS))return;
        if(fired.size()>=24)fired.remove();
        fired.add(new Shot(ammo.copyWithCount(1),now+40));
    }
    public static void bow(Player player){
        if(!store.active.tracker)return;
        ItemStack weapon=player.getUseItem();
        if(weapon.is(Items.BOW)&&BowItem.getPowerForTime(player.getTicksUsingItem())>=0.1F)
            enqueue(player.getProjectile(weapon));
    }
    public static void crossbow(ItemStack weapon){
        if(!store.active.tracker||!weapon.is(Items.CROSSBOW))return;
        for(var a:weapon.getOrDefault(DataComponents.CHARGED_PROJECTILES,ChargedProjectiles.EMPTY).items())enqueue(a.create());
    }
    public static void spawn(ClientboundAddEntityPacket packet){
        if(fired.isEmpty()||!store.active.tracker)return;
        Player me=Minecraft.getInstance().player;
        if(me==null||packet.getData()!=me.getId())return;
        if(packet.getType()!=EntityTypes.ARROW&&packet.getType()!=EntityTypes.SPECTRAL_ARROW)return;
        Shot shot=fired.poll();
        if(shot.expires<now)return;
        if(flying.size()>=128)flying.remove(flying.keySet().iterator().next());
        flying.put(packet.getId(),new Shot(shot.ammo,now+1200));
    }
    public static void damage(ClientboundDamageEventPacket packet){
        var s=store.active;
        if(!s.tracker)return;
        Minecraft mc=Minecraft.getInstance();
        if(mc.player==null||mc.level==null||packet.sourceCauseId()!=mc.player.getId())return;
        Entity victim=mc.level.getEntity(packet.entityId());
        if(!(victim instanceof Player target)||target==mc.player)return;
        int id=packet.sourceDirectId();
        Shot shot=flying.get(id);
        Entity direct=mc.level.getEntity(id);
        if(!(direct instanceof Projectile)&&shot==null)return;

        if(direct instanceof net.minecraft.world.entity.projectile.arrow.SpectralArrow ||
           (shot!=null&&shot.ammo.is(Items.SPECTRAL_ARROW))){
            add(target,new MobEffectInstance(MobEffects.GLOWING,200));return;
        }
        if(shot==null||!shot.ammo.is(Items.TIPPED_ARROW))return;
        var potion=shot.ammo.getOrDefault(DataComponents.POTION_CONTENTS,PotionContents.EMPTY);
        if(direct instanceof net.minecraft.world.entity.projectile.arrow.Arrow arrow &&
            arrow.getColor()!=-1&&arrow.getColor()!=potion.getColor())return;
        potion.forEachEffect(e->add(target,e),shot.ammo.getOrDefault(DataComponents.POTION_DURATION_SCALE,0.125f));
    }
    private static void add(Player p,MobEffectInstance e){
        var effect=e.getEffect().value();
        if(effect.isInstantaneous()||e.getDuration()<=0)return;
        clock.hit(p.getUUID(),p.getName().getString(),effect.getDescriptionId(),
            effect.getDisplayName().getString()+(e.getAmplifier()>0?" "+(e.getAmplifier()+1):""),e.getDuration(),now);
    }
    public static void event(ClientboundEntityEventPacket packet){
        if(clock.lines.isEmpty()||(packet.getEventId()!=35&&packet.getEventId()!=3))return;
        var level=Minecraft.getInstance().level;
        if(level!=null&&packet.getEntity(level) instanceof Player p)clock.clear(p.getUUID());
    }
}
