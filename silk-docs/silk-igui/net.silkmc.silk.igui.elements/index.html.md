[silk-igui](../index.html)/net.silkmc.silk.igui.elements

# Package-level declarations

GUI elements can be rendered by a GUI implementation

Types

## Types

[GuiButton](-gui-button/index.html)

Link copied to clipboard

open class [GuiButton](-gui-button/index.html)(val icon: [GuiIcon](../net.silkmc.silk.igui/-gui-icon/index.html), onClick: suspend ([GuiClickEvent](../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)) : [GuiPlaceholder](-gui-placeholder/index.html)

[GuiButtonCompoundScroll](-gui-button-compound-scroll/index.html)

Link copied to clipboard

class [GuiButtonCompoundScroll](-gui-button-compound-scroll/index.html)(val icon: [GuiIcon](../net.silkmc.silk.igui/-gui-icon/index.html), val compound: [GuiCompound](../net.silkmc.silk.igui/-gui-compound/index.html)<\*>, val reverse: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html), val speed: [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html), val scrollDistance: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html), val scrollTimes: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)) : [GuiButton](-gui-button/index.html)

[GuiButtonPageChange](-gui-button-page-change/index.html)

Link copied to clipboard

class [GuiButtonPageChange](-gui-button-page-change/index.html)(val icon: [GuiIcon](../net.silkmc.silk.igui/-gui-icon/index.html), calculator: [GuiButtonPageChange.Calculator](-gui-button-page-change/-calculator/index.html), shouldChange: suspend ([GuiClickEvent](../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html), onChange: suspend ([GuiClickEvent](../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)?) : [GuiButton](-gui-button/index.html)

[GuiCompoundElement](-gui-compound-element/index.html)

Link copied to clipboard

class [GuiCompoundElement](-gui-compound-element/index.html)(val compound: [GuiCompound](../net.silkmc.silk.igui/-gui-compound/index.html)<\*>) : [GuiElement](../net.silkmc.silk.igui/-gui-element/index.html)

[GuiFreeSlot](-gui-free-slot/index.html)

Link copied to clipboard

class [GuiFreeSlot](-gui-free-slot/index.html)(onClick: suspend ([GuiClickEvent](../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)?) : [GuiElement](../net.silkmc.silk.igui/-gui-element/index.html)

[GuiPlaceholder](-gui-placeholder/index.html)

Link copied to clipboard

open class [GuiPlaceholder](-gui-placeholder/index.html)(val icon: [GuiIcon](../net.silkmc.silk.igui/-gui-icon/index.html)) : [GuiElement](../net.silkmc.silk.igui/-gui-element/index.html)