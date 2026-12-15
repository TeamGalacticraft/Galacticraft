/*
 * Copyright (c) 2019-2026 Team Galacticraft
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package dev.galacticraft.mod.events;

import dev.galacticraft.api.accessor.SatelliteAccessor;
import dev.galacticraft.api.registry.AcidTransformItemRegistry;
import dev.galacticraft.api.registry.ExtinguishableBlockRegistry;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.api.universe.celestialbody.landable.Landable;
import dev.galacticraft.api.universe.celestialbody.landable.teleporter.CelestialTeleporter;
import dev.galacticraft.impl.network.s2c.AddSatellitePayload;
import dev.galacticraft.impl.network.s2c.GearInvPayload;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.accessor.ServerPlayerAccessor;
import dev.galacticraft.mod.api.pipe.impl.PipeNetworkImpl;
import dev.galacticraft.mod.config.GCConfigUtil;
import dev.galacticraft.mod.content.GCCelestialBodies;
import dev.galacticraft.mod.content.GCEntityTypes;
import dev.galacticraft.mod.content.entity.FallingMeteorEntity;
import dev.galacticraft.mod.misc.cape.ServerCapeManager;
import dev.galacticraft.mod.misc.footprint.FootprintManager;
import dev.galacticraft.mod.network.c2s.CapeSelectionPayload;
import dev.galacticraft.mod.network.s2c.FootprintRemovedPacket;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;

public class GCEventHandlers {
    public static void init() {
        GCSleepEventHandlers.init();
        GCInteractionEventHandlers.init();

        ServerPlayerEvents.JOIN.register(GCEventHandlers::syncGalacticraftData);

        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(GCEventHandlers::onPlayerChangeWorld);
        ServerTickEvents.END_WORLD_TICK.register(GCEventHandlers::onWorldTick);
        ServerTickEvents.END_SERVER_TICK.register(GCEventHandlers::onServerTick);
        ServerTickEvents.END_SERVER_TICK.register(PipeNetworkImpl::tickDisplayedFluids);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            recoverPlayerFromUnavailableDimension(server, handler.player);
            CapeSelectionPayload.sendCapeSnapshot(handler.player);
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerCapeManager.remove(handler.player);
            CapeSelectionPayload.broadcastCapeSnapshot(server);
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(GCConfigUtil::clearServer);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> PipeNetworkImpl.clearDisplayedFluids());
    }

    private static void syncGalacticraftData(ServerPlayer player) {
        Container inventory = player.galacticraft$getGearInv();
        ItemStack[] stacks = new ItemStack[inventory.getContainerSize()];
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            stacks[i] = inventory.getItem(i);
        }
        GearInvPayload gearInvPayload = new GearInvPayload(player.getId(), stacks);

        Collection<ServerPlayer> tracking = PlayerLookup.tracking(player);
        if (!tracking.contains(player)) {
            ServerPlayNetworking.send(player, gearInvPayload);
        }
        for (ServerPlayer remote : tracking) {
            ServerPlayNetworking.send(remote, gearInvPayload);
        }

        // Sync the list of satellites with new players
        ((SatelliteAccessor) player.server).galacticraft$getSatellites().forEach((id, satellite) -> {
            ServerPlayNetworking.send(player, new AddSatellitePayload(satellite.config(), false));
        });
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void onPlayerChangePlanets(
            MinecraftServer server,
            ServerPlayer player,
            CelestialBody<?, ?> body,
            CelestialBody<?, ?> fromBody
    ) {
        if (!(body.type() instanceof Landable landable)) {
            player.connection.disconnect(Component.translatable(Translations.DimensionTp.INVALID_PACKET));
            return;
        }

        if (!player.galacticraft$isCelestialScreenActive()) {
            player.connection.disconnect(Component.translatable(Translations.DimensionTp.INVALID_PACKET));
            return;
        }

        if (player.galacticraft$getCelestialScreenState() != null && !player.galacticraft$getCelestialScreenState().canTravel(server.registryAccess(), fromBody, body)) {
            player.connection.disconnect(Component.translatable(Translations.DimensionTp.INVALID_PACKET));
            return;
        }

        ResourceKey<Level> destinationKey = landable.world(body.config());

        if (GCConfigUtil.isDimensionDisabled(server, destinationKey)) {
            Constant.LOGGER.warn(
                    "Blocked {} from travelling to disabled dimension {}.",
                    player.getScoreboardName(),
                    destinationKey.location()
            );

            player.galacticraft$closeCelestialScreen();
            return;
        }

        ServerLevel destination = server.getLevel(destinationKey);

        if (destination == null) {
            Constant.LOGGER.warn(
                    "Blocked {} from travelling to unavailable dimension {}.",
                    player.getScoreboardName(),
                    destinationKey.location()
            );

            player.galacticraft$closeCelestialScreen();
            return;
        }

        player.galacticraft$closeCelestialScreen();

        ((CelestialTeleporter) landable
                .teleporter(body.config())
                .value())
                .onEnterAtmosphere(
                        destination,
                        player,
                        body,
                        fromBody
                );
    }

    private static void onPlayerChangeWorld(ServerPlayer player, ServerLevel origin, ServerLevel destination) {
        // Send gear inventory to player
        Container inv = player.galacticraft$getGearInv();
        ItemStack[] stacks = new ItemStack[inv.getContainerSize()];
        for (int i = 0; i < inv.getContainerSize(); i++) {
            stacks[i] = inv.getItem(i);
        }

        GearInvPayload packet = new GearInvPayload(player.getId(), stacks);
        ServerPlayNetworking.send(player, packet);
    }

    private static void onWorldTick(ServerLevel level) {
        FootprintManager footprintManager = level.galacticraft$getFootprintManager();
        if (!footprintManager.footprintBlockChanges.isEmpty()) {
            for (GlobalPos targetPoint : footprintManager.footprintBlockChanges) {
                if (level.dimension().location().equals(targetPoint.dimension().location())) {
                    long packedPos = ChunkPos.asLong(targetPoint.pos());
                    PlayerLookup.around(level, targetPoint.pos(), 50).forEach(player -> {
                        ServerPlayNetworking.send(player, new FootprintRemovedPacket(packedPos, targetPoint.pos()));
                    });
                }
            }

            footprintManager.footprintBlockChanges.clear();
        }
        level.galacticraft$getSealerManager().tick();
    }

    private static void onServerTick(MinecraftServer server) {
        // throw meteors around players
        PlayerLookup.all(server).forEach(player -> {
            ServerLevel level = player.serverLevel();
            Holder<CelestialBody<?, ?>> celestialBody = level.galacticraft$getCelestialBody();
            if (celestialBody == null || celestialBody.is(GCCelestialBodies.EARTH)) return;

            // calculate frequency of meteors on current celestial body
            float atmospherePressure = celestialBody.value().atmosphere().pressure();
            float frequency = (atmospherePressure <= Mth.EPSILON) ? 5.0f : (atmospherePressure * 100.0f);
            frequency /= Galacticraft.CONFIG.meteorSpawnMultiplier();

            // throw meteor
            int chance = Math.max(1, (int) (frequency * 750.0f));
            if (level.random.nextInt(chance) == 0) {
                throwMeteor(server, level, player, 1);
            }

            // throw bigger meteor if you're lucky enough
            if (level.random.nextInt(chance * 3) == 0) {
                throwMeteor(server, level, player, 6);
            }
        });
    }

    private static void recoverPlayerFromUnavailableDimension(
            MinecraftServer server,
            ServerPlayer player
    ) {
        ServerPlayerAccessor accessor = (ServerPlayerAccessor) player;

        ResourceLocation savedDimension =
                accessor.galacticraft$getSavedLoginDimension();

        /*
         * Clear it immediately. We only need this information during login.
         */
        accessor.galacticraft$clearSavedLoginDimension();

        if (savedDimension == null) {
            return;
        }

        ResourceKey<Level> savedKey = ResourceKey.create(
                Registries.DIMENSION,
                savedDimension
        );

        /*
         * This deliberately checks both:
         *
         * 1. Explicitly disabled dimensions.
         * 2. Dimensions which simply no longer exist.
         *
         * The second case also protects players after removing another mod or
         * datapack which previously supplied their current world.
         */
        boolean unavailable = GCConfigUtil.isDimensionDisabled(server, savedKey) || server.getLevel(savedKey) == null;

        if (!unavailable) {
            return;
        }

        ServerLevel overworld = server.overworld();

        BlockPos spawn = overworld.getSharedSpawnPos();

        Constant.LOGGER.warn(
                "Player {} was saved in unavailable dimension {}. " +
                        "Relocating them to the overworld spawn.",
                player.getScoreboardName(),
                savedDimension
        );

        /*
         * Prevent stale state from a rocket/vehicle or celestial selection
         * surviving the recovery.
         */
        player.galacticraft$closeCelestialScreen();

        if (player.isPassenger()) {
            player.stopRiding();
        }

        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();

        player.teleportTo(
                overworld,
                spawn.getX() + 0.5D,
                spawn.getY() + 0.1D,
                spawn.getZ() + 0.5D,
                player.getYRot(),
                player.getXRot()
        );

        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
    }

    private static void throwMeteor(MinecraftServer server, ServerLevel level, Player targetPlayer, int meteorSize) {
        Player nearestPlayer = level.getNearestPlayer(targetPlayer, 100.0);
        if (nearestPlayer == null || nearestPlayer.getId() > targetPlayer.getId()) return;

        int maxOffset = server.getPlayerList().getViewDistance() * Constant.Chunk.WIDTH - 1;

        int offsetX = Math.min(maxOffset, level.random.nextInt(20) + 160);
        int offsetZ = level.random.nextInt(20) - 10;
        double deltaX = (level.random.nextDouble() - 0.5) * 2.0;
        double deltaZ = (level.random.nextDouble() - 0.5) * 5.0;

        FallingMeteorEntity meteor = new FallingMeteorEntity(GCEntityTypes.FALLING_METEOR, level);
        meteor.setPos(targetPlayer.getX() + offsetX, level.getMaxBuildHeight() + 99.0, targetPlayer.getZ() + offsetZ);
        meteor.setDeltaMovement(deltaX, 0.0, deltaZ);
        meteor.setSize(meteorSize);

        level.addFreshEntity(meteor);
    }

    public static boolean extinguishBlock(Level level, BlockPos pos, BlockState oldState) {
        ExtinguishableBlockRegistry.Entry entry = ExtinguishableBlockRegistry.INSTANCE.get(oldState.getBlock());
        if (entry == null) return false;
        BlockState newState = entry.transform(oldState);
        if (newState == null) return false;
        level.setBlockAndUpdate(pos, newState);
        entry.callback(new ExtinguishableBlockRegistry.Context(level, pos, oldState));
        return true;
    }

    public static boolean sulfuricAcidTransformItem(ItemEntity itemEntity, ItemStack original) {
        AcidTransformItemRegistry.Entry entry = AcidTransformItemRegistry.INSTANCE.get(original.getItem());
        if (entry == null) return false;
        ItemStack itemStack = entry.transform(original.copy());
        if (itemStack == null) return false;
        itemEntity.setItem(itemStack);
        entry.callback(new AcidTransformItemRegistry.Context(itemEntity, original));
        return true;
    }
}