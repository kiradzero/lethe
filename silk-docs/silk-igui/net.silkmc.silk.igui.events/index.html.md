[silk-igui](../index.html)/net.silkmc.silk.igui.events

# Package-level declarations

GUI events are passed to the user of this API for usage in callbacks

Types

## Types

[GuiClickEvent](-gui-click-event/index.html)

Link copied to clipboard

class [GuiClickEvent](-gui-click-event/index.html)(val gui: [Gui](../net.silkmc.silk.igui/-gui/index.html), val player: Player, val type: [GuiActionType](../net.silkmc.silk.igui/-gui-action-type/index.html), val slotIndex: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), val slot: Slot?, val guiSlot: [GuiSlot](../net.silkmc.silk.igui/-gui-slot/index.html)?) : [GuiPlayerEvent](../net.silkmc.silk.igui/-gui-player-event/index.html)

[GuiCloseEvent](-gui-close-event/index.html)

Link copied to clipboard

class [GuiCloseEvent](-gui-close-event/index.html)(val gui: [Gui](../net.silkmc.silk.igui/-gui/index.html), val player: Player) : [GuiPlayerEvent](../net.silkmc.silk.igui/-gui-player-event/index.html)