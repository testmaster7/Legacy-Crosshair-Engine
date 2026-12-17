package com.example.client.mixin;
import com.example.client.ExampleModClient;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class CenterMixin {
    @WrapWithCondition(method="extractCrosshair",at=@At(value="INVOKE",ordinal=0,
        target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"), require=1,remap=false)
    private boolean legacy$drawOriginal(GuiGraphicsExtractor g, com.mojang.renderpearl.api.pipeline.RenderPipeline pipeline, net.minecraft.resources.Identifier sprite, int x,int y,int w,int h) {
        return !ExampleModClient.replaceCenter(g);
    }
}
