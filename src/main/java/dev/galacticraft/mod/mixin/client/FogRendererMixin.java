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

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.api.dimension.GalacticDimensionEffects;
import dev.galacticraft.mod.client.render.dimension.OverworldRenderer;
import dev.galacticraft.mod.content.entity.vehicle.RocketEntity;
import dev.galacticraft.mod.tag.GCFluidTags;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.CubicSampler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
abstract class FogRendererMixin {
    @Shadow
    private static float fogRed;
    @Shadow
    private static float fogGreen;
    @Shadow
    private static float fogBlue;

    @WrapOperation(method = "setupColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/CubicSampler;gaussianSampleVec3(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/util/CubicSampler$Vec3Fetcher;)Lnet/minecraft/world/phys/Vec3;"))
    private static Vec3 galacticraft$setDimensionColor(Vec3 cameraPos, CubicSampler.Vec3Fetcher fetcher, Operation<Vec3> original, Camera activeRenderInfo, float partialTicks, ClientLevel level) {
        if (level.effects() instanceof GalacticDimensionEffects gcEffects) {
            return gcEffects.getFogColor(level, partialTicks, cameraPos, fetcher);
        } else if (4.0F * cameraPos.y() > Constant.OVERWORLD_SKYPROVIDER_STARTHEIGHT && level.dimension() == Level.OVERWORLD) {
            return OverworldRenderer.getFogColor(level, partialTicks, cameraPos.scale(4.9).subtract(2.0, 45.0, 2.0));
        }
        return original.call(cameraPos, fetcher);
    }

    @Inject(method = "setupColor", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;clearColor(FFFF)V", remap = false, ordinal = 1))
    private static void galacticraft$setupColor(Camera camera, float partialTicks, ClientLevel clientLevel, int renderDistanceChunks, float bossColorModifier, CallbackInfo ci) {
        Player player = Minecraft.getInstance().player;
        if (player != null && player.getVehicle() instanceof RocketEntity && player.getY() > Constant.OVERWORLD_SKYPROVIDER_STARTHEIGHT && clientLevel.dimension() == Level.OVERWORLD) {
            Vec3 vec3 = OverworldRenderer.getFogColor(clientLevel, partialTicks, camera.getPosition());
            fogRed = (float) vec3.x();
            fogGreen = (float) vec3.y();
            fogBlue = (float) vec3.z();
        }
    }

    @ModifyExpressionValue(method = "setupColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getLookVector()Lorg/joml/Vector3f;"))
    private static Vector3f galacticraft$getSunriseColor(Vector3f original, @Local(argsOnly = true) ClientLevel clientLevel) {
        Player player = Minecraft.getInstance().player;
        if (player != null && player.getVehicle() instanceof RocketEntity && player.getY() > Constant.OVERWORLD_SKYPROVIDER_STARTHEIGHT && clientLevel.dimension() == Level.OVERWORLD) {
            return original.zero();
        }
        return original;
    }

    @Inject(method = "setupColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/FogRenderer;getPriorityFogFunction(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/FogRenderer$MobEffectFogFunction;"))
    private static void galacticraft$setupFluidFog(Camera camera, float partialTicks, ClientLevel clientLevel, int renderDistanceChunks, float bossColorModifier, CallbackInfo ci) {
        Player player = Minecraft.getInstance().player;
        if (player.isEyeInFluid(GCFluidTags.OIL)) {
            fogRed = 0.0F;
            fogGreen = 0.0F;
            fogBlue = 0.0F;
        } else if (player.isEyeInFluid(GCFluidTags.FUEL)) {
            fogRed = 0.72F;
            fogGreen = 0.58F;
            fogBlue = 0.18F;
        } else if (player.isEyeInFluid(GCFluidTags.SULFURIC_ACID)) {
            fogRed = 0.41F;
            fogGreen = 0.78F;
            fogBlue = 0.25F;
        }
    }

    @ModifyArg(method = "setupFog", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderFogStart(F)V", remap = false), index = 0)
    private static float galacticraft$setShaderFogStart(float start, @Local FogType fogType) {
        Player player = Minecraft.getInstance().player;
        if (fogType != FogType.NONE) {
            if (player.isEyeInFluid(GCFluidTags.OIL)) {
                return -8.0F;
            } else if (player.isEyeInFluid(GCFluidTags.FUEL)) {
                return -8.0F;
            } else if (player.isEyeInFluid(GCFluidTags.SULFURIC_ACID)) {
                return -8.0F;
            }
        } else if (player != null && player.getVehicle() instanceof RocketEntity) {
            if (player.getY() > Constant.OVERWORLD_SKYPROVIDER_STARTHEIGHT + 200) {
                return Float.MAX_VALUE;
            } else {
                float diff = 10.0F * (float) (player.getY() - Constant.OVERWORLD_SKYPROVIDER_STARTHEIGHT);
                if (diff > 0.0F) {
                    return diff * diff;
                }
            }
        }
        return start;
    }

    @ModifyArg(method = "setupFog", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderFogEnd(F)V", remap = false), index = 0)
    private static float galacticraft$setShaderFogEnd(float end, @Local FogType fogType) {
        if (fogType != FogType.NONE) {
            Player player = Minecraft.getInstance().player;
            if (player.isEyeInFluid(GCFluidTags.OIL)) {
                return 8.0F;
            } else if (player.isEyeInFluid(GCFluidTags.FUEL)) {
                return 12.0F;
            } else if (player.isEyeInFluid(GCFluidTags.SULFURIC_ACID)) {
                return 12.0F;
            }
        }
        return end;
    }
}
