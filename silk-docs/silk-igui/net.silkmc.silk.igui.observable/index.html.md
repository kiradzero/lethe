[silk-igui](../index.html)/net.silkmc.silk.igui.observable

# Package-level declarations

Observable lists and properties which are used by GUI elements to handle non-static content

TypesFunctions

## Types

[AbstractGuiList](-abstract-gui-list/index.html)

Link copied to clipboard

abstract class [AbstractGuiList](-abstract-gui-list/index.html)<[T](-abstract-gui-list/index.html), out [L](-abstract-gui-list/index.html) : [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[T](-abstract-gui-list/index.html)>>(collection: [L](-abstract-gui-list/index.html))

Parent class of the immutable [GuiList](-gui-list/index.html) and mutable [GuiMutableList](-gui-mutable-list/index.html).

[GuiList](-gui-list/index.html)

Link copied to clipboard

class [GuiList](-gui-list/index.html)<[T](-gui-list/index.html)>(collection: [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[T](-gui-list/index.html)>) : [AbstractGuiList](-abstract-gui-list/index.html)<[T](-gui-list/index.html), [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[T](-gui-list/index.html)>>

Wraps a normal list into a format which can be used by specific gui components - the most prominent one being [net.silkmc.silk.igui.GuiCompound](../net.silkmc.silk.igui/-gui-compound/index.html). This gui list is immutable.

[GuiMutableList](-gui-mutable-list/index.html)

Link copied to clipboard

class [GuiMutableList](-gui-mutable-list/index.html)<[T](-gui-mutable-list/index.html)>(collection: [MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<[T](-gui-mutable-list/index.html)>) : [AbstractGuiList](-abstract-gui-list/index.html)<[T](-gui-mutable-list/index.html), [MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<[T](-gui-mutable-list/index.html)>>

Does the same as [GuiList](-gui-list/index.html), but is mutatable. If you change the content if this list using the [mutate](-gui-mutable-list/mutate.html) function, the gui will update accordingly.

[GuiProperty](-gui-property/index.html)

Link copied to clipboard

class [GuiProperty](-gui-property/index.html)<[T](-gui-property/index.html)>(value: [T](-gui-property/index.html))

A property which can be used to represent mutable state in a gui. You can use the [net.silkmc.silk.igui.guiIcon](../net.silkmc.silk.igui/gui-icon.html) function to specify how the value of this property can be rendered to the gui.

## Functions

[asGuiList](as-gui-list.html)

Link copied to clipboard

fun <[T](as-gui-list.html)> [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[T](as-gui-list.html)>.[asGuiList](as-gui-list.html)(): [GuiList](-gui-list/index.html)<[T](as-gui-list.html)>

Wraps this list in a [GuiList](-gui-list/index.html). This list is immutable and therefore static in the gui.

[asMutableGuiList](as-mutable-gui-list.html)

Link copied to clipboard

fun <[T](as-mutable-gui-list.html)> [MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<[T](as-mutable-gui-list.html)>.[asMutableGuiList](as-mutable-gui-list.html)(): [GuiMutableList](-gui-mutable-list/index.html)<[T](as-mutable-gui-list.html)>

Wraps this list in a [GuiMutableList](-gui-mutable-list/index.html), which informs gui components about any content updates.

[toGuiList](to-gui-list.html)

Link copied to clipboard

fun <[T](to-gui-list.html)> [Iterable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-iterable/index.html)<[T](to-gui-list.html)>.[toGuiList](to-gui-list.html)(): <Error class: unknown class>

Creates a new [GuiList](-gui-list/index.html) out of the content of this iterable. This list is immutable and therefore static in the gui.

[toMutableGuiList](to-mutable-gui-list.html)

Link copied to clipboard

fun <[T](to-mutable-gui-list.html)> [Iterable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-iterable/index.html)<[T](to-mutable-gui-list.html)>.[toMutableGuiList](to-mutable-gui-list.html)(): <Error class: unknown class>

Creates a new [GuiMutableList](-gui-mutable-list/index.html), which informs gui components about any content updates, out of the content of this iterable.