package me.frankv.staaaaaaaaaaaack.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import me.frankv.staaaaaaaaaaaack.client.ItemCountRenderer;
import me.frankv.staaaaaaaaaaaack.Staaaaaaaaaaaack;
import me.frankv.staaaaaaaaaaaack.StxckUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(value = LevelRenderer.class)
public abstract class LevelRendererMixin {

    @Inject(
            method = "renderEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;render(Lnet/minecraft/world/entity/Entity;DDDFFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"
            )
    )
    private void renderItemCount(
            Entity entity,
            double x, double y, double z,
            float partialTicks,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            CallbackInfo ci
    ) {
        if (!(entity instanceof ItemEntity itemEntity) || !Minecraft.renderNames()) return;
        var minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.isShiftKeyDown()) return;
        var dispatcher = minecraft.getEntityRenderDispatcher();
        if (dispatcher.camera == null) return;
        var maxDistance = Staaaaaaaaaaaack.clientConfig.getMinItemCountRenderDistance();
        if (dispatcher.distanceToSqr(entity) > maxDistance * maxDistance) return;
        var text = StxckUtil.getOverlayText(itemEntity);
        if (text.isEmpty()) return;

        var offset = dispatcher.getRenderer(entity).getRenderOffset(entity, partialTicks);
        // This inject cannot read the dispatcher call's operand-stack light argument.
        // Only rendered labels need a second lookup; avoid intercepting vanilla draws.
        var light = dispatcher.getPackedLightCoords(entity, partialTicks);
        var nx = Mth.lerp(partialTicks, entity.xOld, entity.getX()) - x + offset.x();
        var ny = Mth.lerp(partialTicks, entity.yOld, entity.getY()) - y + offset.y();
        var nz = Mth.lerp(partialTicks, entity.zOld, entity.getZ()) - z + offset.z();
        poseStack.pushPose();
        try {
            poseStack.translate(nx, ny, nz);
            ItemCountRenderer.renderItemCount(itemEntity, text.get(), poseStack, bufferSource, light,
                    (EntityRenderDispatcherAccessor) dispatcher);
        } finally {
            poseStack.popPose();
        }
    }

}
