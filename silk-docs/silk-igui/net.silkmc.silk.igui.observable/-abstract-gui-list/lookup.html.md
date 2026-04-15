[silk-igui](../../index.html)/[net.silkmc.silk.igui.observable](../index.html)/[AbstractGuiList](index.html)/lookup

# lookup

inline suspend fun <[R](lookup.html)> [lookup](lookup.html)(block: ([List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[T](index.html)>) -> [R](lookup.html)): [R](lookup.html)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/observable/GuiList.kt#L43))

Provides access to the internal collection in an immutable form. Please do only use the collection inside the [block](lookup.html) lambda, as only there thread-safety can be guaranteed.