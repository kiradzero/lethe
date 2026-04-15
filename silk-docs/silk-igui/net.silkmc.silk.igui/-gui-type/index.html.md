[silk-igui](../../index.html)/[net.silkmc.silk.igui](../index.html)/GuiType

# GuiType

enum [GuiType](index.html) : [Enum](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-enum/index.html)<[GuiType](index.html)> ([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiType.kt#L9))

MembersEntries

## Entries

[NINE\_BY\_ONE](-n-i-n-e_-b-y_-o-n-e/index.html)

Link copied to clipboard

[NINE\_BY\_ONE](-n-i-n-e_-b-y_-o-n-e/index.html)

[NINE\_BY\_TWO](-n-i-n-e_-b-y_-t-w-o/index.html)

Link copied to clipboard

[NINE\_BY\_TWO](-n-i-n-e_-b-y_-t-w-o/index.html)

[NINE\_BY\_THREE](-n-i-n-e_-b-y_-t-h-r-e-e/index.html)

Link copied to clipboard

[NINE\_BY\_THREE](-n-i-n-e_-b-y_-t-h-r-e-e/index.html)

[NINE\_BY\_FOUR](-n-i-n-e_-b-y_-f-o-u-r/index.html)

Link copied to clipboard

[NINE\_BY\_FOUR](-n-i-n-e_-b-y_-f-o-u-r/index.html)

[NINE\_BY\_FIVE](-n-i-n-e_-b-y_-f-i-v-e/index.html)

Link copied to clipboard

[NINE\_BY\_FIVE](-n-i-n-e_-b-y_-f-i-v-e/index.html)

[NINE\_BY\_SIX](-n-i-n-e_-b-y_-s-i-x/index.html)

Link copied to clipboard

[NINE\_BY\_SIX](-n-i-n-e_-b-y_-s-i-x/index.html)

[THREE\_BY\_THREE](-t-h-r-e-e_-b-y_-t-h-r-e-e/index.html)

Link copied to clipboard

[THREE\_BY\_THREE](-t-h-r-e-e_-b-y_-t-h-r-e-e/index.html)

## Properties

[dimensions](dimensions.html)

Link copied to clipboard

val [dimensions](dimensions.html): [GuiDimensions](../-gui-dimensions/index.html)

[entries](entries.html)

Link copied to clipboard

val [entries](entries.html): [EnumEntries](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.enums/-enum-entries/index.html)<[GuiType](index.html)>

Returns a representation of an immutable list of all enum entries, in the order they're declared.

[name](-t-h-r-e-e_-b-y_-t-h-r-e-e/index.html#-372974862%2FProperties%2F-1174248208)

Link copied to clipboard

val [name](-t-h-r-e-e_-b-y_-t-h-r-e-e/index.html#-372974862%2FProperties%2F-1174248208): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)

[ordinal](-t-h-r-e-e_-b-y_-t-h-r-e-e/index.html#-739389684%2FProperties%2F-1174248208)

Link copied to clipboard

val [ordinal](-t-h-r-e-e_-b-y_-t-h-r-e-e/index.html#-739389684%2FProperties%2F-1174248208): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[screenHandlerType](screen-handler-type.html)

Link copied to clipboard

val [screenHandlerType](screen-handler-type.html): MenuType<\*>

## Functions

[createScreenHandler](create-screen-handler.html)

Link copied to clipboard

fun [createScreenHandler](create-screen-handler.html)(gui: [Gui](../-gui/index.html), syncId: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), inventory: Inventory, container: Container): [GuiScreenHandler](../-gui-screen-handler/index.html)

[valueOf](value-of.html)

Link copied to clipboard

fun [valueOf](value-of.html)(value: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)): [GuiType](index.html)

Returns the enum constant of this type with the specified name. The string must match exactly an identifier used to declare an enum constant in this type. (Extraneous whitespace characters are not permitted.)

[values](values.html)

Link copied to clipboard

fun [values](values.html)(): [Array](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-array/index.html)<[GuiType](index.html)>

Returns an array containing the constants of this enum type, in the order they're declared.