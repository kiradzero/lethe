[silk-igui](../../index.html)/[net.silkmc.silk.igui.events](../index.html)/GuiClickEvent

# GuiClickEvent

class [GuiClickEvent](index.html)(val gui: [Gui](../../net.silkmc.silk.igui/-gui/index.html), val player: Player, val type: [GuiActionType](../../net.silkmc.silk.igui/-gui-action-type/index.html), val slotIndex: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), val slot: Slot?, val guiSlot: [GuiSlot](../../net.silkmc.silk.igui/-gui-slot/index.html)?) : [GuiPlayerEvent](../../net.silkmc.silk.igui/-gui-player-event/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/events/GuiClickEvent.kt#L10))

Members

## Constructors

[GuiClickEvent](-gui-click-event.html)

Link copied to clipboard

constructor(gui: [Gui](../../net.silkmc.silk.igui/-gui/index.html), player: Player, type: [GuiActionType](../../net.silkmc.silk.igui/-gui-action-type/index.html), slotIndex: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), slot: Slot?, guiSlot: [GuiSlot](../../net.silkmc.silk.igui/-gui-slot/index.html)?)

## Properties

[gui](gui.html)

Link copied to clipboard

open override val [gui](gui.html): [Gui](../../net.silkmc.silk.igui/-gui/index.html)

[guiSlot](gui-slot.html)

Link copied to clipboard

val [guiSlot](gui-slot.html): [GuiSlot](../../net.silkmc.silk.igui/-gui-slot/index.html)?

[player](player.html)

Link copied to clipboard

open override val [player](player.html): Player

[slot](slot.html)

Link copied to clipboard

val [slot](slot.html): Slot?

[slotIndex](slot-index.html)

Link copied to clipboard

val [slotIndex](slot-index.html): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[type](type.html)

Link copied to clipboard

val [type](type.html): [GuiActionType](../../net.silkmc.silk.igui/-gui-action-type/index.html)