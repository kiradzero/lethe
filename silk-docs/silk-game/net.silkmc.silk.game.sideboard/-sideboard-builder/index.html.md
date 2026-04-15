[silk-game](../../index.html)/[net.silkmc.silk.game.sideboard](../index.html)/SideboardBuilder

# SideboardBuilder

class [SideboardBuilder](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-game/src/main/kotlin/net/silkmc/silk/game/sideboard/SideboardBuilder.kt#L56))

A helper class which is used to create a [Sideboard](../-sideboard/index.html).

You probably want to use this class via the [sideboard](../sideboard.html) function.

Members

## Constructors

[SideboardBuilder](-sideboard-builder.html)

Link copied to clipboard

constructor()

## Functions

[emitLiteralText](emit-literal-text.html)

Link copied to clipboard

inline suspend fun FlowCollector<Component>.[emitLiteralText](emit-literal-text.html)(baseText: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)? = null, crossinline builder: [LiteralTextBuilder](../../../silk-core/net.silkmc.silk.core.text/-literal-text-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = {})

A utility function, allowing you to emit a Text to the flow, which is built by an easy to use literalText builder.

[emptyLine](empty-line.html)

Link copied to clipboard

fun [emptyLine](empty-line.html)()

Adds an empty line to the board.

[line](line.html)

Link copied to clipboard

inline fun [line](line.html)(block: () -> Component)

Adds a simple and static line of text. The [block](line.html) parameter can be used to add some additional logic.

fun [line](line.html)(flow: Flow<Component>)

Shortcut for adding a [SideboardLine.Changing](../-sideboard-line/-changing/index.html).

fun [line](line.html)(text: Component)

Adds a simple and static line of text.

fun [line](line.html)(line: [SideboardLine](../-sideboard-line/index.html))

Adds any line implementing the [SideboardLine](../-sideboard-line/index.html) interface.

[lineChanging](line-changing.html)

Link copied to clipboard

inline fun [lineChanging](line-changing.html)(crossinline flowBuilder: suspend FlowCollector<Component>.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html))

Adds a line where the content is changing.

[lineChangingPeriodically](line-changing-periodically.html)

Link copied to clipboard

fun [lineChangingPeriodically](line-changing-periodically.html)(period: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html), block: suspend () -> Component)

Adds a line where the content is changing / updating periodically.

[literalLine](literal-line.html)

Link copied to clipboard

inline fun [literalLine](literal-line.html)(baseText: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)? = null, crossinline builder: [LiteralTextBuilder](../../../silk-core/net.silkmc.silk.core.text/-literal-text-builder/index.html).() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = {})

Adds a simple and static line of text.

[updatingLine](updating-line.html)

Link copied to clipboard

fun [updatingLine](updating-line.html)(period: [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html), updater: suspend () -> Component)

Adds a line where the content is updated periodically.