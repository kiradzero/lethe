[silk-core](../index.html)/[net.silkmc.silk.core.kotlin](index.html)/asMinecraftRandom

# asMinecraftRandom

fun [Random](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.random/-random/index.html).[asMinecraftRandom](as-minecraft-random.html)(): RandomSource([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/kotlin/RandomSource.kt#L54))

Returns a Minecraft RandomSource wrapped this Kotlin [Random](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.random/-random/index.html).

This should only be used in very simple cases, for example when calling `Registry::getRandom`.