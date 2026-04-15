[silk-game](../index.html)/[net.silkmc.silk.game.sideboard](index.html)/sideboard

# sideboard

inline fun [sideboard](sideboard.html)(displayName: Component, name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html) = displayName.string.filter { it.isLetter() }.take(16), numberFormat: NumberFormat = BlankFormat.INSTANCE, builder: [SideboardBuilder](-sideboard-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): [Sideboard](-sideboard/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/sideboard/SideboardBuilder.kt#L44))

Opens a new sideboard [builder](sideboard.html) and returns the final sideboard.

You can then open the sideboard to a ServerPlayerEntity using ServerPlayerEntity.showSideboard.

#### Return

the final instance of [Sideboard](-sideboard/index.html)

#### Parameters

displayName

the name of sideboard, which is displayed on the top

name

an optional internal name of the sideboard (only visible to the player via commands) - this defaults to the string of [displayName](sideboard.html)

builder

the [SideboardBuilder](-sideboard-builder/index.html)