package com.dzero.lethe.client

import com.dzero.lethe.item.ModItems
import java.util.concurrent.CompletableFuture
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider
import net.minecraft.core.HolderLookup
import net.minecraft.core.registries.Registries
import net.minecraft.data.recipes.RecipeCategory
import net.minecraft.data.recipes.RecipeOutput
import net.minecraft.data.recipes.RecipeProvider
import net.minecraft.data.recipes.ShapedRecipeBuilder
import net.minecraft.world.item.Items

object LetheDataGenerator : DataGeneratorEntrypoint {
  override fun onInitializeDataGenerator(fabricDataGenerator: FabricDataGenerator) {
    val pack = fabricDataGenerator.createPack()
    pack.addProvider { output, _ -> ModModelProvider(output) }
    pack.addProvider { output, registries -> ModRecipeProvider(output, registries) }
  }
}

class ModRecipeProvider(
    output: FabricPackOutput,
    registriesFuture: CompletableFuture<HolderLookup.Provider>,
) : FabricRecipeProvider(output, registriesFuture) {
  override fun createRecipeProvider(
      registries: HolderLookup.Provider,
      output: RecipeOutput,
  ): RecipeProvider {
    return object : RecipeProvider(registries, output) {
      override fun buildRecipes() {
        ShapedRecipeBuilder.shaped(
                registries.lookupOrThrow(Registries.ITEM),
                RecipeCategory.MISC,
                ModItems.SUSPICIOUS_SUBSTANCE,
                16,
            )
            .pattern(" G ")
            .pattern("GAG")
            .pattern("#G#")
            .define('#', Items.CRYING_OBSIDIAN)
            .define('G', Items.GLOWSTONE_DUST)
            .define('A', Items.AMETHYST_SHARD)
            .unlockedBy("has_glowstone", has(Items.GLOWSTONE_DUST))
            .save(output)

        ShapedRecipeBuilder.shaped(
                registries.lookupOrThrow(Registries.ITEM),
                RecipeCategory.TOOLS,
                ModItems.FOCUS,
            )
            .pattern("I")
            .pattern("I")
            .pattern("I")
            .define('I', Items.IRON_INGOT)
            .unlockedBy("has_iron", has(Items.IRON_INGOT))
            .save(output)
      }
    }
  }

  override fun getName(): String = "lethe recipes"
}
