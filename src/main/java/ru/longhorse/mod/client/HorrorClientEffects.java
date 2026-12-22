
package ru.longhorse.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import ru.longhorse.mod.LongHorseEntity;
import ru.longhorse.mod.LongHorseMod;
import ru.longhorse.mod.ModSounds;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Local-only psychological horror effects. They are intentionally sparse:
 * positional false footsteps, a close whisper and a short black screen pulse.
 */
@EventBusSubscriber(modid = LongHorseMod.MOD_ID,
        bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class HorrorClientEffects {
    private static UUID activePlayer;
    private static int scareCooldown = 100;
    private static int darknessTicks;
    private static int footstepsRemaining;
    private static int footstepDelay;
    private static int footstepSide = 1;

    private HorrorClientEffects() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            reset();
            return;
        }

        var player = minecraft.player;
        if (!player.getUUID().equals(activePlayer)) {
            activePlayer = player.getUUID();
            scareCooldown = 100;
            darknessTicks = 0;
            footstepsRemaining = 0;
        }

        if (darknessTicks > 0) darknessTicks--;
        tickFalseFootsteps(minecraft, player);

        if (scareCooldown > 0) scareCooldown--;
        if (scareCooldown > 0 || minecraft.screen != null) return;

        LongHorseEntity nearby = minecraft.level.getEntitiesOfClass(
                        LongHorseEntity.class, player.getBoundingBox().inflate(34.0D),
                        horse -> horse.isAlive()
                                && (horse.isThreateningPlayer(player) || horse.getRageBlend() > 0.12F))
                .stream()
                .min((a, b) -> Double.compare(a.distanceToSqr(player), b.distanceToSqr(player)))
                .orElse(null);
        if (nearby == null) return;

        double distanceSqr = nearby.distanceToSqr(player);
        if (distanceSqr > 34.0D * 34.0D) return;

        scareCooldown = 20 * 24 + ThreadLocalRandom.current().nextInt(20 * 25);
        int eventRoll = ThreadLocalRandom.current().nextInt(100);
        if (eventRoll < 42) {
            startFalseFootsteps();
        } else if (eventRoll < 76) {
            playWhisper(minecraft, player, nearby, false);
        } else {
            darknessTicks = 42;
            playWhisper(minecraft, player, nearby, true);
        }
    }

    private static void tickFalseFootsteps(Minecraft minecraft,
                                           net.minecraft.client.player.LocalPlayer player) {
        if (footstepsRemaining <= 0) return;
        if (footstepDelay > 0) {
            footstepDelay--;
            return;
        }

        Vec3 look = player.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        if (horizontal.lengthSqr() < 0.0001D) horizontal = new Vec3(0.0D, 0.0D, 1.0D);
        else horizontal = horizontal.normalize();
        Vec3 right = new Vec3(-horizontal.z, 0.0D, horizontal.x);
        double side = footstepSide * (2.4D + ThreadLocalRandom.current().nextDouble() * 1.4D);
        double behind = 5.0D + ThreadLocalRandom.current().nextDouble() * 2.0D;
        Vec3 soundPosition = player.position().subtract(horizontal.scale(behind))
                .add(right.scale(side));

        minecraft.level.playLocalSound(soundPosition.x, soundPosition.y, soundPosition.z,
                ModSounds.HORROR_FOOTSTEP.get(), SoundSource.AMBIENT,
                0.52F, 0.70F + ThreadLocalRandom.current().nextFloat() * 0.12F, false);
        footstepsRemaining--;
        footstepDelay = 8 + ThreadLocalRandom.current().nextInt(5);
        footstepSide *= -1;
    }

    private static void startFalseFootsteps() {
        footstepsRemaining = 3;
        footstepDelay = 0;
        footstepSide = ThreadLocalRandom.current().nextBoolean() ? 1 : -1;
    }

    private static void playWhisper(Minecraft minecraft,
                                    net.minecraft.client.player.LocalPlayer player,
                                    LongHorseEntity horse,
                                    boolean veryClose) {
        Vec3 look = player.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        if (horizontal.lengthSqr() < 0.0001D) horizontal = new Vec3(0.0D, 0.0D, 1.0D);
        else horizontal = horizontal.normalize();
        Vec3 right = new Vec3(-horizontal.z, 0.0D, horizontal.x);
        double side = ThreadLocalRandom.current().nextBoolean() ? 1.0D : -1.0D;
        double behind = veryClose ? 1.15D : 2.8D;
        double lateral = veryClose ? 0.75D : 1.8D;
        Vec3 soundPosition = player.position().subtract(horizontal.scale(behind))
                .add(right.scale(side * lateral));

        minecraft.level.playLocalSound(soundPosition.x, soundPosition.y + 1.2D, soundPosition.z,
                ModSounds.HORROR_WHISPER.get(), SoundSource.AMBIENT,
                veryClose ? 0.58F : 0.42F,
                0.62F + ThreadLocalRandom.current().nextFloat() * 0.18F, false);
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        if (darknessTicks <= 0) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getWindow() == null) return;

        float progress = (42.0F - darknessTicks) / 42.0F;
        float envelope = (float)Math.sin(Math.PI * Math.max(0.0F, Math.min(1.0F, progress)));
        int alpha = (int)(envelope * 118.0F);
        if (alpha <= 0) return;

        int color = (alpha << 24);
        event.getGuiGraphics().fill(0, 0,
                minecraft.getWindow().getGuiScaledWidth(),
                minecraft.getWindow().getGuiScaledHeight(), color);
    }

    private static void reset() {
        activePlayer = null;
        scareCooldown = 100;
        darknessTicks = 0;
        footstepsRemaining = 0;
        footstepDelay = 0;
    }
}
