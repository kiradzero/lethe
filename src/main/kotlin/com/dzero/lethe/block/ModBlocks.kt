package com.dzero.lethe.block

import com.dzero.lethe.Lethe
import com.dzero.lethe.item.ModCreativeTab
import net.fabricmc.fabric.api.`object`.builder.v1.block.entity.FabricBlockEntityTypeBuilder
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.Item
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.SoundType
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour

object ModBlocks {

  val ALTAR_CORE: AltarCoreBlock =
      register(
          "altar_core",
          ::AltarCoreBlock,
          BlockBehaviour.Properties.of()
              .strength(4.0f, 1200.0f)
              .requiresCorrectToolForDrops()
              .sound(SoundType.STONE),
      )

  /** Storage rod segment — tier I, Chaos only for now. Capacity = rod length (scanned later). */
  val CHAOS_VESSEL_T1: Block =
      register(
          "chaos_vessel_t1",
          ::Block,
          BlockBehaviour.Properties.of()
              .strength(3.0f, 6.0f)
              .requiresCorrectToolForDrops()
              .sound(SoundType.STONE),
      )

  /** Generic anchor — attaches adjacent to a structure rod; component role inferred from it. */
  val STRUCTURE_HEART: StructureHeartBlock =
      register(
          "structure_heart",
          ::StructureHeartBlock,
          BlockBehaviour.Properties.of()
              .strength(3.0f, 6.0f)
              .requiresCorrectToolForDrops()
              .sound(SoundType.METAL),
      )

  /** Standing production-spell caster — slots a focus, auto-fires on redstone, mana from the altar. */
  val CASTING_TABLET: CastingTabletBlock =
      register(
          "casting_tablet",
          ::CastingTabletBlock,
          BlockBehaviour.Properties.of()
              .strength(3.0f, 6.0f)
              .requiresCorrectToolForDrops()
              .sound(SoundType.STONE),
      )

  /** Set in [initialize]; read by [AltarCoreBlockEntity] only at BE construction (post-init). */
  lateinit var ALTAR_CORE_BE: BlockEntityType<AltarCoreBlockEntity>
    private set

  /** Set in [initialize]; read by [StructureHeartBlockEntity] at BE construction (post-init). */
  lateinit var STRUCTURE_HEART_BE: BlockEntityType<StructureHeartBlockEntity>
    private set

  /** Set in [initialize]; read by [CastingTabletBlockEntity] at BE construction (post-init). */
  lateinit var CASTING_TABLET_BE: BlockEntityType<CastingTabletBlockEntity>
    private set

  /** Registers the block plus its [BlockItem] under the same path. */
  private fun <T : Block> register(
      name: String,
      blockFactory: (BlockBehaviour.Properties) -> T,
      settings: BlockBehaviour.Properties,
  ): T {
    val blockKey: ResourceKey<Block> =
        ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Lethe.MOD_ID, name))
    val block: T = blockFactory(settings.setId(blockKey))
    Registry.register(BuiltInRegistries.BLOCK, blockKey, block)

    val itemKey: ResourceKey<Item> =
        ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Lethe.MOD_ID, name))
    Registry.register(BuiltInRegistries.ITEM, itemKey, BlockItem(block, Item.Properties().setId(itemKey)))
    ModCreativeTab.entries.add(block)

    return block
  }

  fun initialize() {
    ALTAR_CORE_BE =
        Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(Lethe.MOD_ID, "altar_core"),
            FabricBlockEntityTypeBuilder.create(
                    { pos, state -> AltarCoreBlockEntity(pos, state) },
                    ALTAR_CORE,
                )
                .build(),
        )
    STRUCTURE_HEART_BE =
        Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(Lethe.MOD_ID, "structure_heart"),
            FabricBlockEntityTypeBuilder.create(
                    { pos, state -> StructureHeartBlockEntity(pos, state) },
                    STRUCTURE_HEART,
                )
                .build(),
        )
    CASTING_TABLET_BE =
        Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(Lethe.MOD_ID, "casting_tablet"),
            FabricBlockEntityTypeBuilder.create(
                    { pos, state -> CastingTabletBlockEntity(pos, state) },
                    CASTING_TABLET,
                )
                .build(),
        )
  }
}
