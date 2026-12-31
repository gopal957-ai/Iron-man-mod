package com.ironman;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.command.CommandSource;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.joml.Vector3f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.Locale;

public class IronManMod implements ModInitializer {
    public static final String MOD_ID = "ironman";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Item ARC_REACTOR;
    public static EntityType<HulkbusterEntity> HULKBUSTER_ENTITY;
    public static EntityType<MissileEntity> MISSILE_ENTITY;

    public static SoundEvent NANOTECH_DEPLOY_SOUND;
    public static SoundEvent SUIT_RETRACT_SOUND;
    public static SoundEvent GANTRY_STEP_SOUND;
    public static SoundEvent REACTOR_EMPTY_SOUND;
    public static SoundEvent HULKBUSTER_DEPLOY_SOUND;

    private static final SuggestionProvider<net.minecraft.server.command.ServerCommandSource> SUIT_SUGGESTIONS =
        (ctx, builder) -> CommandSource.suggestMatching(
            Arrays.stream(SuitType.values()).map(Enum::name), builder
        );

    private static final SuggestionProvider<net.minecraft.server.command.ServerCommandSource> POWER_SUGGESTIONS =
        (ctx, builder) -> CommandSource.suggestMatching(
            Arrays.stream(PowerType.values()).map(Enum::name), builder
        );

