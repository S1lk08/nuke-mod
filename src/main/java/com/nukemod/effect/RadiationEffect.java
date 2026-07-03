package com.nukemod.effect;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.server.world.ServerWorld;

public class RadiationEffect extends StatusEffect {

    public RadiationEffect() {
        super(StatusEffectCategory.HARMFUL, 0x6ee85a);
    }

    @Override
    public boolean applyUpdateEffect(ServerWorld world, LivingEntity entity, int amplifier) {
        // Radiation sickness: periodic damage that scales with amplifier (exposure level)
        float damage = 1.0f + amplifier;
        DamageSource source = entity.getDamageSources().create(DamageTypes.MAGIC);
        entity.damage(world, source, damage);

        // occasional geiger click / particle feedback is handled client side via packets
        return true;
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        // Ticks faster (more often) at higher amplifiers, i.e. worse exposure
        int interval = Math.max(20, 100 - amplifier * 15);
        return duration % interval == 0;
    }
}
