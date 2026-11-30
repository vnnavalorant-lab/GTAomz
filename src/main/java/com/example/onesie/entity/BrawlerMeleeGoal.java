package com.example.onesie.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

/** Persegue o alvo e dispara o combo de soco (a animação decide quando o dano acontece). */
public class BrawlerMeleeGoal extends MeleeAttackGoal {
    private final BrawlerEntity brawler;

    public BrawlerMeleeGoal(BrawlerEntity mob, double speedModifier, boolean followUnseen) {
        super(mob, speedModifier, followUnseen);
        this.brawler = mob;
    }

    @Override
    protected void checkAndPerformAttack(LivingEntity target, double distSqr) {
        if (distSqr <= this.getAttackReachSqr(target) && this.brawler.canStartAttack()) {
            this.brawler.startAttack();
        }
    }

    @Override
    protected double getAttackReachSqr(LivingEntity target) {
        double reach = 2.0D * BrawlerEntity.SCALE;
        return reach * reach + target.getBbWidth();
    }
}
