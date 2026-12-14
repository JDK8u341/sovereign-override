package com.sovereign.override.defense;

import com.sovereign.override.config.SovereignConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Smart Threat Intelligence Engine:
 * Automatically learns hostile mod namespaces & packages from intercepted calls or combat,
 * while strictly safeguarding tamed pets, villagers, and vanilla passive animals from auto-targeting.
 */
public final class ThreatIntelligence {
    private static final Set<String> LEARNED_HOSTILE_PACKAGES = ConcurrentHashMap.newKeySet();
    private static final Set<String> LEARNED_HOSTILE_NAMESPACES = ConcurrentHashMap.newKeySet();

    private ThreatIntelligence() {}

    public static void learnHostileCaller(CallerInspector.CallerOrigin origin) {
        if (origin == null) {
            return;
        }
        String pkg = origin.inferredPackage();
        if (pkg != null && !pkg.isEmpty() && !"minecraft".equals(pkg) && !"unknown".equals(pkg)) {
            LEARNED_HOSTILE_PACKAGES.add(pkg);
        }
    }

    public static void learnHostileEntity(Entity entity) {
        if (entity == null || entity instanceof Player) {
            return;
        }
        ResourceLocation key = EntityType.getKey(entity.getType());
        if (key != null && !"minecraft".equals(key.getNamespace())) {
            LEARNED_HOSTILE_NAMESPACES.add(key.getNamespace());
        }
        String cls = entity.getClass().getName();
        String[] parts = cls.split("\\.");
        if (parts.length >= 3 && !cls.startsWith("net.minecraft.")) {
            LEARNED_HOSTILE_PACKAGES.add(parts[0] + "." + parts[1] + "." + parts[2]);
        }
    }

    public static boolean isProtectedFriendly(Entity entity) {
        if (entity == null || entity instanceof Player) {
            return true;
        }
        if (entity instanceof TamableAnimal tamable && tamable.isTame()) {
            return true;
        }
        if (entity instanceof AbstractVillager || entity instanceof IronGolem) {
            return true;
        }
        ResourceLocation key = EntityType.getKey(entity.getType());
        if (key != null) {
            if (SovereignConfig.server().friendlyNamespaces.contains(key.getNamespace())) {
                return true;
            }
            if ("minecraft".equals(key.getNamespace())) {
                if (entity instanceof Animal || entity instanceof AmbientCreature || entity instanceof WaterAnimal) {
                    return !(entity instanceof Enemy);
                }
            }
        }
        return false;
    }

    public static boolean isAutoThreat(Entity entity, Player observer) {
        if (entity == null || entity == observer || !(entity instanceof LivingEntity living)) {
            return false;
        }
        if (entity instanceof Player) {
            return false;
        }
        if (EntityControlRegistry.isStripped(entity.getUUID()) || EntityControlRegistry.isHijacked(entity.getUUID())) {
            return true;
        }
        if (isProtectedFriendly(entity)) {
            return false;
        }

        ResourceLocation key = EntityType.getKey(entity.getType());
        if (key != null) {
            String ns = key.getNamespace();
            if (SovereignConfig.server().knownHostileNamespaces.contains(ns) || LEARNED_HOSTILE_NAMESPACES.contains(ns)) {
                return true;
            }
        }

        String className = entity.getClass().getName();
        for (String pkg : LEARNED_HOSTILE_PACKAGES) {
            if (className.startsWith(pkg)) {
                return true;
            }
        }

        if (entity instanceof Enemy) {
            return true;
        }
        if (entity instanceof Mob mob && mob.getTarget() == observer) {
            return true;
        }
        // Any modded living entity that has unnatural invulnerability flags is suspicious
        return key != null && !"minecraft".equals(key.getNamespace()) && living.isInvulnerable();
    }

    public static boolean isKnownOrLearnedHostileCaller(CallerInspector.CallerOrigin origin) {
        if (origin == null) {
            return false;
        }
        String pkg = origin.inferredPackage();
        if (pkg == null || "minecraft".equals(pkg) || "unknown".equals(pkg)) {
            return false;
        }
        if (LEARNED_HOSTILE_PACKAGES.contains(pkg)) {
            return true;
        }
        String lowerCls = origin.className().toLowerCase();
        if (lowerCls.contains("testhorrordummy")) {
            return true;
        }
        if (lowerCls.startsWith("com.sp.") || lowerCls.contains("horrormessages") || lowerCls.contains("enhancedvisuals")) {
            return true;
        }
        for (String ns : SovereignConfig.server().knownHostileNamespaces) {
            String token = ns.replace("-", "").replace("_", "");
            if (token.length() >= 5 && lowerCls.replace("_", "").contains(token)) {
                return true;
            }
        }
        return false;
    }

    public static Set<String> getLearnedHostilePackages() {
        return Collections.unmodifiableSet(LEARNED_HOSTILE_PACKAGES);
    }

    public static Set<String> getLearnedHostileNamespaces() {
        return Collections.unmodifiableSet(LEARNED_HOSTILE_NAMESPACES);
    }

    public static void clearLearned() {
        LEARNED_HOSTILE_PACKAGES.clear();
        LEARNED_HOSTILE_NAMESPACES.clear();
    }
}
