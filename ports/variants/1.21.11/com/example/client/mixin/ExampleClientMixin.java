package com.example.client.mixin;
import com.example.client.Tracking;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ClientPacketListener.class)
abstract class ExampleClientMixin {
    @Inject(method="method_11112",at=@At("RETURN"))
    private void legacySpawn(ClientboundAddEntityPacket packet,CallbackInfo ci){Tracking.spawn(packet);}
    @Inject(method="method_49034",at=@At("RETURN"))
    private void legacyDamage(ClientboundDamageEventPacket packet,CallbackInfo ci){Tracking.damage(packet);}
    @Inject(method="method_11148",at=@At("RETURN"))
    private void legacyEvent(ClientboundEntityEventPacket packet,CallbackInfo ci){Tracking.event(packet);}
}
