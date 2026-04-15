[silk-igui](../../index.html)/[net.silkmc.silk.igui.observable](../index.html)/[GuiMutableList](index.html)/mutate

# mutate

inline suspend fun [mutate](mutate.html)(crossinline block: suspend ([MutableList](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-mutable-list/index.html)<[T](index.html)>) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/observable/GuiList.kt#L71))

Inside the given [block](mutate.html), you can mutate this list. All guis currently using this list will be informed after that mutation, to update properly.

This functions suspends until the mutation is complete.

#### Return

the job which updates the gui