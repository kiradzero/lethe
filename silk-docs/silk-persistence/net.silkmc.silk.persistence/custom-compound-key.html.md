[silk-persistence](../index.html)/[net.silkmc.silk.persistence](index.html)/customCompoundKey

# customCompoundKey

inline fun <[T](custom-compound-key.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html), [NbtType](custom-compound-key.html) : Tag> [customCompoundKey](custom-compound-key.html)(id: Identifier, crossinline valueToNbt: (value: [T](custom-compound-key.html)) -> [NbtType](custom-compound-key.html), crossinline nbtToValue: (nbtElement: [NbtType](custom-compound-key.html)) -> [T](custom-compound-key.html)): [CompoundKey](-compound-key/index.html)<[T](custom-compound-key.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-persistence/src/main/kotlin/net/silkmc/silk/persistence/CompoundKey.kt#L57))

Creates a [CompoundKey](-compound-key/index.html) which can be used to read and write data to a [PersistentCompound](-persistent-compound/index.html) in a typesafe way.

This compound key allows you to specify custom serialization or conversion logic to convert elements of the type [T](custom-compound-key.html) to NbtElements of the type [NbtType](custom-compound-key.html).

#### Parameters

id

the unique identifier for this key, this should contain your mod id

---

@[JvmName](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.jvm/-jvm-name/index.html)(name = "customCompoundKeyNbtElement")

inline fun <[T](custom-compound-key.html) : [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)> [customCompoundKey](custom-compound-key.html)(id: Identifier, crossinline convertValueToNbtElement: (value: [T](custom-compound-key.html)) -> Tag, crossinline convertNbtElementToValue: (nbtElement: Tag) -> [T](custom-compound-key.html)): [CompoundKey](-compound-key/index.html)<[T](custom-compound-key.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-persistence/src/main/kotlin/net/silkmc/silk/persistence/CompoundKey.kt#L77))

Creates a [CompoundKey](-compound-key/index.html) which can be used to read and write data to a [PersistentCompound](-persistent-compound/index.html) in a typesafe way.

This compound key allows you to specify custom serialization or conversion logic to convert elements of the type [T](custom-compound-key.html) to NbtElements of the type Tag (this is the version of the [customCompoundKey](custom-compound-key.html) function with no specific NbtElement type).

#### Parameters

id

the unique identifier for this key, this should contain your mod id