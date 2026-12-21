package ru.longhorse.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import ru.longhorse.mod.LongHorseEntity;

/**
 * Low, looping cave-like drone heard only by the player currently hunted by Long Horse.
 */
public final class LongHorseChaseSound extends AbstractTickableSoundInstance {
    private final int horseId;

    public LongHorseChaseSound(int horseId) {
        super(SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, RandomSource.create());
        this.horseId = horseId;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.35F;
        this.pitch = 0.68F;
        this.attenuation = Attenuation.LINEAR;
    }

    @Override
    public void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.level == null) {
            stop();
            return;
        }

        if (!(minecraft.level.getEntity(horseId) instanceof LongHorseEntity horse)
                || !horse.isAlive() || !horse.isThreateningPlayer(player)) {
            stop();
            return;
        }

        float distance = (float)Math.sqrt(horse.distanceToSqr(player));
        float closeness = 1.0F - Mth.clamp(distance / 64.0F, 0.0F, 1.0F);
        this.volume = 0.18F + closeness * 0.52F;
        this.pitch = 0.62F + closeness * 0.10F;
        this.x = player.getX();
        this.y = player.getY();
        this.z = player.getZ();
    }

    public int getHorseId() {
        return horseId;
    }
}
