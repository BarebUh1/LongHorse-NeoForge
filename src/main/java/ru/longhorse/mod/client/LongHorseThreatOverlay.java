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
    private static float captureStrength;
    private static float shakePhase;
    private static LongHorseChaseSound chaseSound;

    private LongHorseThreatOverlay() {}

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.level == null) {
            overlayStrength = 0.0F;
            stopChaseSound();
            return;
        }

        float targetStrength = 0.0F;
        float targetCapture = 0.0F;
        LongHorseEntity nearestThreat = null;
        double nearestDistance = Double.MAX_VALUE;
        for (LongHorseEntity horse : minecraft.level.getEntitiesOfClass(
                LongHorseEntity.class, player.getBoundingBox().inflate(64.0D))) {
            if (!horse.isAlive() || !horse.isThreateningPlayer(player)) continue;
            double distanceSquared = horse.distanceToSqr(player);
            float distance = (float)Math.sqrt(distanceSquared);
            if (distanceSquared < nearestDistance) {
                nearestDistance = distanceSquared;
                nearestThreat = horse;
            }
            float proximity = 1.0F - Mth.clamp(distance / 48.0F, 0.0F, 1.0F);
            targetStrength = Math.max(targetStrength, 0.16F + proximity * 0.58F);
            if (horse.getAttackType() == 18 && horse.getGrabbedTargetId() == player.getId()
                    && horse.getAttackTicks() > 0) {
                float progress = horse.getAttackProgress();
                float windup = Mth.clamp(progress / 0.12F, 0.0F, 1.0F);
                float impact = Mth.clamp((progress - 0.70F) / 0.13F, 0.0F, 1.0F);
                targetCapture = Math.max(targetCapture, Math.max(windup * 0.42F, impact));
            }
        }

        updateChaseSound(minecraft, nearestThreat);

        // Smooth both the appearance and disappearance of the effect.
        overlayStrength = Mth.lerp(0.075F, overlayStrength, targetStrength);
        captureStrength = Mth.lerp(0.18F, captureStrength, targetCapture);
        if (overlayStrength < 0.008F && captureStrength < 0.008F) return;

        var graphics = event.getGuiGraphics();
        if (captureStrength > 0.015F) {
            // Small HUD displacement reads as impact camera shake, while
            // remaining isolated to the player currently caught by the neck.
            shakePhase += 0.92F + captureStrength * 1.7F;
            float shake = captureStrength * 3.2F;
            graphics.pose().pushPose();
            graphics.pose().translate(
                    (float)Math.sin(shakePhase * 1.7F) * shake,
                    (float)Math.cos(shakePhase * 1.31F) * shake, 0.0F);
        }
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

        int centerTint = Mth.clamp((int)(overlayStrength * 22.0F
                + captureStrength * 92.0F), 0, 108);
        if (centerTint > 0) {
            int tint = captureStrength > 0.02F ? 0x050008 : 0x180000;
            graphics.fill(0, 0, width, height, (centerTint << 24) | tint);
        }
        if (captureStrength > 0.015F) graphics.pose().popPose();
    }

    private static void updateChaseSound(Minecraft minecraft, LongHorseEntity threat) {
        if (threat == null) {
            stopChaseSound();
            return;
        }
        if (chaseSound == null || chaseSound.getHorseId() != threat.getId()) {
            stopChaseSound();
            chaseSound = new LongHorseChaseSound(threat.getId());
            minecraft.getSoundManager().play(chaseSound);
        }
    }

    private static void stopChaseSound() {
        if (chaseSound != null) {
            chaseSound.requestStop();
            chaseSound = null;
        }
    }
}
