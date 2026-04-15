[silk-nbt](../index.html)/net.silkmc.silk.nbt.serialization.encoder

# Package-level declarations

Logic for encoding a serializable class to an NbtElement

Types

## Types

[NbtCompoundEncoder](-nbt-compound-encoder/index.html)

Link copied to clipboard

@ExperimentalSerializationApi

class [NbtCompoundEncoder](-nbt-compound-encoder/index.html)(nbt: [Nbt](../net.silkmc.silk.nbt.serialization/-nbt/index.html), consumer: (CompoundTag) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)) : [NbtTagEncoder](-nbt-tag-encoder/index.html)

[NbtListEncoder](-nbt-list-encoder/index.html)

Link copied to clipboard

@ExperimentalSerializationApi

class [NbtListEncoder](-nbt-list-encoder/index.html)(nbt: [Nbt](../net.silkmc.silk.nbt.serialization/-nbt/index.html), consumer: (ListTag) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)) : [NbtTagEncoder](-nbt-tag-encoder/index.html)

[NbtRootEncoder](-nbt-root-encoder/index.html)

Link copied to clipboard

@ExperimentalSerializationApi

class [NbtRootEncoder](-nbt-root-encoder/index.html)(nbt: [Nbt](../net.silkmc.silk.nbt.serialization/-nbt/index.html)) : [NbtTagEncoder](-nbt-tag-encoder/index.html)

[NbtTagEncoder](-nbt-tag-encoder/index.html)

Link copied to clipboard

@ExperimentalSerializationApi

abstract class [NbtTagEncoder](-nbt-tag-encoder/index.html)(nbt: [Nbt](../net.silkmc.silk.nbt.serialization/-nbt/index.html)) : AbstractEncoder