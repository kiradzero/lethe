[silk-igui](../../index.html)/[net.silkmc.silk.igui](../index.html)/GuiIcon

# GuiIcon

abstract class [GuiIcon](index.html) : [GuiUseable](../-gui-useable/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiIcon.kt#L10))

#### Inheritors

[StaticIcon](-static-icon/index.html)

[VariableIcon](-variable-icon/index.html)

Members

## Constructors

[GuiIcon](-gui-icon.html)

Link copied to clipboard

constructor()

## Types

[StaticIcon](-static-icon/index.html)

Link copied to clipboard

class [StaticIcon](-static-icon/index.html)(val itemStack: ItemStack) : [GuiIcon](index.html)

[VariableIcon](-variable-icon/index.html)

Link copied to clipboard

class [VariableIcon](-variable-icon/index.html)<[E](-variable-icon/index.html)>(val property: [GuiProperty](../../net.silkmc.silk.igui.observable/-gui-property/index.html)<[E](-variable-icon/index.html)>, val iconGenerator: ([E](-variable-icon/index.html)) -> ItemStack) : [GuiIcon](index.html)

## Properties

[inUse](../-gui-useable/in-use.html)

Link copied to clipboard

var [inUse](../-gui-useable/in-use.html): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[itemStack](item-stack.html)

Link copied to clipboard

abstract val [itemStack](item-stack.html): ItemStack