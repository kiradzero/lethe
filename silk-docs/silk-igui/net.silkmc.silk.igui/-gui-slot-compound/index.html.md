[silk-igui](../../index.html)/[net.silkmc.silk.igui](../index.html)/GuiSlotCompound

# GuiSlotCompound

interface [GuiSlotCompound](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiSlotCompound.kt#L6))

#### Inheritors

[GuiSlot](../-gui-slot/index.html)

[SlotRange](-slot-range/index.html)

[RowSlots](-row-slots/index.html)

[ColumnSlots](-column-slots/index.html)

[BorderSlots](-border-slots/index.html)

[CornerSlots](-corner-slots/index.html)

[AllSlots](-all-slots/index.html)

Members

## Types

[AllSlots](-all-slots/index.html)

Link copied to clipboard

class [AllSlots](-all-slots/index.html) : [GuiSlotCompound](index.html)

[BorderSlots](-border-slots/index.html)

Link copied to clipboard

class [BorderSlots](-border-slots/index.html)(val padding: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)) : [GuiSlotCompound](index.html)

[ColumnSlots](-column-slots/index.html)

Link copied to clipboard

class [ColumnSlots](-column-slots/index.html)(val column: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)) : [GuiSlotCompound](index.html)

[CornerSlots](-corner-slots/index.html)

Link copied to clipboard

class [CornerSlots](-corner-slots/index.html)(val ifBottomLeft: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = false, val ifBottomRight: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = false, val ifTopLeft: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = false, val ifTopRight: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = false) : [GuiSlotCompound](index.html)

[RowSlots](-row-slots/index.html)

Link copied to clipboard

class [RowSlots](-row-slots/index.html)(val row: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)) : [GuiSlotCompound](index.html)

[SlotRange](-slot-range/index.html)

Link copied to clipboard

abstract class [SlotRange](-slot-range/index.html)(startSlot: [GuiSlot](../-gui-slot/index.html), endSlot: [GuiSlot](../-gui-slot/index.html)) : [GuiSlotCompound](index.html), [ClosedRange](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.ranges/-closed-range/index.html)<[GuiSlot](../-gui-slot/index.html)>

## Functions

[withDimensions](with-dimensions.html)

Link copied to clipboard

abstract fun [withDimensions](with-dimensions.html)(dimensions: [GuiDimensions](../-gui-dimensions/index.html)): [Collection](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-collection/index.html)<[GuiSlot](../-gui-slot/index.html)>