    @Override
    public void onInitialize() {
        ARC_REACTOR = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "arc_reactor"),
            new ArcReactorItem(new Item.Settings().maxCount(1))
        );

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries ->
            entries.add(ARC_REACTOR)
        );

        HULKBUSTER_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(MOD_ID, "hulkbuster"),
            EntityType.Builder.create(HulkbusterEntity::new, SpawnGroup.MISC)
                .dimensions(2.2f, 3.4f)
                .build()
        );
        FabricDefaultAttributeRegistry.register(HULKBUSTER_ENTITY, HulkbusterEntity.createAttributes());

        MISSILE_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(MOD_ID, "shoulder_missile"),
            EntityType.Builder.<MissileEntity>create(MissileEntity::new, SpawnGroup.MISC)
                .dimensions(0.35f, 0.35f)
                .build()
        );

        NANOTECH_DEPLOY_SOUND = registerSound("nanotech_deploy");
        SUIT_RETRACT_SOUND = registerSound("suit_retract");
        GANTRY_STEP_SOUND = registerSound("gantry_step");
        REACTOR_EMPTY_SOUND = registerSound("reactor_empty");
        HULKBUSTER_DEPLOY_SOUND = registerSound("hulkbuster_deploy");

        registerCommands();
        LOGGER.info("Iron Man mod initialized.");
    }

    private static SoundEvent registerSound(String name) {
        Identifier id = Identifier.of(MOD_ID, name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    private void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(CommandManager.literal("ironman")
                .then(CommandManager.literal("deploy")
                    .then(CommandManager.argument("suit", StringArgumentType.word())
                        .suggests(SUIT_SUGGESTIONS)
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            String raw = StringArgumentType.getString(ctx, "suit").toUpperCase(Locale.ROOT);
                            SuitType suit = parseSuit(raw, player);
                            if (suit == null) {
                                return 0;
                            }
                            triggerSuitAction(player, suit, false);
                            return 1;
                        })
                    )
                )
                .then(CommandManager.literal("power")
                    .then(CommandManager.argument("power", StringArgumentType.word())
                        .suggests(POWER_SUGGESTIONS)
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            String raw = StringArgumentType.getString(ctx, "power").toUpperCase(Locale.ROOT);
                            PowerType power = parsePower(raw, player);
                            if (power == null) {
                                return 0;
                            }
                            triggerPowerAction(player, power);
                            return 1;
                        })
                    )
                )
                .then(CommandManager.literal("retract")
                    .executes(ctx -> {
                        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                        retractSuit(player);
                        return 1;
                    })
                )
            )
        );
    }

    private static SuitType parseSuit(String name, ServerPlayerEntity player) {
        try {
            return SuitType.valueOf(name);
        } catch (IllegalArgumentException e) {
            player.sendMessage(Text.literal("Invalid suit: " + name), false);
            return null;
        }
    }

    private static PowerType parsePower(String name, ServerPlayerEntity player) {
        try {
            return PowerType.valueOf(name);
        } catch (IllegalArgumentException e) {
            player.sendMessage(Text.literal("Invalid power: " + name), false);
            return null;
        }
    }

    private static int getSuitEnergyCost(SuitType suit) {
        return switch (suit.name()) {
            case "MARK_3" -> 15;
            case "MARK_15" -> 20;
            case "MARK_85", "MARK_86" -> 25;
            case "HULKBUSTER" -> 45;
            default -> 20;
        };
    }

    private static String getSuitDeployMode(SuitType suit) {
        return switch (suit.name()) {
            case "MARK_3", "MARK_15" -> "GANTRY";
            case "HULKBUSTER" -> "MECH";
            default -> "NANOTECH";
        };
    }

    public static void triggerSuitAction(PlayerEntity player, SuitType suit, boolean fromClientMenu) {
        World world = player.getWorld();
        if (world.isClient) {
            return;
        }

        int cost = getSuitEnergyCost(suit);
        ItemStack reactor = findChargedReactor(player, cost);
        if (reactor.isEmpty()) {
            world.playSound(null, player.getBlockPos(), REACTOR_EMPTY_SOUND, SoundCategory.PLAYERS, 1.0f, 1.0f);
            player.sendMessage(Text.literal("Arc Reactor charge kam hai (" + cost + " chahiye)."), true);
            return;
        }

        consumeReactorCharge(reactor, cost);

        if (suit == SuitType.HULKBUSTER) {
            HulkbusterEntity mech = HULKBUSTER_ENTITY.create(world);
            if (mech != null) {
                mech.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), player.getYaw(), 0.0f);
                world.spawnEntity(mech);
                player.startRiding(mech);
            }
            world.playSound(null, player.getBlockPos(), HULKBUSTER_DEPLOY_SOUND, SoundCategory.PLAYERS, 1.0f, 1.0f);
            spawnParticles(world, player, 28);
            player.sendMessage(Text.literal("Hulkbuster deploy ho gaya!"), true);
            return;
        }

        equipArmorPlaceholder(player, suit);
        String mode = getSuitDeployMode(suit);
        SoundEvent sound = switch (mode) {
            case "GANTRY" -> GANTRY_STEP_SOUND;
            case "MECH" -> HULKBUSTER_DEPLOY_SOUND;
            default -> NANOTECH_DEPLOY_SOUND;
        };
        world.playSound(null, player.getBlockPos(), sound, SoundCategory.PLAYERS, 1.0f, 1.0f);
        spawnParticles(world, player, fromClientMenu ? 18 : 12);
        player.sendMessage(Text.literal(suit.name() + " equip ho gaya."), true);
    }

    public static void triggerPowerAction(ServerPlayerEntity player, PowerType power) {
        World world = player.getWorld();
        if (!(world instanceof ServerWorld serverWorld)) {
            return;
        }

        int cost = power.getEnergyCost();
        ItemStack reactor = findChargedReactor(player, cost);
        if (reactor.isEmpty()) {
            world.playSound(null, player.getBlockPos(), REACTOR_EMPTY_SOUND, SoundCategory.PLAYERS, 1.0f, 1.0f);
            player.sendMessage(Text.literal("Arc Reactor charge kam hai (" + cost + " chahiye)."), true);
            return;
        }

        consumeReactorCharge(reactor, cost);

        switch (power) {
            case REPULSOR -> {
                spawnBlueBeam(serverWorld, player, 18.0, 0.35, 8.0f);
                applyBeamKnockback(serverWorld, player, 18.0, 1.4);
                world.playSound(null, player.getBlockPos(), NANOTECH_DEPLOY_SOUND, SoundCategory.PLAYERS, 1.0f, 1.35f);
            }
            case UNIBEAM -> {
                spawnBlueBeam(serverWorld, player, 32.0, 0.65, 16.0f);
                applyBeamKnockback(serverWorld, player, 32.0, 2.2);
                Vec3d back = player.getRotationVec(1.0f).multiply(-0.35);
                player.addVelocity(back.x, 0.05, back.z);
                player.velocityModified = true;
                world.playSound(null, player.getBlockPos(), HULKBUSTER_DEPLOY_SOUND, SoundCategory.PLAYERS, 1.2f, 0.85f);
            }
            case MISSILES -> {
                launchShoulderMissiles(serverWorld, player);
                world.playSound(null, player.getBlockPos(), NANOTECH_DEPLOY_SOUND, SoundCategory.PLAYERS, 1.1f, 0.75f);
            }
            case FLIGHT_BOOST -> {
                Vec3d look = player.getRotationVec(1.0f).normalize().multiply(1.85);
                player.setVelocity(look.x, Math.max(0.45, look.y + 0.35), look.z);
                player.velocityModified = true;
                serverWorld.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 0.5, player.getZ(), 24, 0.35, 0.25, 0.35, 0.08);
                world.playSound(null, player.getBlockPos(), GANTRY_STEP_SOUND, SoundCategory.PLAYERS, 1.1f, 1.4f);
            }
            case SHIELD -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 120, 2, false, false, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 120, 1, false, false, true));
                for (int i = 0; i < 36; i++) {
                    double angle = (2 * Math.PI * i) / 36.0;
                    double px = player.getX() + Math.cos(angle) * 1.3;
                    double pz = player.getZ() + Math.sin(angle) * 1.3;
                    serverWorld.spawnParticles(ParticleTypes.ELECTRIC_SPARK, px, player.getY() + 1.1, pz, 1, 0, 0, 0, 0.02);
                }
                world.playSound(null, player.getBlockPos(), SUIT_RETRACT_SOUND, SoundCategory.PLAYERS, 1.0f, 1.2f);
            }
        }
    }

    private static void spawnBlueBeam(
        ServerWorld world,
        ServerPlayerEntity player,
        double range,
        double step,
        float damage
    ) {
        Vec3d start = player.getEyePos().add(0, -0.25, 0);
        Vec3d dir = player.getRotationVec(1.0f).normalize();
        Vec3d end = start.add(dir.multiply(range));

        BlockHitResult hit = world.raycast(new RaycastContext(
            start, end,
            RaycastContext.ShapeType.OUTLINE,
            RaycastContext.FluidHandling.NONE,
            player
        ));
        double actualDist = hit.getType() == HitResult.Type.MISS
            ? range
            : start.distanceTo(hit.getPos());

        DustParticleEffect blueCore = new DustParticleEffect(new Vector3f(0.12f, 0.91f, 1.0f), 1.8f);
        DustParticleEffect outerGlow = new DustParticleEffect(new Vector3f(0.0f, 0.47f, 1.0f), 2.5f);

        for (double d = 0.6; d <= actualDist; d += step) {
            Vec3d p = start.add(dir.multiply(d));
            world.spawnParticles(blueCore, p.x, p.y, p.z, 2, 0.04, 0.04, 0.04, 0.0);
            world.spawnParticles(outerGlow, p.x, p.y, p.z, 2, 0.12, 0.12, 0.12, 0.01);
            if (((int) (d * 10)) % 12 == 0) {
                world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 2, 0.08, 0.08, 0.08, 0.04);
            }
        }

        Box beamBox = new Box(start, start.add(dir.multiply(actualDist))).expand(1.1);
        for (LivingEntity target : world.getEntitiesByClass(
            LivingEntity.class, beamBox, e -> e != player && e.isAlive()
        )) {
            target.damage(world.getDamageSources().playerAttack(player), damage);
        }
    }

    private static void applyBeamKnockback(
        ServerWorld world,
        ServerPlayerEntity player,
        double range,
        double strength
    ) {
        Vec3d dir = player.getRotationVec(1.0f).normalize();
        Box box = player.getBoundingBox().stretch(dir.multiply(range)).expand(1.4);
        for (LivingEntity target : world.getEntitiesByClass(
            LivingEntity.class, box, e -> e != player && e.isAlive()
        )) {
            target.addVelocity(dir.x * strength, 0.35, dir.z * strength);
            target.velocityModified = true;
        }
    }

    private static void launchShoulderMissiles(ServerWorld world, ServerPlayerEntity player) {
        Vec3d look = player.getRotationVec(1.0f).normalize();
        Vec3d right = look.crossProduct(new Vec3d(0, 1, 0)).normalize();

        double[] sides = {-0.95, 0.95};
        for (double side : sides) {
            MissileEntity missile = new MissileEntity(world, player);
            double sx = player.getX() + right.x * side + look.x * 0.6;
            double sy = player.getY() + 1.55 + look.y * 0.4;
            double sz = player.getZ() + right.z * side + look.z * 0.6;
            missile.refreshPositionAndAngles(sx, sy, sz, player.getYaw(), player.getPitch());
            missile.setVelocity(look.x * 2.4, look.y * 2.4 + 0.12, look.z * 2.4);
            world.spawnEntity(missile);
            world.spawnParticles(ParticleTypes.SMOKE, sx, sy, sz, 10, 0.15, 0.15, 0.15, 0.04);
        }
    }

    public static void retractSuit(PlayerEntity player) {
        World world = player.getWorld();
        if (world.isClient) {
            return;
        }

        if (player.getVehicle() instanceof HulkbusterEntity mech) {
            player.stopRiding();
            mech.discard();
        }

        player.equipStack(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.equipStack(EquipmentSlot.CHEST, ItemStack.EMPTY);
        player.equipStack(EquipmentSlot.LEGS, ItemStack.EMPTY);
        player.equipStack(EquipmentSlot.FEET, ItemStack.EMPTY);

        world.playSound(null, player.getBlockPos(), SUIT_RETRACT_SOUND, SoundCategory.PLAYERS, 1.0f, 1.0f);
        player.sendMessage(Text.literal("Suit retract ho gaya."), true);
    }

    private static void equipArmorPlaceholder(PlayerEntity player, SuitType suit) {
        player.sendMessage(Text.literal("Deploying " + suit.name() + " (" + getSuitDeployMode(suit) + ")"), false);
    }

    public static int getReactorCharge(ItemStack stack) {
        NbtComponent custom = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (custom == null) {
            return 100;
        }
        NbtCompound nbt = custom.copyNbt();
        return nbt.contains("Charge") ? nbt.getInt("Charge") : 100;
    }

    public static void consumeReactorCharge(ItemStack stack, int amount) {
        int current = getReactorCharge(stack);
        int next = Math.max(0, current - amount);
        NbtComponent custom = stack.get(DataComponentTypes.CUSTOM_DATA);
        NbtCompound nbt = custom != null ? custom.copyNbt() : new NbtCompound();
        nbt.putInt("Charge", next);
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
    }

    private static ItemStack findChargedReactor(PlayerEntity player, int neededCharge) {
        for (ItemStack stack : player.getInventory().main) {
            if (stack.getItem() instanceof ArcReactorItem && getReactorCharge(stack) >= neededCharge) {
                return stack;
            }
        }
        for (ItemStack stack : player.getInventory().offHand) {
            if (stack.getItem() instanceof ArcReactorItem && getReactorCharge(stack) >= neededCharge) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void spawnParticles(World world, PlayerEntity player, int count) {
        if (world instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(
                ParticleTypes.ELECTRIC_SPARK,
                player.getX(),
                player.getY() + 1.0,
                player.getZ(),
                count,
                0.6,
                0.8,
                0.6,
                0.05
            );
        }
    }
}
