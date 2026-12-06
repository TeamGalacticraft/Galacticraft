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

package dev.galacticraft.mod.network.c2s;

import dev.galacticraft.impl.network.c2s.C2SPayload;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.entity.vehicle.RocketEntity;
import dev.galacticraft.mod.screen.RocketMenu;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record OpenRocketPayload() implements C2SPayload {
    public static final OpenRocketPayload INSTANCE = new OpenRocketPayload();
    public static final StreamCodec<ByteBuf, OpenRocketPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);
    public static final ResourceLocation ID = Constant.id("open_rocket");
    public static final Type<OpenRocketPayload> TYPE = new Type<>(ID);

    @Override
    public void handle(ServerPlayNetworking.@NotNull Context context) {
        ServerPlayer player = context.player();
        var menu = player.containerMenu;

        if (player.getVehicle() instanceof RocketEntity rocket) {
            ItemStack carried = menu.getCarried().copy();

            menu.setCarried(ItemStack.EMPTY);
            player.openMenu(new RocketMenuProvider(rocket, carried));
        }
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private record RocketMenuProvider(RocketEntity rocket, ItemStack carried) implements ExtendedScreenHandlerFactory<Integer> {

        @Override
        public @Nullable AbstractContainerMenu createMenu(int syncId, Inventory inventory, Player player) {
            var menu = new RocketMenu(syncId, inventory, player, rocket);
            menu.setCarried(carried);
            return menu;
        }

        @Override
        public Integer getScreenOpeningData(ServerPlayer serverPlayer) {
            return rocket.getId();
        }

        @Override
        public Component getDisplayName() {
            return Component.empty();
        }

        @Override
        public boolean shouldCloseCurrentScreen() {
            return false;
        }
    }
}
