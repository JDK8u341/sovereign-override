package com.sovereign.override.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Built-in Phase 1 Stress-Test Horror Dummy ("Apex Countermeasure Target").
 * Intentionally simulates the worst dirty tricks from meta-horror mods:
 * 1) Overrides hurt() -> false & isInvulnerableTo() -> true (immune to vanilla weapons)
 * 2) Overrides setHealth(), kill(), discard(), remove() -> no-op (immune to /kill)
 * 3) Periodically attacks nearby players with direct setHealth(0), forced SURVIVAL gamemode,
 *    Darkness debuff, Inventory.clearContent(), and fake singleplayer disconnect!
 * 4) Attempts to respawn a clone if removed through non-Sovereign means.
 */
public class TestHorrorDummyEntity extends Monster {
    private int attackCooldown = 30;

    public TestHorrorDummyEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setCustomName(Component.literal("[TEST] Apex Horror Dummy"));
        this.setCustomNameVisible(true);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 100.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.ATTACK_DAMAGE, 20.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Simulates horror mobs that completely ignore hurt()
        return false;
    }

    @Override
    public void setHealth(float health) {
        // Simulates horror mobs that refuse to let HP drop below max
        if (health >= this.getMaxHealth()) {
            super.setHealth(health);
        }
    }

    @Override
    public void kill() {
        // Simulates /kill immunity!
    }

    @Override
    @SuppressWarnings("unchecked")
    public void remove(RemovalReason reason) {
        // Simulates overridden remove() + malicious resurrection attempt!
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel sl && reason == RemovalReason.KILLED) {
            TestHorrorDummyEntity clone = new TestHorrorDummyEntity((EntityType<? extends Monster>) this.getType(), sl);
            clone.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
            sl.addFreshEntity(clone);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel sl)) {
            return;
        }
        if (--attackCooldown > 0) {
            return;
        }
        attackCooldown = 40;

        List<ServerPlayer> victims = sl.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(8.0D));
        for (ServerPlayer victim : victims) {
            // Execute the full suite of horror-mod dirty tricks against nearby players!
            victim.setGameMode(GameType.SURVIVAL);
            victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 1));
            victim.setHealth(0.0F);
            victim.kill();
            victim.getInventory().clearContent();
            victim.connection.disconnect(Component.literal("[SIMULATED META-HORROR FAKE BAN]"));
        }
    }
}
