package com.example.client.mixin;
import com.example.client.ExampleModClient;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class CenterMixin {
    @WrapWithCondition(method="method_1736",at=@At(value="INVOKE",ordinal=0,
        target="Lnet/minecraft/class_332;method_52706(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/class_2960;IIII)V"), require=1,remap=false)
    private boolean legacy$drawOriginal(GuiGraphics g, com.mojang.blaze3d.pipeline.RenderPipeline pipeline, net.minecraft.resources.ResourceLocation sprite, int x,int y,int w,int h) {
        return !ExampleModClient.replaceCenter(g);
    }

    @Inject(method="method_1736",at=@At("RETURN"))
    private void legacy$extras(GuiGraphics g,net.minecraft.client.DeltaTracker t,CallbackInfo ci){
        ExampleModClient.extras(g,t);
    }
}
