package com.example.onesie.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Mob corpo a corpo com combo de soco (clipe Punch_Combo_1) e malha esqueletal; base de Omz, Crystal, Lily e Roxy. */
public abstract class BrawlerEntity extends Monster {
    /** Escala de todos os mobs em relação ao modelo base de 1,8 blocos (hitbox, render, alcance e passada). */
    public static final float SCALE = 1.5F;
    /** Duração do combo em ticks (clipe Punch_Combo_1 = 2,2 s = 44 ticks). */
    public static final int ATTACK_LENGTH = 44;
    /** Tick (desde o início do ataque) em que cada soco acerta: frames 19 e 40 do clipe a 30 fps. */
    private static final int[] HIT_TICKS = {13, 27};
    private static final int COOLDOWN_AFTER_ATTACK = 20;

    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICKS =
            SynchedEntityData.defineId(BrawlerEntity.class, EntityDataSerializers.INT);

    private int attackCooldown;

    // Somente cliente: velocidade (blocos/tick) e distância percorrida, para sincronizar as pernas ao chão.
    public float animSpeed, animSpeedO, animDist, animDistO;

    protected BrawlerEntity(EntityType<? extends BrawlerEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new BrawlerMeleeGoal(this, 1.0D, false));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ATTACK_TICKS, 0);
    }

    public int getAttackTicks() {
        return this.entityData.get(DATA_ATTACK_TICKS);
    }

    public boolean isAttacking() {
        return getAttackTicks() > 0;
    }

    public boolean canStartAttack() {
        return !isAttacking() && this.attackCooldown <= 0;
    }

    public void startAttack() {
        if (canStartAttack()) {
            this.entityData.set(DATA_ATTACK_TICKS, ATTACK_LENGTH);
        }
    }

    /** Parado enquanto soca. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isAttacking();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide) {
            if (this.attackCooldown > 0) this.attackCooldown--;
            int t = getAttackTicks();
            if (t > 0) {
                int elapsed = ATTACK_LENGTH - t;
                LivingEntity target = getTarget();
                if (target != null && target.isAlive()) {
                    this.getLookControl().setLookAt(target, 60.0F, 60.0F);
                    double reach = this.getBbWidth() * 2.0D + target.getBbWidth() + 0.6D;
                    for (int hit : HIT_TICKS) {
                        if (hit == elapsed && this.distanceToSqr(target) <= reach * reach) {
                            this.doHurtTarget(target);
                        }
                    }
                }
                this.entityData.set(DATA_ATTACK_TICKS, t - 1);
                if (t - 1 == 0) this.attackCooldown = COOLDOWN_AFTER_ATTACK;
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.animSpeedO = this.animSpeed;
            this.animDistO = this.animDist;
            double dx = this.getX() - this.xo;
            double dz = this.getZ() - this.zo;
            float moved = (float) Math.sqrt(dx * dx + dz * dz);
            this.animSpeed += (moved - this.animSpeed) * 0.4F;
            this.animDist += this.animSpeed;
        }
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return 1.62F * SCALE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.GENERIC_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GENERIC_DEATH;
    }
}
