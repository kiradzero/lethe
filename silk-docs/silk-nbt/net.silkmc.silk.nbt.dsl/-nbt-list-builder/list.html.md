[silk-nbt](../../index.html)/[net.silkmc.silk.nbt.dsl](../index.html)/[NbtListBuilder](index.html)/list

# list

inline fun [list](list.html)(build: [NbtListBuilder](index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))([source](https://github.com/SilkMC/silk/tree/main/silk-nbt/src/main/kotlin/net/silkmc/silk/nbt/dsl/Dsl.kt#L172))

  

---

inline fun <[T](list.html)> [list](list.html)(value: [Iterable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-iterable/index.html)<[T](list.html)>)([source](https://github.com/SilkMC/silk/tree/main/silk-nbt/src/main/kotlin/net/silkmc/silk/nbt/dsl/Dsl.kt#L182))

Adds an NBT list (*not* a primitive array) with all elements in `value`.

#### Throws

[IllegalArgumentException](https://docs.oracle.com/javase/8/docs/api/java/lang/IllegalArgumentException.html)

if `T` not one of `Boolean`, `Byte`, `Short`, `Int`, `Long`, `Float`, `Double`, `Char` or `String`.