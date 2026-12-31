package com.ironman;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.command.argument.EnumArgumentType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class IronManMod implements ModInitializer {
    public static final String MOD_ID = "ironman";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Item ARC_REACTOR;
    public static EntityType<HulkbusterEntity> HULKBUSTER_ENTITY;

    public static SoundEvent NANOTECH_DEPLOY_SOUND;
    public static SoundEvent SUIT_RETRACT_SOUND;
    public static SoundEvent GANTRY_STEP_SOUND;
    public static SoundEvent REACTOR_EMPTY_SOUND;
    public static SoundEvent HULKBUSTER_DEPLOY_SOUND;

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
                    .then(CommandManager.argument("suit", EnumArgumentType.enumArgument(SuitType.class))
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            SuitType suit = ctx.getArgument("suit", SuitType.class);
                            triggerSuitAction(player, suit, false);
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

    public static void triggerSuitAction(PlayerEntity player, SuitType suit, boolean fromClientMenu) {
        World world = player.getWorld();
        if (world.isClient) {
            return;
        }

        ItemStack reactor = findChargedReactor(player, suit.getEnergyCost());
        if (reactor.isEmpty()) {
            world.playSound(null, player.getBlockPos(), REACTOR_EMPTY_SOUND, SoundCategory.PLAYERS, 1.0f, 1.0f);
            player.sendMessage(Text.literal("Arc Reactor charge kam hai (" + suit.getEnergyCost() + " chahiye)."), true);
            return;
        }

        ArcReactorItem.consumeCharge(reactor, suit.getEnergyCost());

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
        SoundEvent sound = switch (suit.getDeployMode()) {
            case NANOTECH -> NANOTECH_DEPLOY_SOUND;
            case GANTRY -> GANTRY_STEP_SOUND;
            case MECH -> HULKBUSTER_DEPLOY_SOUND;
        };
        world.playSound(null, player.getBlockPos(), sound, SoundCategory.PLAYERS, 1.0f, 1.0f);
        spawnParticles(world, player, fromClientMenu ? 18 : 12);
        player.sendMessage(Text.literal(suit.name() + " equip ho gaya."), true);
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
        // Armor item registry jodne ke baad yahan SuitType ke hisab se pieces lagayenge.
        player.sendMessage(Text.literal("Deploying " + suit.name() + " (" + suit.getDeployMode() + ")"), false);
    }

    private static ItemStack findChargedReactor(PlayerEntity player, int neededCharge) {
        for (ItemStack stack : player.getInventory().main) {
            if (stack.getItem() instanceof ArcReactorItem && ArcReactorItem.getCharge(stack) >= neededCharge) {
                return stack;
            }
        }
        for (ItemStack stack : player.getInventory().offHand) {
            if (stack.getItem() instanceof ArcReactorItem && ArcReactorItem.getCharge(stack) >= neededCharge) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void spawnParticles(World world, PlayerEntity player, int count) {
        if (world instanceof net.minecraft.server.world.ServerWorld serverWorld) {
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
