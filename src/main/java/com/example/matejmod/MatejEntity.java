package com.example.matejmod;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;

public class MatejEntity extends PathfinderMob {
    private static final int TOTAL_TICKS = 200;      // 10 seconds on scene
    private static final int THROW_INTERVAL = 8;     // a TNT every 0.4 s -> about 22 TNT
    private static final int STOP_THROWING_AT = TOTAL_TICKS - 20;
    private static final double SPREAD = 10.0;       // blocks around the target

    private static final List<String> DEATH_LINES = List.of(
            "Matej tripped over his own TNT. Classic Matej.",
            "Matej has been sent to the shadow realm. Skill issue.",
            "Matej got bamboozled by his own bombs.",
            "Matej was too dumb for dynamite. Press F.",
            "Matej is going to tell his mom about this.");

    private static final List<String> LEAVE_LINES = List.of(
            "Matej has left the building. (He is not sorry.)",
            "Matej is done being a menace. For now.",
            "Matej flew off to find more things to blow up.");

    private BlockPos strikeTarget;
    private int life;

    public MatejEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setCustomName(Component.literal("Matej"));
        this.setCustomNameVisible(true);
        this.setPersistenceRequired();
        this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    public void setStrikeTarget(BlockPos target) {
        this.strikeTarget = target;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        // Matej is not saved with a target, so if the world reloads he just vanishes.
        if (this.strikeTarget == null) {
            this.discard();
            return;
        }

        this.life++;
        faceTarget();

        if (this.life <= STOP_THROWING_AT && this.life % THROW_INTERVAL == 0) {
            throwTnt();
        }

        if (this.life >= TOTAL_TICKS) {
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 1.0, getZ(), 40, 0.4, 0.8, 0.4, 0.05);
                broadcast(LEAVE_LINES.get(this.random.nextInt(LEAVE_LINES.size())));
            }
            this.discard();
        }
    }

    private void faceTarget() {
        double dx = this.strikeTarget.getX() + 0.5 - getX();
        double dz = this.strikeTarget.getZ() + 0.5 - getZ();
        if (dx * dx + dz * dz < 0.01) {
            return;
        }
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        this.setYRot(yaw);
        this.setYHeadRot(yaw);
        this.setYBodyRot(yaw);
    }

    private void throwTnt() {
        RandomSource r = this.random;
        double tx = this.strikeTarget.getX() + 0.5 + (r.nextDouble() - 0.5) * 2.0 * SPREAD;
        double tz = this.strikeTarget.getZ() + 0.5 + (r.nextDouble() - 0.5) * 2.0 * SPREAD;
        double dx = tx - getX();
        double dz = tz - getZ();

        PrimedTnt tnt = new PrimedTnt(this.level(), getX(), getY() + 1.0, getZ(), null);
        tnt.setDeltaMovement(dx * 0.05, 0.15, dz * 0.05);
        tnt.setFuse(30 + r.nextInt(20));
        this.level().addFreshEntity(tnt);

        this.swing(InteractionHand.MAIN_HAND);
        this.playSound(SoundEvents.TNT_PRIMED, 1.0F, 1.0F);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide) {
            broadcast(DEATH_LINES.get(this.random.nextInt(DEATH_LINES.size())));
        }
    }

    private void broadcast(String text) {
        if (this.getServer() != null) {
            this.getServer().getPlayerList().broadcastSystemMessage(Component.literal(text), false);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }
}
