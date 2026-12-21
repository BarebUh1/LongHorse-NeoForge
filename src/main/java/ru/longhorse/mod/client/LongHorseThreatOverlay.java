package ru.longhorse.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import ru.longhorse.mod.LongHorseEntity;
import ru.longhorse.mod.LongHorseMod;

/**
 * A local vignette that grows stronger while Long Horse is hunting this player.
 * The threat target is synchronized by LongHorseEntity, so other players are unaffected.
 */
@EventBusSubscriber(modid = LongHorseMod.MOD_ID, value = Dist.CLIENT)
public final class LongHorseThreatOverlay {
    private static float overlayStrength;

    private LongHorseThreatOverlay() {}

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.level == null) {
            overlayStrength = 0.0F;
            return;
        }

        float targetStrength = 0.0F;
        for (LongHorseEntity horse : minecraft.level.getEntitiesOfClass(
                LongHorseEntity.class, player.getBoundingBox().inflate(64.0D))) {
            if (!horse.isAlive() || !horse.isThreateningPlayer(player)) continue;
            float distance = (float)Math.sqrt(horse.distanceToSqr(player));
            float proximity = 1.0F - Mth.clamp(distance / 48.0F, 0.0F, 1.0F);
            targetStrength = Math.max(targetStrength, 0.16F + proximity * 0.58F);
        }

        // Smooth both the appearance and disappearance of the effect.
        overlayStrength = Mth.lerp(0.075F, overlayStrength, targetStrength);
        if (overlayStrength < 0.008F) return;

        var graphics = event.getGuiGraphics();
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        int band = Math.max(12, (int)(Math.min(width, height) * 0.19F));
        int layers = 9;
        for (int i = 0; i < layers; i++) {
            int inset = i * band / layers;
            int nextInset = (i + 1) * band / layers;
            int alpha = Mth.clamp((int)(overlayStrength * 142.0F
                    * (1.0F - i / (float)(layers + 1))), 0, 115);
            int color = alpha << 24;
            graphics.fill(0, inset, width, Math.max(inset + 1, nextInset), color);
            graphics.fill(0, height - nextInset, width,
                    height - inset, color);
            graphics.fill(inset, 0, Math.max(inset + 1, nextInset),
                    height, color);
            graphics.fill(width - nextInset, 0, width - inset,
                    height, color);
        }

        int centerTint = Mth.clamp((int)(overlayStrength * 22.0F), 0, 22);
        if (centerTint > 0) {
            graphics.fill(0, 0, width, height, (centerTint << 24) | 0x180000);
        }
    }
}
