[silk-igui](../../../index.html)/[net.silkmc.silk.igui](../../index.html)/[GuiBuilder](../index.html)/EventHandlerBuilder

# EventHandlerBuilder

class [EventHandlerBuilder](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiBuilder.kt#L298))

Members

## Constructors

[EventHandlerBuilder](-event-handler-builder.html)

Link copied to clipboard

constructor()

## Functions

[onClick](on-click.html)

Link copied to clipboard

fun [onClick](on-click.html)(onClick: suspend ([GuiClickEvent](../../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

And event callback which will be invoked if a player interacts with the inventory.

[onClose](on-close.html)

Link copied to clipboard

fun [onClose](on-close.html)(onClose: suspend ([GuiCloseEvent](../../../net.silkmc.silk.igui.events/-gui-close-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

An event callback which will be invoked if the gui inventory gets closed.