package com.example.client.mixin;

import com.example.client.ExampleModClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class ExampleClientMixin {
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void legacy$renderCrosshair(GuiGraphics graphics, DeltaTracker ticks, CallbackInfo ci) {
        if (ExampleModClient.renderCustomCrosshair(graphics)) {
            ci.cancel();
        }
    }

    @Inject(method = "renderCrosshair", at = @At("RETURN"))
    private void legacy$afterCrosshair(GuiGraphics graphics, DeltaTracker ticks, CallbackInfo ci) {
        ExampleModClient.afterVanillaCrosshair(graphics);
    }
}
