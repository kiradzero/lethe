[silk-igui](../../index.html)/[net.silkmc.silk.igui](../index.html)/GuiActionType

# GuiActionType

enum [GuiActionType](index.html) : [Enum](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-enum/index.html)<[GuiActionType](index.html)> ([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiActionType.kt#L5))

MembersEntries

## Entries

[PICKUP](-p-i-c-k-u-p/index.html)

Link copied to clipboard

[PICKUP](-p-i-c-k-u-p/index.html)

A normal slot click.

[PICKUP\_ALL](-p-i-c-k-u-p_-a-l-l/index.html)

Link copied to clipboard

[PICKUP\_ALL](-p-i-c-k-u-p_-a-l-l/index.html)

A double slot click (to pick up all items of a stack).

[INSERT](-i-n-s-e-r-t/index.html)

Link copied to clipboard

[INSERT](-i-n-s-e-r-t/index.html)

Inserting items into an inventory.

[SHIFT\_CLICK](-s-h-i-f-t_-c-l-i-c-k/index.html)

Link copied to clipboard

[SHIFT\_CLICK](-s-h-i-f-t_-c-l-i-c-k/index.html)

Moving items from one inventory to another using shift.

[HOTKEY\_SWAP](-h-o-t-k-e-y_-s-w-a-p/index.html)

Link copied to clipboard

[HOTKEY\_SWAP](-h-o-t-k-e-y_-s-w-a-p/index.html)

Moving items from one inventory to another using a hotkey (e.g. 0 - 9).

[MIDDLE\_CLICK](-m-i-d-d-l-e_-c-l-i-c-k/index.html)

Link copied to clipboard

[MIDDLE\_CLICK](-m-i-d-d-l-e_-c-l-i-c-k/index.html)

Cloning an ItemStack by middle clicking it.

[THROW\_ALL](-t-h-r-o-w_-a-l-l/index.html)

Link copied to clipboard

[THROW\_ALL](-t-h-r-o-w_-a-l-l/index.html)

Throw away a whole ItemStack (e.g. using CTRL + Q).

[THROW\_ONE](-t-h-r-o-w_-o-n-e/index.html)

Link copied to clipboard

[THROW\_ONE](-t-h-r-o-w_-o-n-e/index.html)

Throw away one item of an ItemStack (e.g. using Q).

[DRAG](-d-r-a-g/index.html)

Link copied to clipboard

[DRAG](-d-r-a-g/index.html)

Using a dragging feature.

[DRAG\_START](-d-r-a-g_-s-t-a-r-t/index.html)

Link copied to clipboard

[DRAG\_START](-d-r-a-g_-s-t-a-r-t/index.html)

Start using a dragging feature.

[DRAG\_END](-d-r-a-g_-e-n-d/index.html)

Link copied to clipboard

[DRAG\_END](-d-r-a-g_-e-n-d/index.html)

Finish using a dragging feature.

## Types

[Companion](-companion/index.html)

Link copied to clipboard

object [Companion](-companion/index.html)

## Properties

[entries](entries.html)

Link copied to clipboard

val [entries](entries.html): [EnumEntries](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.enums/-enum-entries/index.html)<[GuiActionType](index.html)>

Returns a representation of an immutable list of all enum entries, in the order they're declared.

[name](../-gui-type/-t-h-r-e-e_-b-y_-t-h-r-e-e/index.html#-372974862%2FProperties%2F-1174248208)

Link copied to clipboard

val [name](../-gui-type/-t-h-r-e-e_-b-y_-t-h-r-e-e/index.html#-372974862%2FProperties%2F-1174248208): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)

[ordinal](../-gui-type/-t-h-r-e-e_-b-y_-t-h-r-e-e/index.html#-739389684%2FProperties%2F-1174248208)

Link copied to clipboard

val [ordinal](../-gui-type/-t-h-r-e-e_-b-y_-t-h-r-e-e/index.html#-739389684%2FProperties%2F-1174248208): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

## Functions

[valueOf](value-of.html)

Link copied to clipboard

fun [valueOf](value-of.html)(value: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)): [GuiActionType](index.html)

Returns the enum constant of this type with the specified name. The string must match exactly an identifier used to declare an enum constant in this type. (Extraneous whitespace characters are not permitted.)

[values](values.html)

Link copied to clipboard

fun [values](values.html)(): [Array](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-array/index.html)<[GuiActionType](index.html)>

Returns an array containing the constants of this enum type, in the order they're declared.