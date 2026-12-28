package me.frankv.staaaaaaaaaaaack;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ItemCountOverlayBoundaryTest {
    @Test void nativeHudAndSneakGuardsAndEmptyTextPrecedeOverlayOnlyWork() throws Exception {
        // Inspect the mixin call site without booting or transforming the Minecraft client.
        Path root = Path.of("src/main/java/me/frankv/staaaaaaaaaaaack");
        String hook = Files.readString(root.resolve("mixin/client/LevelRendererMixin.java"));
        int item = hook.indexOf("entity instanceof ItemEntity itemEntity");
        int hud = hook.indexOf("!Minecraft.renderNames()");
        int sneak = hook.indexOf("minecraft.player.isShiftKeyDown()");
        int distance = hook.indexOf("dispatcher.distanceToSqr(");
        int resolve = hook.indexOf("StxckUtil.getOverlayText(itemEntity)");
        int empty = hook.indexOf("if (text.isEmpty()) return;");
        int offset = hook.indexOf("getRenderOffset(");
        int light = hook.indexOf("getPackedLightCoords(");
        int pose = hook.indexOf("poseStack.pushPose()");
        int draw = hook.indexOf("ItemCountRenderer.renderItemCount(itemEntity, text.get(),");
        assertTrue(item >= 0 && item < hud && hud < sneak && sneak < distance && distance < resolve);
        assertTrue(resolve < empty && empty < offset && offset < light && light < pose && pose < draw);
        String renderer = Files.readString(root.resolve("client/ItemCountRenderer.java"));
        assertTrue(renderer.contains("Component.literal(itemCount)"));
        assertFalse(renderer.contains("getOverlayText"));
    }
}
