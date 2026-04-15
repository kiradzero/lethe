[silk-igui](../../index.html)/[net.silkmc.silk.igui.observable](../index.html)/GuiProperty

# GuiProperty

class [GuiProperty](index.html)<[T](index.html)>(value: [T](index.html))([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/observable/GuiProperty.kt#L14))

A property which can be used to represent mutable state in a gui. You can use the [net.silkmc.silk.igui.guiIcon](../../net.silkmc.silk.igui/gui-icon.html) function to specify how the value of this property can be rendered to the gui.

MembersMembers & Extensions

## Constructors

[GuiProperty](-gui-property.html)

Link copied to clipboard

constructor(value: [T](index.html))

## Functions

[get](get.html)

Link copied to clipboard

suspend fun [get](get.html)(): <Error class: unknown class>

Gets the current value of the property. This function is thread-safe.

[guiIcon](../../net.silkmc.silk.igui/gui-icon.html)

Link copied to clipboard

fun <[E](../../net.silkmc.silk.igui/gui-icon.html)> [GuiProperty](index.html)<[E](../../net.silkmc.silk.igui/gui-icon.html)>.[guiIcon](../../net.silkmc.silk.igui/gui-icon.html)(iconGenerator: ([E](../../net.silkmc.silk.igui/gui-icon.html)) -> ItemStack): [GuiIcon.VariableIcon](../../net.silkmc.silk.igui/-gui-icon/-variable-icon/index.html)<[E](../../net.silkmc.silk.igui/gui-icon.html)>

Creates a gui icon which automatically updates itself if the value of the property changes.

[invokeListeners](invoke-listeners.html)

Link copied to clipboard

fun [invokeListeners](invoke-listeners.html)(): <Error class: unknown class>

Invokes all listeners, causing all open guis using this list to update.

[onChange](on-change.html)

Link copied to clipboard

fun [onChange](on-change.html)(block: suspend ([T](index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Registers a new onChange listener, which will be called if the value of this property is updated.

[removeOnChangeListener](remove-on-change-listener.html)

Link copied to clipboard

fun [removeOnChangeListener](remove-on-change-listener.html)(block: suspend ([T](index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Unregisters an already registered onChangeListener.

[set](set.html)

Link copied to clipboard

suspend fun [set](set.html)(value: [T](index.html)): <Error class: unknown class>

Sets the value of this property, this will cause all guis which are currently displaying a [net.silkmc.silk.igui.GuiIcon](../../net.silkmc.silk.igui/-gui-icon/index.html) using this property to update. This function is thread-safe.