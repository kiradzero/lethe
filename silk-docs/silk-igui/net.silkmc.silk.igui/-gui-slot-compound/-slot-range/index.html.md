[silk-igui](../../../index.html)/[net.silkmc.silk.igui](../../index.html)/[GuiSlotCompound](../index.html)/SlotRange

# SlotRange

abstract class [SlotRange](index.html)(startSlot: [GuiSlot](../../-gui-slot/index.html), endSlot: [GuiSlot](../../-gui-slot/index.html)) : [GuiSlotCompound](../index.html), [ClosedRange](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.ranges/-closed-range/index.html)<[GuiSlot](../../-gui-slot/index.html)> ([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiSlotCompound.kt#L9))

#### Inheritors

[Rectangle](-rectangle/index.html)

[HollowRectangle](-hollow-rectangle/index.html)

[Line](-line/index.html)

Members

## Constructors

[SlotRange](-slot-range.html)

Link copied to clipboard

constructor(startSlot: [GuiSlot](../../-gui-slot/index.html), endSlot: [GuiSlot](../../-gui-slot/index.html))

## Types

[HollowRectangle](-hollow-rectangle/index.html)

Link copied to clipboard

class [HollowRectangle](-hollow-rectangle/index.html)(startSlot: [GuiSlot](../../-gui-slot/index.html), endSlot: [GuiSlot](../../-gui-slot/index.html)) : [GuiSlotCompound.SlotRange](index.html)

[Line](-line/index.html)

Link copied to clipboard

class [Line](-line/index.html)(startSlot: [GuiSlot](../../-gui-slot/index.html), endSlot: [GuiSlot](../../-gui-slot/index.html)) : [GuiSlotCompound.SlotRange](index.html)

[Rectangle](-rectangle/index.html)

Link copied to clipboard

class [Rectangle](-rectangle/index.html)(startSlot: [GuiSlot](../../-gui-slot/index.html), endSlot: [GuiSlot](../../-gui-slot/index.html)) : [GuiSlotCompound.SlotRange](index.html)

## Properties

[endInclusive](end-inclusive.html)

Link copied to clipboard

override val [endInclusive](end-inclusive.html): [GuiSlot](../../-gui-slot/index.html)

[start](start.html)

Link copied to clipboard

override val [start](start.html): [GuiSlot](../../-gui-slot/index.html)

## Functions

[contains](-line/index.html#-1760707152%2FFunctions%2F-1174248208)

Link copied to clipboard

open operator fun [contains](-line/index.html#-1760707152%2FFunctions%2F-1174248208)(value: [GuiSlot](../../-gui-slot/index.html)): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[isEmpty](-line/index.html#1458256964%2FFunctions%2F-1174248208)

Link copied to clipboard

open fun [isEmpty](-line/index.html#1458256964%2FFunctions%2F-1174248208)(): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[withDimensions](../with-dimensions.html)

Link copied to clipboard

abstract fun [withDimensions](../with-dimensions.html)(dimensions: [GuiDimensions](../../-gui-dimensions/index.html)): [Collection](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-collection/index.html)<[GuiSlot](../../-gui-slot/index.html)>