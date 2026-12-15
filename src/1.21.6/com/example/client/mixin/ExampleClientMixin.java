package com.example.client.mixin;
import com.example.client.ExampleModClient;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Gui.class)
public class ExampleClientMixin {
    @Inject(method="renderCrosshair", at=@At("HEAD"), cancellable=true)
    private void legacy$render(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        if (ExampleModClient.crosshair(graphics)) ci.cancel();
    }
}
