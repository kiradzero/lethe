[silk-igui](../../../index.html)/[net.silkmc.silk.igui](../../index.html)/[GuiIcon](../index.html)/VariableIcon

# VariableIcon

class [VariableIcon](index.html)<[E](index.html)>(val property: [GuiProperty](../../../net.silkmc.silk.igui.observable/-gui-property/index.html)<[E](index.html)>, val iconGenerator: ([E](index.html)) -> ItemStack) : [GuiIcon](../index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiIcon.kt#L18))

Members

## Constructors

[VariableIcon](-variable-icon.html)

Link copied to clipboard

constructor(property: [GuiProperty](../../../net.silkmc.silk.igui.observable/-gui-property/index.html)<[E](index.html)>, iconGenerator: ([E](index.html)) -> ItemStack)

## Properties

[iconGenerator](icon-generator.html)

Link copied to clipboard

val [iconGenerator](icon-generator.html): ([E](index.html)) -> ItemStack

[inUse](../../-gui-useable/in-use.html)

Link copied to clipboard

var [inUse](../../-gui-useable/in-use.html): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[itemStack](item-stack.html)

Link copied to clipboard

open override val [itemStack](item-stack.html): ItemStack

[property](property.html)

Link copied to clipboard

val [property](property.html): [GuiProperty](../../../net.silkmc.silk.igui.observable/-gui-property/index.html)<[E](index.html)>