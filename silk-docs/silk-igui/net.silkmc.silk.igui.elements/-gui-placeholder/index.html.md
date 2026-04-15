[silk-igui](../../index.html)/[net.silkmc.silk.igui.elements](../index.html)/GuiPlaceholder

# GuiPlaceholder

open class [GuiPlaceholder](index.html)(val icon: [GuiIcon](../../net.silkmc.silk.igui/-gui-icon/index.html)) : [GuiElement](../../net.silkmc.silk.igui/-gui-element/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/elements/GuiPlaceholder.kt#L8))

#### Inheritors

[GuiButton](../-gui-button/index.html)

Members

## Constructors

[GuiPlaceholder](-gui-placeholder.html)

Link copied to clipboard

constructor(icon: [GuiIcon](../../net.silkmc.silk.igui/-gui-icon/index.html))

## Properties

[icon](icon.html)

Link copied to clipboard

val [icon](icon.html): [GuiIcon](../../net.silkmc.silk.igui/-gui-icon/index.html)

## Functions

[getItemStack](get-item-stack.html)

Link copied to clipboard

open suspend override fun [getItemStack](get-item-stack.html)(slotIndex: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): ItemStack

[onClick](on-click.html)

Link copied to clipboard

open suspend override fun [onClick](on-click.html)(clickEvent: [GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html))

[shouldCancel](should-cancel.html)

Link copied to clipboard

open override fun [shouldCancel](should-cancel.html)(clickEvent: [GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html)): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[startUsing](start-using.html)

Link copied to clipboard

open override fun [startUsing](start-using.html)(gui: [Gui](../../net.silkmc.silk.igui/-gui/index.html))

[stopUsing](stop-using.html)

Link copied to clipboard

open override fun [stopUsing](stop-using.html)(gui: [Gui](../../net.silkmc.silk.igui/-gui/index.html))