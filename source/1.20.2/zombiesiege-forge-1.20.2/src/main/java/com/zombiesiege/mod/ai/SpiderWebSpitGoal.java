package com.zombiesiege.mod.ai;

import com.zombiesiege.mod.entity.ThrownWebEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.EnumSet;

/**
 * Lets spiders spit a cobweb projectile at a targeted player within 3..14 blocks
 * if the player does not already have Slowness.
 */
public class SpiderWebSpitGoal extends Goal {
    private static final int SPIT_COOLDOWN_TICKS = 90; // 4.5s cooldown
    private static final double MIN_RANGE_SQ = 9.0D;    // 3 blocks
    private static final double MAX_RANGE_SQ = 196.0D;  // 14 blocks

    private final Spider spider;
    private int cooldownTicks = 20;
    private int checkCooldown;

    public SpiderWebSpitGoal(Spider spider) {
        this.spider = spider;
        this.setFlags(EnumSet.noneOf(Goal.Flag.class));
        this.checkCooldown = Math.abs(spider.getId()) % 10;
    }

    @Override
    public boolean canUse() {
        if (this.cooldownTicks > 0) {
            this.cooldownTicks--;
            return false;
        }
        if (this.checkCooldown > 0) {
            this.checkCooldown--;
            return false;
        }
        this.checkCooldown = 10;

        LivingEntity target = this.spider.getTarget();
        if (!(target instanceof Player player) || !player.isAlive()
                || player.isCreative() || player.isSpectator()) {
            return false;
        }
        if (player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
            return false;
        }

        double distSq = this.spider.distanceToSqr(player);
        if (distSq < MIN_RANGE_SQ || distSq > MAX_RANGE_SQ) {
            return false;
        }
        return this.spider.getSensing().hasLineOfSight(player);
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }

    @Override
    public void start() {
        LivingEntity target = this.spider.getTarget();
        if (!(target instanceof Player player) || !player.isAlive()
                || player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
            return;
        }

        Level level = this.spider.level();
        ThrownWebEntity web = new ThrownWebEntity(level, this.spider);
        double dx = player.getX() - web.getX();
        double dy = (player.getY() + player.getBbHeight() * 0.5D) - web.getY();
        double dz = player.getZ() - web.getZ();
        double horiz = Math.hypot(dx, dz);

        web.shoot(dx, dy + horiz * 0.06D, dz, 1.15F, 1.5F);
        level.addFreshEntity(web);

        level.playSound(null, this.spider.getX(), this.spider.getY(), this.spider.getZ(),
                SoundEvents.LLAMA_SPIT, SoundSource.HOSTILE, 0.7F, 1.25F);

        this.cooldownTicks = SPIT_COOLDOWN_TICKS;
    }
}
