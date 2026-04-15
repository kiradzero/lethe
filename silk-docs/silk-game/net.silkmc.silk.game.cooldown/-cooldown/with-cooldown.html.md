[silk-game](../../index.html)/[net.silkmc.silk.game.cooldown](../index.html)/[Cooldown](index.html)/withCooldown

# withCooldown

inline fun <[R](with-cooldown.html)> [withCooldown](with-cooldown.html)(entity: Entity, delay: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html) = defaultLength, block: () -> [R](with-cooldown.html)): [R](with-cooldown.html)?([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/cooldown/Cooldown.kt#L45))

Executes the given [block](with-cooldown.html) **if** the [entity](with-cooldown.html) currently does not have this cooldown. If the [block](with-cooldown.html) is executed, this function will call [applyCooldown](apply-cooldown.html). After the given [delay](with-cooldown.html), the cooldown will be removed automatically.