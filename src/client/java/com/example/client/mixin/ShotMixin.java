package com.example.client.mixin;
import com.example.client.Tracking;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(MultiPlayerGameMode.class)
abstract class ShotMixin {
    @Inject(method="releaseUsingItem",at=@At("HEAD"))
    private void legacyBow(Player player,CallbackInfo ci){Tracking.bow(player);}
    @Inject(method="useItem",at=@At("HEAD"))
    private void legacyCrossbow(Player player,InteractionHand hand,CallbackInfoReturnable<InteractionResult> ci){
        Tracking.crossbow(player.getItemInHand(hand));
    }
}
