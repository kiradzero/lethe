[silk-igui](../../index.html)/[net.silkmc.silk.igui.observable](../index.html)/GuiList

# GuiList

class [GuiList](index.html)<[T](index.html)>(collection: [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[T](index.html)>) : [AbstractGuiList](../-abstract-gui-list/index.html)<[T](index.html), [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[T](index.html)>> ([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/observable/GuiList.kt#L54))

Wraps a normal list into a format which can be used by specific gui components - the most prominent one being [net.silkmc.silk.igui.GuiCompound](../../net.silkmc.silk.igui/-gui-compound/index.html). This gui list is immutable.

Members

## Constructors

[GuiList](-gui-list.html)

Link copied to clipboard

constructor(collection: [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[T](index.html)>)

## Functions

[invokeListeners](../-abstract-gui-list/invoke-listeners.html)

Link copied to clipboard

fun [invokeListeners](../-abstract-gui-list/invoke-listeners.html)(): <Error class: unknown class>

Invokes all listeners, causing all open guis using this list to update.

[lookup](../-abstract-gui-list/lookup.html)

Link copied to clipboard

inline suspend fun <[R](../-abstract-gui-list/lookup.html)> [lookup](../-abstract-gui-list/lookup.html)(block: ([List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[T](index.html)>) -> [R](../-abstract-gui-list/lookup.html)): [R](../-abstract-gui-list/lookup.html)

Provides access to the internal collection in an immutable form. Please do only use the collection inside the [block](../-abstract-gui-list/lookup.html) lambda, as only there thread-safety can be guaranteed.

[onChange](../-abstract-gui-list/on-change.html)

Link copied to clipboard

fun [onChange](../-abstract-gui-list/on-change.html)(block: suspend ([List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[T](index.html)>) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Registers an onChangeListener, which will be called if the content of this list is mutated.

[removeOnChangeListener](../-abstract-gui-list/remove-on-change-listener.html)

Link copied to clipboard

fun [removeOnChangeListener](../-abstract-gui-list/remove-on-change-listener.html)(block: suspend ([List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[T](index.html)>) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Unregisters an already registered onChangeListener.