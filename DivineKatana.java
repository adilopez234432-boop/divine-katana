package com.example.divinekatana;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Identifier;

public class DivineKatana implements ModInitializer {
    public static final String MOD_ID = "divinekatana";
    public static final Item DIVINE_KATANA = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "divine_katana"),
        new SwordItem(ToolMaterials.NETHERITE, new Item.Settings().fireproof()
            // 1 (player) + 4 (netherite) + 15 = 20 damage
            .attributeModifiers(SwordItem.createAttributeModifiers(ToolMaterials.NETHERITE, 15, -2.4f)))
    );
    public static final Item DIVINE_STONE = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "divine_stone"),
        new Item(new Item.Settings().fireproof())
    );

    private static final String ANGEL = "divine_angel";
    private static final String DEMON = "divine_demon";
    private static final String ARCHANGEL = "divine_archangel";

    @Override
    public void onInitialize() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> entries.add(DIVINE_KATANA));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries -> entries.add(DIVINE_STONE));
        Abilities.register();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("divine")
                .then(CommandManager.literal("angel").executes(ctx -> setMode(ctx.getSource(), Mode.ANGEL)))
                .then(CommandManager.literal("demon").executes(ctx -> setMode(ctx.getSource(), Mode.DEMON)))
                .then(CommandManager.literal("archangel").executes(ctx -> setMode(ctx.getSource(), Mode.ARCHANGEL)))
                .then(CommandManager.literal("off").executes(ctx -> setMode(ctx.getSource(), Mode.OFF)))
                .then(CommandManager.literal("pulse").executes(ctx -> pulse(ctx.getSource())))
            );
        });

        ServerTickEvents.END_WORLD_TICK.register(DivineKatana::renderParticleWings);
    }

    private enum Mode { ANGEL, DEMON, ARCHANGEL, OFF }

    private static int setMode(ServerCommandSource source, Mode mode) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        player.removeCommandTag(ANGEL);
        player.removeCommandTag(DEMON);
        player.removeCommandTag(ARCHANGEL);

        if (mode == Mode.OFF) {
            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().flying = false;
                player.getAbilities().allowFlying = false;
            }
            player.sendAbilitiesUpdate();
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 100, 0, false, false));
            source.sendFeedback(() -> net.minecraft.text.Text.literal("Divine power sealed."), false);
            return Command.SINGLE_SUCCESS;
        }

        player.getAbilities().allowFlying = true;
        player.getAbilities().flying = true;
        player.sendAbilitiesUpdate();

        switch (mode) {
            case ANGEL -> {
                player.addCommandTag(ANGEL);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 20 * 30, 1, false, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 20 * 60, 0, false, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 60, 1, false, true));
            }
            case DEMON -> {
                player.addCommandTag(DEMON);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 20 * 60, 0, false, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 20 * 30, 0, false, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 60, 1, false, true));
            }
            case ARCHANGEL -> {
                player.addCommandTag(ARCHANGEL);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 20 * 60, 1, false, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 20 * 60, 1, false, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 20 * 60, 0, false, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 60, 2, false, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 20 * 60, 0, false, true));
            }
            default -> { }
        }
        source.sendFeedback(() -> net.minecraft.text.Text.literal("Divine form activated: " + mode.name()), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int pulse(ServerCommandSource source) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        boolean angel = player.getCommandTags().contains(ANGEL) || player.getCommandTags().contains(ARCHANGEL);
        boolean demon = player.getCommandTags().contains(DEMON) || player.getCommandTags().contains(ARCHANGEL);
        if (!angel && !demon) {
            source.sendFeedback(() -> net.minecraft.text.Text.literal("Choose a form first with Z, X, or V."), false);
            return 0;
        }
        if (angel) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 20 * 12, 2, false, true));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 20 * 12, 1, false, true));
        }
        if (demon) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 20 * 12, 1, false, true));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 20 * 12, 0, false, true));
        }
        player.getWorld().playSound(null, player.getBlockPos(), net.minecraft.sound.SoundEvents.BLOCK_BEACON_POWER_SELECT,
            net.minecraft.sound.SoundCategory.PLAYERS, 0.8f, angel && demon ? 1.4f : 1.0f);
        source.sendFeedback(() -> net.minecraft.text.Text.literal("Your form releases a protective pulse!"), false);
        return Command.SINGLE_SUCCESS;
    }

    private static void renderParticleWings(ServerWorld world) {
        if (world.getTime() % 4 != 0) return;
        for (ServerPlayerEntity player : world.getPlayers()) {
            boolean angel = player.getCommandTags().contains(ANGEL) || player.getCommandTags().contains(ARCHANGEL);
            boolean demon = player.getCommandTags().contains(DEMON) || player.getCommandTags().contains(ARCHANGEL);
            if (!angel && !demon) continue;
            if (angel) spawnWing(world, player, -1, true);
            if (demon) spawnWing(world, player, 1, false);
        }
    }

    private static void spawnWing(ServerWorld world, ServerPlayerEntity player, int side, boolean holy) {
        var particle = holy ? ParticleTypes.END_ROD : ParticleTypes.SOUL;
        double yaw = Math.toRadians(player.getYaw());
        double backX = Math.sin(yaw) * 0.28;
        double backZ = -Math.cos(yaw) * 0.28;
        for (int row = 0; row < 7; row++) {
            for (int feather = 0; feather < 4; feather++) {
                double outward = 0.28 + row * 0.13;
                double height = 1.05 + row * 0.11 - feather * 0.10;
                double x = player.getX() + Math.cos(yaw) * side * outward + backX - Math.sin(yaw) * feather * 0.07;
                double z = player.getZ() + Math.sin(yaw) * side * outward + backZ + Math.cos(yaw) * feather * 0.07;
                world.spawnParticles(particle, x, player.getY() + height, z, 1, 0.025, 0.035, 0.025, 0.005);
            }
        }
    }
}
