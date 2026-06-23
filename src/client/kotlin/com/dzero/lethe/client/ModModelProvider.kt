package com.dzero.lethe.client

import com.dzero.lethe.block.ModBlocks
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput
import net.minecraft.client.data.models.BlockModelGenerators
import net.minecraft.client.data.models.ItemModelGenerators

/**
 * Generates blockstate + cube_all model + block-item model for every trivial cube block. Textures
 * are read by convention from `assets/lethe/textures/block/<name>.png`. Add new cube blocks to the
 * list below — no hand-written JSON.
 */
class ModModelProvider(output: FabricPackOutput) : FabricModelProvider(output) {

  private val trivialCubes =
      listOf(
          ModBlocks.ALTAR_CORE,
          ModBlocks.STRUCTURE_HEART,
          ModBlocks.CHAOS_VESSEL_T1,
          ModBlocks.CASTING_TABLET,
      )

  override fun generateBlockStateModels(generators: BlockModelGenerators) {
    trivialCubes.forEach(generators::createTrivialCube)
  }

  override fun generateItemModels(generators: ItemModelGenerators) {
    // Block-item models are emitted by createTrivialCube via the block-model generator.
  }
}
