[silk-igui](../../index.html)/[net.silkmc.silk.igui](../index.html)/GuiEventHandler

# GuiEventHandler

class [GuiEventHandler](index.html)(val onClick: suspend ([GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)?, val onClose: suspend ([GuiCloseEvent](../../net.silkmc.silk.igui.events/-gui-close-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)?)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiEventHandler.kt#L6))

Members

## Constructors

[GuiEventHandler](-gui-event-handler.html)

Link copied to clipboard

constructor(onClick: suspend ([GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)?, onClose: suspend ([GuiCloseEvent](../../net.silkmc.silk.igui.events/-gui-close-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)?)

## Properties

[onClick](on-click.html)

Link copied to clipboard

val [onClick](on-click.html): suspend ([GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)?

[onClose](on-close.html)

Link copied to clipboard

val [onClose](on-close.html): suspend ([GuiCloseEvent](../../net.silkmc.silk.igui.events/-gui-close-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)?