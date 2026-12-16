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

package dev.galacticraft.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.galacticraft.mod.content.block.special.GCWebBlock;
import dev.galacticraft.mod.tag.GCBlockTags;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.ArrayList;
import java.util.List;

@Mixin(ShearsItem.class)
abstract class ShearsItemMixin {
    @ModifyArg(method = "createToolProperties", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/Tool;<init>(Ljava/util/List;FI)V"), index = 0)
    private static List<Tool.Rule> galacticraft$createToolProperties(List<Tool.Rule> original) {
        // DO NOT ADD BLOCKS DIRECTLY AS THEY PROBABLY HAVEN'T BEEN REGISTERED YET!
        List<Tool.Rule> toolRules = new ArrayList<>(original);
        toolRules.add(Tool.Rule.minesAndDrops(GCBlockTags.WEB_STRINGS, GCWebBlock.BREAKING_SPEED));
        return toolRules;
    }

    @ModifyReturnValue(method = "mineBlock", at = @At("RETURN"))
    private boolean galacticraft$mineBlock(boolean original, @Local(argsOnly = true) BlockState state) {
        return original || state.is(GCBlockTags.WEB_STRINGS);
    }
}
