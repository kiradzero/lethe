[silk-nbt](../index.html)/[net.silkmc.silk.nbt.serialization](index.html)/encodeToNbtElement

# encodeToNbtElement

inline fun <[T](encode-to-nbt-element.html)> [Nbt](-nbt/index.html).[encodeToNbtElement](encode-to-nbt-element.html)(value: [T](encode-to-nbt-element.html)): Tag([source](https://github.com/SilkMC/silk/tree/main/silk-nbt/src/main/kotlin/net/silkmc/silk/nbt/serialization/NbtSerialization.kt#L54))

Encodes the given [value](encode-to-nbt-element.html) to an Tag. If the given value of the type [T](encode-to-nbt-element.html) can be represented by a primitive NbtElement, such an element will be the result of this function. Otherwise, an net.minecraft.nbt.CompoundTag will be created.