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

package dev.galacticraft.mod.content;

import dev.galacticraft.mod.Constant;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;

public class GCStats {
    public static final ResourceLocation CLEAN_PARACHUTE = register("clean_parachute", StatFormatter.DEFAULT);
    public static final ResourceLocation OPEN_PARACHEST = register("open_parachest", StatFormatter.DEFAULT);
    public static final ResourceLocation LAUNCH_ROCKET = register("launch_rocket", StatFormatter.DEFAULT);
    public static final ResourceLocation CRASH_LANDING = register("crash_landing", StatFormatter.DEFAULT);
    public static final ResourceLocation SAFE_LANDING = register("safe_landing", StatFormatter.DEFAULT);
    public static final ResourceLocation EAT_CHEESE_WHEEL_SLICE = register("eat_cheese_wheel_slice", StatFormatter.DEFAULT);
    public static final ResourceLocation CHEESE_SLICED = register("cheese_cut", StatFormatter.DEFAULT);

    public static final ResourceLocation INTERACT_WITH_MAGNETIC_CRAFTING_TABLE = register("interact_with_magnetic_crafting_table", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_ROCKET_WORKBENCH = register("interact_with_rocket_workbench", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_CIRCUIT_FABRICATOR = register("interact_with_circuit_fabricator", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_COMPRESSOR = register("interact_with_compressor", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_ELECTRIC_COMPRESSOR = register("interact_with_electric_compressor", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_COAL_GENERATOR = register("interact_with_coal_generator", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_BASIC_SOLAR_PANEL = register("interact_with_basic_solar_panel", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_ADVANCED_SOLAR_PANEL = register("interact_with_advanced_solar_panel", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_ENERGY_STORAGE_MODULE = register("interact_with_energy_storage_module", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_ELECTRIC_FURNACE = register("interact_with_electric_furnace", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_ELECTRIC_ARC_FURNACE = register("interact_with_electric_arc_furnace", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_REFINERY = register("interact_with_refinery", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_FUEL_LOADER = register("interact_with_fuel_loader", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_OXYGEN_COLLECTOR = register("interact_with_oxygen_collector", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_OXYGEN_SEALER = register("interact_with_oxygen_sealer", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_OXYGEN_BUBBLE_DISTRIBUTOR = register("interact_with_oxygen_bubble_distributor", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_OXYGEN_DECOMPRESSOR = register("interact_with_oxygen_decompressor", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_OXYGEN_COMPRESSOR = register("interact_with_oxygen_compressor", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_OXYGEN_DETECTOR = register("interact_with_oxygen_detector", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_OXYGEN_STORAGE_MODULE = register("interact_with_oxygen_storage_module", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_FOOD_CANNER = register("interact_with_food_canner", StatFormatter.DEFAULT);
    public static final ResourceLocation INTERACT_WITH_AIRLOCK_CONTROLLER = register("interact_with_airlock_controller", StatFormatter.DEFAULT);

    public static ResourceLocation register(String id, StatFormatter formatter) {
        ResourceLocation resourceLocation = Constant.id(id);
        Registry.register(BuiltInRegistries.CUSTOM_STAT, id, resourceLocation);
        Stats.CUSTOM.get(resourceLocation, formatter);
        return resourceLocation;
    }

    public static void register() {
    }
}
