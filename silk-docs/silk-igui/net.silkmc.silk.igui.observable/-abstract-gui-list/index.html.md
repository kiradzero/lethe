[silk-igui](../../index.html)/[net.silkmc.silk.igui.observable](../index.html)/AbstractGuiList

# AbstractGuiList

abstract class [AbstractGuiList](index.html)<[T](index.html), out [L](index.html) : [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[T](index.html)>>(collection: [L](index.html))([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/observable/GuiList.kt#L12))

Parent class of the immutable [GuiList](../-gui-list/index.html) and mutable [GuiMutableList](../-gui-mutable-list/index.html).

#### Inheritors

[GuiList](../-gui-list/index.html)

[GuiMutableList](../-gui-mutable-list/index.html)

Members

## Constructors

[AbstractGuiList](-abstract-gui-list.html)

Link copied to clipboard

constructor(collection: [L](index.html))

## Functions

[invokeListeners](invoke-listeners.html)

Link copied to clipboard

fun [invokeListeners](invoke-listeners.html)(): <Error class: unknown class>

Invokes all listeners, causing all open guis using this list to update.

[lookup](lookup.html)

Link copied to clipboard

inline suspend fun <[R](lookup.html)> [lookup](lookup.html)(block: ([List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[T](index.html)>) -> [R](lookup.html)): [R](lookup.html)

Provides access to the internal collection in an immutable form. Please do only use the collection inside the [block](lookup.html) lambda, as only there thread-safety can be guaranteed.

[onChange](on-change.html)

Link copied to clipboard

fun [onChange](on-change.html)(block: suspend ([List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[T](index.html)>) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Registers an onChangeListener, which will be called if the content of this list is mutated.

[removeOnChangeListener](remove-on-change-listener.html)

Link copied to clipboard

fun [removeOnChangeListener](remove-on-change-listener.html)(block: suspend ([List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[T](index.html)>) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Unregisters an already registered onChangeListener.