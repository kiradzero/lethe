[silk-commands](../../index.html)/[net.silkmc.silk.commands](../index.html)/CommandBuilder

# CommandBuilder

abstract class [CommandBuilder](index.html)<[Source](index.html) : SharedSuggestionProvider, [Builder](index.html) : ArgumentBuilder<[Source](index.html), [Builder](index.html)>, [Node](index.html) : CommandNode<[Source](index.html)>>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L51))

#### Inheritors

[LiteralCommandBuilder](../-literal-command-builder/index.html)

[ArgumentCommandBuilder](../-argument-command-builder/index.html)

Members

## Constructors

[CommandBuilder](-command-builder.html)

Link copied to clipboard

constructor()

## Functions

[argument](argument.html)

Link copied to clipboard

inline fun <[T](argument.html)> [argument](argument.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), builder: [SimpleArgumentBuilder](../-simple-argument-builder/index.html)<[Source](index.html), [T](argument.html)> = {}): <Error class: unknown class>

Adds a new argument to this command. The ArgumentType will be resolved using the reified type [T](argument.html). For a list of supported types, have a look at ArgumentTypeUtils.fromReifiedType, as it is the function used by this builder function.

inline fun <[T](argument.html)> [argument](argument.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), type: ArgumentType<[T](argument.html)>, builder: [SimpleArgumentBuilder](../-simple-argument-builder/index.html)<[Source](index.html), [T](argument.html)> = {}): <Error class: unknown class>

Adds a new argument to this command. This variant of the argument function allows you to specify the ArgumentType in the classical Brigadier way.

@[JvmName](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.jvm/-jvm-name/index.html)(name = "argumentWithCustomParser")

inline fun <[T](argument.html)> [argument](argument.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), crossinline parser: (StringReader) -> [T](argument.html), builder: [SimpleArgumentBuilder](../-simple-argument-builder/index.html)<[Source](index.html), [T](argument.html)> = {}): <Error class: unknown class>

Adds a new argument to this command. This variant of the argument function you to specifiy the argument parse logic using a Kotlin lambda function ([parser](argument.html)).

@[JvmName](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.jvm/-jvm-name/index.html)(name = "argumentWithContextualType")

inline fun <[T](argument.html)> [argument](argument.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), noinline typeProvider: (CommandBuildContext) -> ArgumentType<[T](argument.html)>, builder: [SimpleArgumentBuilder](../-simple-argument-builder/index.html)<[Source](index.html), [T](argument.html)> = {}): <Error class: unknown class>

Adds a new argument to this command. This variant of the argument function allows you to pass and argument which depends on the CommandBuildContext.

[brigadier](brigadier.html)

Link copied to clipboard

fun [brigadier](brigadier.html)(block: [Builder](index.html).(context: CommandBuildContext) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>

This function allows you to access the regular Brigadier builder. The type of `this` in its context will equal the type of [Builder](index.html).

[literal](literal.html)

Link copied to clipboard

inline fun [literal](literal.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), builder: [LiteralCommandBuilder](../-literal-command-builder/index.html)<[Source](index.html)>.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = {}): <Error class: unknown class>

Adds a new subcommand / literal to this command.

[requires](requires.html)

Link copied to clipboard

fun [requires](requires.html)(predicate: (source: [Source](index.html)) -> [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)): <Error class: unknown class>

Specifies that the given predicate must return true for the [Source](index.html) in order for it to be able to execute this part of the command tree. Use this function on the root command node to secure the whole command.

[requiresPermissionLevel](requires-permission-level.html)

Link copied to clipboard

fun [requiresPermissionLevel](requires-permission-level.html)(level: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): <Error class: unknown class>

Specifies that the given permission [level](requires-permission-level.html) is required to execute this part of the command tree. A shortcut delegating to [requires](requires.html).

fun [requiresPermissionLevel](requires-permission-level.html)(level: PermissionLevel): <Error class: unknown class>

Specifies that the PermissionLevel given as [level](requires-permission-level.html) is required to execute this part of the command tree. A shortcut delegating to [requires](requires.html).

[runs](runs.html)

Link copied to clipboard

infix inline fun [runs](runs.html)(crossinline block: CommandContext<[Source](index.html)>.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>

Adds execution logic to this command. The place where this function is called matters, as this defines for which path in the command tree this executor should be called.

[runsAsync](runs-async.html)

Link copied to clipboard

infix inline fun [runsAsync](runs-async.html)(crossinline block: suspend CommandContext<[Source](index.html)>.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>

Does the same as [runs](runs.html) (see its docs for more information), but launches the command logic in an async coroutine.

[simpleExecutes](simple-executes.html)

Link copied to clipboard

infix inline fun [simpleExecutes](simple-executes.html)(crossinline executor: CommandContext<[Source](index.html)>.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>

Adds custom execution logic to this command. **DEPRECATED** Use [runs](runs.html) instead.

[toBrigadier](to-brigadier.html)

Link copied to clipboard

open fun [toBrigadier](to-brigadier.html)(context: CommandBuildContext): [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[Node](index.html)>

Converts this Kotlin command builder abstraction to an ArgumentBuilder of Brigadier.