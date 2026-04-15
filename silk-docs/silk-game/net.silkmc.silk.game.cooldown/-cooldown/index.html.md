[silk-game](../../index.html)/[net.silkmc.silk.game.cooldown](../index.html)/Cooldown

# Cooldown

class [Cooldown](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/cooldown/Cooldown.kt#L17))

A key used by all cooldown functions in net.silkmc.silk.game.cooldown for storing cooldowns.#

#### Parameters

defaultLength

The cooldown length in milliseconds which is used if no other length has been given to the cooldown functions. This defaults to 50ms = 1 tick.

Members

## Constructors

[Cooldown](-cooldown.html)

Link copied to clipboard

constructor(defaultLength: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html) = 50)

constructor(id: Identifier, defaultLength: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html) = 50)

## Properties

[defaultLength](default-length.html)

Link copied to clipboard

val [defaultLength](default-length.html): [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html)

[key](key.html)

Link copied to clipboard

val [key](key.html): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)

## Functions

[applyCooldown](apply-cooldown.html)

Link copied to clipboard

fun [applyCooldown](apply-cooldown.html)(entity: Entity, delay: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html) = defaultLength)

Applies this cooldown to the given [entity](apply-cooldown.html). After the given [delay](apply-cooldown.html), the cooldown will be removed automatically.

[hasCooldown](has-cooldown.html)

Link copied to clipboard

fun [hasCooldown](has-cooldown.html)(entity: Entity): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

Checks if this [entity](has-cooldown.html) currently has the given cooldown (specified by [key](key.html)).

[withCooldown](with-cooldown.html)

Link copied to clipboard

inline fun <[R](with-cooldown.html)> [withCooldown](with-cooldown.html)(entity: Entity, delay: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html) = defaultLength, block: () -> [R](with-cooldown.html)): [R](with-cooldown.html)?

Executes the given [block](with-cooldown.html) **if** the [entity](with-cooldown.html) currently does not have this cooldown. If the [block](with-cooldown.html) is executed, this function will call [applyCooldown](apply-cooldown.html). After the given [delay](with-cooldown.html), the cooldown will be removed automatically.