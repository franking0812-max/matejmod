package com.example.matejmod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class MatejRemoteItem extends Item {
    private static final double RANGE = 128.0;
    private static final int COOLDOWN_TICKS = 20 * 30; // 30 seconds
    private static final int HOVER_HEIGHT = 10;

    public MatejRemoteItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(RANGE));
        BlockHitResult hit = level.clip(new ClipContext(eye, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));

        if (hit.getType() == HitResult.Type.MISS) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal("Aim at a block first!"), true);
            }
            return InteractionResultHolder.fail(stack);
        }

        if (level instanceof ServerLevel serverLevel) {
            BlockPos target = hit.getBlockPos();

            BlockPos spawn = target.above(HOVER_HEIGHT);
            while (spawn.getY() > target.getY() + 2 && !serverLevel.getBlockState(spawn).isAir()) {
                spawn = spawn.below();
            }

            MatejEntity matej = MatejMod.MATEJ.get().create(serverLevel);
            if (matej == null) {
                return InteractionResultHolder.fail(stack);
            }
            matej.moveTo(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, 0.0F, 0.0F);
            matej.setStrikeTarget(target);
            serverLevel.addFreshEntity(matej);

            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(serverLevel);
            if (bolt != null) {
                bolt.moveTo(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5);
                bolt.setVisualOnly(true);
                serverLevel.addFreshEntity(bolt);
            }
            serverLevel.sendParticles(ParticleTypes.POOF, spawn.getX() + 0.5, spawn.getY() + 1.0,
                    spawn.getZ() + 0.5, 40, 0.4, 0.8, 0.4, 0.05);
            serverLevel.playSound(null, spawn, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.5F, 0.8F);

            player.displayClientMessage(Component.literal("Matej has been summoned!"), true);
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
