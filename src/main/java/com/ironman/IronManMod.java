package com.ironman;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterials;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class IronManMod implements ModInitializer {
    public static final String MOD_ID = "ironman";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public record ArmorSet(Item helmet, Item chestplate, Item leggings, Item boots) {}

    public static Item ARC_REACTOR;
    public static final Map<SuitType, ArmorSet> SUIT_SETS = new EnumMap<>(SuitType.class);

    public static final RegistryKey<ItemGroup> IRONMAN_GROUP =
        RegistryKey.of(RegistryKeys.ITEM_GROUP, Identifier.of(MOD_ID, "main"));

    private static final Map<UUID, GantryJob> ACTIVE_GANTRY_JOBS = new HashMap<>();

    private record GantryJob(SuitType suit, int tickDelay, int step) {}

    public record SelectSuitPayload(String suitId) implements CustomPayload {
        public static final CustomPayload.Id<SelectSuitPayload> ID =
            new CustomPayload.Id<>(Identifier.of(MOD_ID, "select_suit"));
        public static final PacketCodec<PacketByteBuf, SelectSuitPayload> CODEC =
            PacketCodec.of(
                (value, buf) -> buf.writeString(value.suitId()),
                buf -> new SelectSuitPayload(buf.readString())
            );

        @Override
        public CustomPayload.Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record NanotechSuitPayload() implements CustomPayload {
        public static final CustomPayload.Id<NanotechSuitPayload> ID =
            new CustomPayload.Id<>(Identifier.of(MOD_ID, "nanotech_suit"));
        public static final PacketCodec<PacketByteBuf, NanotechSuitPayload> CODEC =
            PacketCodec.unit(new NanotechSuitPayload());

        @Override
        public CustomPayload.Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    @Override
    public void onInitialize() {
        ARC_REACTOR = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "arc_reactor"),
            new ArcReactorItem(new Item.Settings())
        );

        for (SuitType suit : SuitType.values()) {
            ArmorSet set = new ArmorSet(
                registerArmor(suit.id + "_helmet", ArmorItem.Type.HELMET),
                registerArmor(suit.id + "_chestplate", ArmorItem.Type.CHESTPLATE),
                registerArmor(suit.id + "_leggings", ArmorItem.Type.LEGGINGS),
                registerArmor(suit.id + "_boots", ArmorItem.Type.BOOTS)
            );
            SUIT_SETS.put(suit, set);
        }

        Registry.register(
            Registries.ITEM_GROUP,
            IRONMAN_GROUP,
            FabricItemGroup.builder()
                .displayName(Text.literal("Iron Man"))
                .icon(() -> new ItemStack(ARC_REACTOR))
                .entries((displayContext, entries) -> {
                    entries.add(ARC_REACTOR);
                    for (SuitType suit : SuitType.values()) {
                        ArmorSet set = SUIT_SETS.get(suit);
                        entries.add(set.helmet());
                        entries.add(set.chestplate());
                        entries.add(set.leggings());
                        entries.add(set.boots());
                    }
                })
                .build()
        );

        PayloadTypeRegistry.playC2S().register(NanotechSuitPayload.ID, NanotechSuitPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SelectSuitPayload.ID, SelectSuitPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(NanotechSuitPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> triggerSuitAction(player, SuitType.MARK_85));
        });

        ServerPlayNetworking.registerGlobalReceiver(SelectSuitPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> {
                SuitType selected = parseSuit(payload.suitId());
                triggerSuitAction(player, selected);
            });
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> tickGantryJobs(server.getPlayerManager().getPlayerList()));

        LOGGER.info("Iron Man 5-Suit Foundation initialized!");
    }

    private static SuitType parseSuit(String id) {
        for (SuitType type : SuitType.values()) {
            if (type.id.equals(id)) return type;
        }
        return SuitType.MARK_85;
    }

    private static Item registerArmor(String name, ArmorItem.Type type) {
        return Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, name),
            new ArmorItem(ArmorMaterials.NETHERITE, type, new Item.Settings().maxCount(1))
        );
    }

    private static ItemStack findChargedReactor(ServerPlayerEntity player) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.getItem() instanceof ArcReactorItem && ArcReactorItem.getRemainingCharge(stack) > 0) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void triggerSuitAction(ServerPlayerEntity player, SuitType suit) {
        ServerWorld world = player.getServerWorld();

        if (suit == SuitType.HULKBUSTER) {
            player.sendMessage(
                Text.literal("Hulkbuster mech entity will deploy here in the next build step."),
                true
            );
            world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.8f, 0.7f);
            return;
        }

        ItemStack reactor = findChargedReactor(player);
        if (reactor.isEmpty()) {
            player.sendMessage(Text.literal("No charged Arc Reactor! Insert a new one."), true);
            world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.6f);
            return;
        }

        if (suit == SuitType.MARK_86) {
            boolean onPlatform = world.getBlockState(player.getBlockPos().down()).isOf(Blocks.IRON_BLOCK);
            if (!onPlatform) {
                player.sendMessage(Text.literal("Mark 86 requires standing on an Iron Block gantry!"), true);
                return;
            }
            if (!ArcReactorItem.consumeCharge(reactor, 60)) {
                player.sendMessage(Text.literal("Arc Reactor power too low for Mark 86."), true);
                return;
            }
            ACTIVE_GANTRY_JOBS.put(player.getUuid(), new GantryJob(SuitType.MARK_86, 10, 0));
            player.sendMessage(Text.literal("Mark 86 gantry sequence started (feet to head)..."), true);
            return;
        }

        if (!ArcReactorItem.consumeCharge(reactor, 50)) {
            player.sendMessage(Text.literal("Arc Reactor power too low!"), true);
            return;
        }

        ArmorSet set = SUIT_SETS.get(suit);
        player.equipStack(EquipmentSlot.HEAD, new ItemStack(set.helmet()));
        player.equipStack(EquipmentSlot.CHEST, new ItemStack(set.chestplate()));
        player.equipStack(EquipmentSlot.LEGS, new ItemStack(set.leggings()));
        player.equipStack(EquipmentSlot.FEET, new ItemStack(set.boots()));

        world.spawnParticles(
            ParticleTypes.ELECTRIC_SPARK,
            player.getX(), player.getY() + 1.0, player.getZ(),
            suit == SuitType.MARK_85 ? 55 : 25,
            0.45, 0.9, 0.45, 0.08
        );
        world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 1.0f, 1.3f);
        player.sendMessage(Text.literal(suit.displayName + " equipped via Arc Reactor!"), true);
    }

    private static void tickGantryJobs(Iterable<ServerPlayerEntity> players) {
        for (ServerPlayerEntity player : players) {
            GantryJob job = ACTIVE_GANTRY_JOBS.get(player.getUuid());
            if (job == null) continue;

            if (job.tickDelay() > 0) {
                ACTIVE_GANTRY_JOBS.put(player.getUuid(), new GantryJob(job.suit(), job.tickDelay() - 1, job.step()));
                continue;
            }

            ArmorSet set = SUIT_SETS.get(job.suit());
            ServerWorld world = player.getServerWorld();

            switch (job.step()) {
                case 0 -> {
                    player.equipStack(EquipmentSlot.FEET, new ItemStack(set.boots()));
                    world.playSound(null, player.getBlockPos(), SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE.value(), SoundCategory.PLAYERS, 1.0f, 0.9f);
                }
                case 1 -> {
                    player.equipStack(EquipmentSlot.LEGS, new ItemStack(set.leggings()));
                    world.playSound(null, player.getBlockPos(), SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE.value(), SoundCategory.PLAYERS, 1.0f, 1.0f);
                }
                case 2 -> {
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(set.chestplate()));
                    world.playSound(null, player.getBlockPos(), SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE.value(), SoundCategory.PLAYERS, 1.0f, 1.1f);
                }
                case 3 -> {
                    player.equipStack(EquipmentSlot.HEAD, new ItemStack(set.helmet()));
                    world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 1.0f, 1.2f);
                    player.sendMessage(Text.literal("Mark 86 gantry lock complete."), true);
                    ACTIVE_GANTRY_JOBS.remove(player.getUuid());
                    continue;
                }
                default -> {
                    ACTIVE_GANTRY_JOBS.remove(player.getUuid());
                    continue;
                }
            }

            ACTIVE_GANTRY_JOBS.put(player.getUuid(), new GantryJob(job.suit(), 10, job.step() + 1));
        }
    }
}
