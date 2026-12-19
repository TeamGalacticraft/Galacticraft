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

package dev.galacticraft.mod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.galacticraft.api.inventory.MirroredSlot;
import dev.galacticraft.impl.internal.client.tabs.InventoryTabRegistryImpl;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.accessor.AbstractContainerScreenAccessor;
import dev.galacticraft.mod.util.DrawableUtil;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
@Environment(EnvType.CLIENT)
abstract class AbstractContainerScreenMixin<T extends AbstractContainerMenu> extends Screen {
    private AbstractContainerScreenMixin() {
        super(null);
    }

    @Unique
    private static final ResourceLocation TEXTURE = Constant.id("textures/gui/player_inventory_switch_tabs.png");

    @Shadow
    protected int leftPos;

    @Shadow
    protected int topPos;

    @Shadow
    @Final
    protected T menu;

    @Shadow
    private boolean skipNextRelease;

    @WrapMethod(method = "mouseClicked")
    private boolean galacticraft$onTabClicked(double mouseX, double mouseY, int button, Operation<Boolean> original) {
        if (this.galacticraft$tabsVisible()) {
            int i = 0;
            for (InventoryTabRegistryImpl.TabData data : InventoryTabRegistryImpl.INSTANCE.TABS) {
                if (data.visiblePredicate().test(this.minecraft.player)) {
                    boolean selected = this.menu.getClass().equals(data.clazz());
                    int height = selected ? 28 : 26;

                    if (DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + 29 * i, this.topPos - height, 28, height)) {
                        if (!selected) {
                            data.onClick().run();
                        }
                        this.skipNextRelease = true;
                        return true;
                    }
                    i++;
                }
            }
        }

        return original.call(mouseX, mouseY, button);
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", shift = At.Shift.AFTER))
    private void galacticraft$drawBackground(GuiGraphics graphics, int mouseX, int mouseY, float v, CallbackInfo callbackInfo) {
        if (!this.galacticraft$tabsVisible()) {
            return;
        }

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        int i = 0;
        for (InventoryTabRegistryImpl.TabData data : InventoryTabRegistryImpl.INSTANCE.TABS) {
            if (this.menu.getClass().equals(data.clazz())) {
                if (i == 0) {
                    graphics.blit(TEXTURE, this.leftPos, this.topPos - 28, 0.0F, 0.0F, 29, 32, 64, 64);
                } else {
                    graphics.blit(TEXTURE, this.leftPos + (29 * i), this.topPos - 28, 29.0F, 32.0F, 29, 32, 64, 64);
                }
                i++;
                continue;
            }
            if (data.visiblePredicate().test(this.minecraft.player)) {
                if (i == 0) {
                    graphics.blit(TEXTURE, this.leftPos, this.topPos - 28, 0.0F, 32.0F, 29, 32, 64, 64);
                } else {
                    graphics.blit(TEXTURE, this.leftPos + (29 * i), this.topPos - 28, 29.0F, 0.0F, 29, 32, 64, 64);
                }
                i++;
            }
        }
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderLabels(Lnet/minecraft/client/gui/GuiGraphics;II)V"))
    private void galacticraft$beforeCarried(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if ((Object) this instanceof AbstractContainerScreenAccessor accessor) {
            accessor.galacticraft$renderSlots(graphics, mouseX, mouseY);
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void galacticraft$render(GuiGraphics graphics, int mouseX, int mouseY, float v, CallbackInfo callbackInfo) {
        if (!this.galacticraft$tabsVisible()) {
            return;
        }

        Lighting.setupFor3DItems();
        int i = 0;
        for (InventoryTabRegistryImpl.TabData data : InventoryTabRegistryImpl.INSTANCE.TABS) {
            if (data.visiblePredicate().test(this.minecraft.player)) {
                graphics.renderItem(data.icon(), (this.leftPos + 6) + (29 * i), this.topPos - 20);
                i++;
            }
        }
        Lighting.setupForFlatItems();
    }

    @WrapOperation(method = "renderSlot", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;renderItem(Lnet/minecraft/world/item/ItemStack;III)V"))
    private void galacticraft$renderItemMirrored(GuiGraphics graphics, ItemStack itemStack, int x, int y, int z, Operation<Void> original, @Local(argsOnly = true) Slot slot) {
        if (slot instanceof MirroredSlot) {
            DrawableUtil.renderItemMirrored(graphics, itemStack, x, y, z);
        } else {
            original.call(graphics, itemStack, x, y, z);
        }
    }

    @Unique
    private boolean galacticraft$tabsVisible() {
        for (InventoryTabRegistryImpl.TabData data : InventoryTabRegistryImpl.INSTANCE.TABS) {
            if (this.menu.getClass().equals(data.clazz())) {
                return true;
            }
        }

        return false;
    }
}
