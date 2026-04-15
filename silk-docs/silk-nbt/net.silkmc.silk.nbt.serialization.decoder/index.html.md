[silk-nbt](../index.html)/net.silkmc.silk.nbt.serialization.decoder

# Package-level declarations

Logic for decoding an NbtElement to a serializable class

Types

## Types

[NbtByteArrayDecoder](-nbt-byte-array-decoder/index.html)

Link copied to clipboard

@ExperimentalSerializationApi

class [NbtByteArrayDecoder](-nbt-byte-array-decoder/index.html)(array: ByteArrayTag) : AbstractDecoder

[NbtCompoundDecoder](-nbt-compound-decoder/index.html)

Link copied to clipboard

@ExperimentalSerializationApi

class [NbtCompoundDecoder](-nbt-compound-decoder/index.html)(nbt: [Nbt](../net.silkmc.silk.nbt.serialization/-nbt/index.html), compound: CompoundTag) : [NbtTagDecoder](-nbt-tag-decoder/index.html)

[NbtIntArrayDecoder](-nbt-int-array-decoder/index.html)

Link copied to clipboard

@ExperimentalSerializationApi

class [NbtIntArrayDecoder](-nbt-int-array-decoder/index.html)(array: IntArrayTag) : AbstractDecoder

[NbtListDecoder](-nbt-list-decoder/index.html)

Link copied to clipboard

@ExperimentalSerializationApi

class [NbtListDecoder](-nbt-list-decoder/index.html)(nbt: [Nbt](../net.silkmc.silk.nbt.serialization/-nbt/index.html), list: ListTag) : [NbtTagDecoder](-nbt-tag-decoder/index.html)

[NbtLongArrayDecoder](-nbt-long-array-decoder/index.html)

Link copied to clipboard

@ExperimentalSerializationApi

class [NbtLongArrayDecoder](-nbt-long-array-decoder/index.html)(array: LongArrayTag) : AbstractDecoder

[NbtRootDecoder](-nbt-root-decoder/index.html)

Link copied to clipboard

@ExperimentalSerializationApi

class [NbtRootDecoder](-nbt-root-decoder/index.html)(nbt: [Nbt](../net.silkmc.silk.nbt.serialization/-nbt/index.html), element: Tag) : [NbtTagDecoder](-nbt-tag-decoder/index.html)

[NbtTagDecoder](-nbt-tag-decoder/index.html)

Link copied to clipboard

@ExperimentalSerializationApi

abstract class [NbtTagDecoder](-nbt-tag-decoder/index.html)(nbt: [Nbt](../net.silkmc.silk.nbt.serialization/-nbt/index.html)) : AbstractDecoder