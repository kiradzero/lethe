[silk-igui](../../index.html)/[net.silkmc.silk.igui](../index.html)/GuiSlot

# GuiSlot

data class [GuiSlot](index.html)(val row: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), val slotInRow: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)) : [GuiSlotCompound](../-gui-slot-compound/index.html), [Comparable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-comparable/index.html)<[GuiSlot](index.html)> ([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiSlot.kt#L3))

MembersMembers & Extensions

## Constructors

[GuiSlot](-gui-slot.html)

Link copied to clipboard

constructor(row: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), slotInRow: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html))

## Properties

[row](row.html)

Link copied to clipboard

val [row](row.html): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[slotInRow](slot-in-row.html)

Link copied to clipboard

val [slotInRow](slot-in-row.html): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

## Functions

[compareTo](compare-to.html)

Link copied to clipboard

open operator override fun [compareTo](compare-to.html)(other: [GuiSlot](index.html)): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[hrectTo](../hrect-to.html)

Link copied to clipboard

infix fun [GuiSlot](index.html).[hrectTo](../hrect-to.html)(slot: [GuiSlot](index.html)): [GuiSlotCompound.SlotRange.HollowRectangle](../-gui-slot-compound/-slot-range/-hollow-rectangle/index.html)

Creates a new slot range.

[isIn](is-in.html)

Link copied to clipboard

fun [isIn](is-in.html)(dimensions: [GuiDimensions](../-gui-dimensions/index.html)): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[lineTo](../line-to.html)

Link copied to clipboard

infix fun [GuiSlot](index.html).[lineTo](../line-to.html)(slot: [GuiSlot](index.html)): [GuiSlotCompound.SlotRange.Line](../-gui-slot-compound/-slot-range/-line/index.html)

Creates a new slot range.

[rectTo](../rect-to.html)

Link copied to clipboard

infix fun [GuiSlot](index.html).[rectTo](../rect-to.html)(slot: [GuiSlot](index.html)): [GuiSlotCompound.SlotRange.Rectangle](../-gui-slot-compound/-slot-range/-rectangle/index.html)

Creates a new slot range.

[slotIndexIn](slot-index-in.html)

Link copied to clipboard

fun [slotIndexIn](slot-index-in.html)(dimensions: [GuiDimensions](../-gui-dimensions/index.html)): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)?

[withDimensions](with-dimensions.html)

Link copied to clipboard

open override fun [withDimensions](with-dimensions.html)(dimensions: [GuiDimensions](../-gui-dimensions/index.html)): <Error class: unknown class>