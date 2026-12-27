package com.example.divinekatana;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Abilities {
    private static final Map<String, Long> READY_AT = new HashMap<>();

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(CommandManager.literal("divine")
                .then(CommandManager.literal("cleave").executes(ctx -> use(ctx.getSource(), "cleave", 5)))
                .then(CommandManager.literal("orb").executes(ctx -> use(ctx.getSource(), "orb", 10)))
                .then(CommandManager.literal("domain").executes(ctx -> use(ctx.getSource(), "domain", 30)))));
    }

    private static int use(ServerCommandSource source, String name, int seconds) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        if (!player.getMainHandStack().isOf(DivineKatana.DIVINE_KATANA)) {
            player.sendMessage(Text.literal("Hold the Divine Katana first."), true);
            return 0;
        }
        var tags = player.getCommandTags();
        String form = tags.contains("divine_angel") ? "angel" : tags.contains("divine_demon") ? "demon"
            : tags.contains("divine_archangel") ? "archangel" : null;
        if (form == null) {
            player.sendMessage(Text.literal("Pick a form first (Z, G or V)."), true);
            return 0;
        }
        ServerWorld world = player.getServerWorld();
        String key = player.getUuidAsString() + form + name;
        long now = world.getServer().getTicks();
        long wait = READY_AT.getOrDefault(key, 0L) - now;
        // A leftover time from another world is ignored
        if (wait > 0 && wait <= seconds * 20L) {
            player.sendMessage(Text.literal("Recharging: " + (wait / 20 + 1) + "s"), true);
            return 0;
        }
        READY_AT.put(key, now + seconds * 20L);
        String move = switch (form + " " + name) {
            case "angel cleave" -> { holyLance(world, player); yield "Holy Lance"; }
            case "angel orb" -> { featherBurst(world, player); yield "Feather Burst"; }
            case "angel domain" -> { judgment(world, player); yield "Heaven's Judgment"; }
            case "demon cleave" -> { bloodSlash(world, player); yield "Blood Slash"; }
            case "demon orb" -> { orb(world, player); yield "Abyss Pull"; }
            case "demon domain" -> { hellfire(world, player); yield "Hellfire Ring"; }
            case "archangel cleave" -> { cleave(world, player); yield "Rift Cleave"; }
            case "archangel orb" -> { orb(world, player); yield "Void Orb"; }
            default -> { domain(world, player); yield "Divine Sanctuary"; }
        };
        player.sendMessage(Text.literal(move + "!"), true);
        return 1;
    }

    private static Set<LivingEntity> line(ServerWorld world, ServerPlayerEntity player, int length, SimpleParticleType particle) {
        Set<LivingEntity> hit = new HashSet<>();
        for (int i = 2; i <= length; i++) {
            Vec3d p = player.getEyePos().add(player.getRotationVector().multiply(i));
            world.spawnParticles(particle, p.x, p.y - 0.3, p.z, 6, 0.3, 0.2, 0.3, 0.01);
            hit.addAll(near(world, player, p, 2.0));
        }
        return hit;
    }

    private static void hurt(ServerPlayerEntity player, LivingEntity target, float amount) {
        target.damage(player.getDamageSources().playerAttack(player), amount);
    }

    private static void holyLance(ServerWorld world, ServerPlayerEntity player) {
        for (LivingEntity e : line(world, player, 18, ParticleTypes.END_ROD)) {
            hurt(player, e, 14f);
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 20 * 6, 0));
        }
        world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, 1f, 1.8f);
    }

    private static void featherBurst(ServerWorld world, ServerPlayerEntity player) {
        world.spawnParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 200, 0.3, 0.3, 0.3, 0.4);
        for (LivingEntity e : near(world, player, player.getPos(), 7)) {
            hurt(player, e, 8f);
            e.setVelocity(e.getPos().subtract(player.getPos()).normalize().multiply(1.5).add(0, 0.6, 0));
            e.velocityModified = true;
        }
        player.heal(8f);
    }

    private static void judgment(ServerWorld world, ServerPlayerEntity player) {
        for (LivingEntity e : near(world, player, player.getPos(), 12)) {
            LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
            if (bolt != null) {
                bolt.refreshPositionAfterTeleport(e.getPos());
                bolt.setCosmetic(true);
                world.spawnEntity(bolt);
            }
            hurt(player, e, 18f);
        }
    }

    private static void bloodSlash(ServerWorld world, ServerPlayerEntity player) {
        for (LivingEntity e : line(world, player, 9, ParticleTypes.CRIMSON_SPORE)) {
            hurt(player, e, 16f);
            player.heal(3f);
        }
        world.spawnParticles(ParticleTypes.SWEEP_ATTACK, player.getX(), player.getY() + 1, player.getZ(), 8, 1.5, 0.3, 1.5, 0);
        world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1f, 0.5f);
    }

    private static void hellfire(ServerWorld world, ServerPlayerEntity player) {
        for (int i = 0; i < 120; i++) {
            double a = Math.toRadians(i * 3);
            for (int r = 3; r <= 9; r += 3) {
                world.spawnParticles(ParticleTypes.FLAME, player.getX() + Math.cos(a) * r, player.getY() + 0.2,
                    player.getZ() + Math.sin(a) * r, 1, 0, 0.2, 0, 0.01);
            }
        }
        for (LivingEntity e : near(world, player, player.getPos(), 9)) {
            e.setOnFireFor(8);
            hurt(player, e, 14f);
        }
        world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 2f, 0.5f);
    }

    private static List<LivingEntity> near(ServerWorld world, ServerPlayerEntity player, Vec3d center, double radius) {
        return world.getEntitiesByClass(LivingEntity.class, Box.of(center, radius * 2, radius * 2, radius * 2),
            e -> e != player && e.isAlive() && e.getPos().distanceTo(center) <= radius);
    }

    private static void cleave(ServerWorld world, ServerPlayerEntity player) {
        Vec3d look = player.getRotationVector();
        Set<LivingEntity> hit = new HashSet<>();
        for (int i = 2; i <= 12; i++) {
            Vec3d p = player.getEyePos().add(look.multiply(i));
            world.spawnParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y - 0.3, p.z, 2, 0.4, 0.2, 0.4, 0);
            hit.addAll(near(world, player, p, 2.0));
        }
        hit.forEach(e -> e.damage(player.getDamageSources().playerAttack(player), 14f));
        world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1f, 0.6f);
    }

    private static void orb(ServerWorld world, ServerPlayerEntity player) {
        Vec3d center = player.getEyePos().add(player.getRotationVector().multiply(8));
        world.spawnParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z, 300, 0.5, 0.5, 0.5, 0.3);
        world.spawnParticles(ParticleTypes.FLASH, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        for (LivingEntity e : near(world, player, center, 7)) {
            e.damage(player.getDamageSources().playerAttack(player), 12f);
            e.setVelocity(center.subtract(e.getPos()).multiply(0.3));
            e.velocityModified = true;
        }
        world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 1f, 1f);
    }

    private static void domain(ServerWorld world, ServerPlayerEntity player) {
        for (int i = 0; i < 180; i++) {
            double a = Math.toRadians(i * 2);
            for (int h = 0; h < 4; h++) {
                world.spawnParticles(h % 2 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.END_ROD,
                    player.getX() + Math.cos(a) * 10, player.getY() + h, player.getZ() + Math.sin(a) * 10, 1, 0, 0, 0, 0);
            }
        }
        for (LivingEntity e : near(world, player, player.getPos(), 10)) {
            e.damage(player.getDamageSources().playerAttack(player), 18f);
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 20 * 8, 4));
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 20 * 8, 0));
        }
        world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, 2f, 0.5f);
    }
}
