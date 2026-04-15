[silk-igui](../../index.html)/[net.silkmc.silk.igui.observable](../index.html)/GuiMutableList

# GuiMutableList

class [GuiMutableList](index.html)<[T](index.html)>(collection: [MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<[T](index.html)>) : [AbstractGuiList](../-abstract-gui-list/index.html)<[T](index.html), [MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<[T](index.html)>> ([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/observable/GuiList.kt#L62))

Does the same as [GuiList](../-gui-list/index.html), but is mutatable. If you change the content if this list using the [mutate](mutate.html) function, the gui will update accordingly.

#### See also

[GuiList](../-gui-list/index.html)

Members

## Constructors

[GuiMutableList](-gui-mutable-list.html)

Link copied to clipboard

constructor(collection: [MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<[T](index.html)>)

## Functions

[invokeListeners](../-abstract-gui-list/invoke-listeners.html)

Link copied to clipboard

fun [invokeListeners](../-abstract-gui-list/invoke-listeners.html)(): <Error class: unknown class>

Invokes all listeners, causing all open guis using this list to update.

[lookup](../-abstract-gui-list/lookup.html)

Link copied to clipboard

inline suspend fun <[R](../-abstract-gui-list/lookup.html)> [lookup](../-abstract-gui-list/lookup.html)(block: ([List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[T](index.html)>) -> [R](../-abstract-gui-list/lookup.html)): [R](../-abstract-gui-list/lookup.html)

Provides access to the internal collection in an immutable form. Please do only use the collection inside the [block](../-abstract-gui-list/lookup.html) lambda, as only there thread-safety can be guaranteed.

[mutate](mutate.html)

Link copied to clipboard

inline suspend fun [mutate](mutate.html)(crossinline block: suspend ([MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<[T](index.html)>) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>

Inside the given [block](mutate.html), you can mutate this list. All guis currently using this list will be informed after that mutation, to update properly.

[onChange](../-abstract-gui-list/on-change.html)

Link copied to clipboard

fun [onChange](../-abstract-gui-list/on-change.html)(block: suspend ([List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[T](index.html)>) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Registers an onChangeListener, which will be called if the content of this list is mutated.

[removeOnChangeListener](../-abstract-gui-list/remove-on-change-listener.html)

Link copied to clipboard

fun [removeOnChangeListener](../-abstract-gui-list/remove-on-change-listener.html)(block: suspend ([List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[T](index.html)>) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Unregisters an already registered onChangeListener.