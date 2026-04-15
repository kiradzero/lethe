[silk-commands](../../index.html)/[net.silkmc.silk.commands](../index.html)/ArgumentCommandBuilder

# ArgumentCommandBuilder

class [ArgumentCommandBuilder](index.html)<[Source](index.html) : SharedSuggestionProvider, [T](index.html)>(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), typeProvider: (CommandBuildContext) -> ArgumentType<[T](index.html)>) : [CommandBuilder](../-command-builder/index.html)<[Source](index.html), RequiredArgumentBuilder<[Source](index.html), [T](index.html)>, ArgumentCommandNode<[Source](index.html), [T](index.html)>> ([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L328))

Members

## Constructors

[ArgumentCommandBuilder](-argument-command-builder.html)

Link copied to clipboard

constructor(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), typeProvider: (CommandBuildContext) -> ArgumentType<[T](index.html)>)

## Functions

[argument](../-command-builder/argument.html)

Link copied to clipboard

inline fun <[T](../-command-builder/argument.html)> [argument](../-command-builder/argument.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), builder: [SimpleArgumentBuilder](../-simple-argument-builder/index.html)<[Source](index.html), [T](../-command-builder/argument.html)> = {}): <Error class: unknown class>

Adds a new argument to this command. The ArgumentType will be resolved using the reified type [T](../-command-builder/argument.html). For a list of supported types, have a look at ArgumentTypeUtils.fromReifiedType, as it is the function used by this builder function.

inline fun <[T](../-command-builder/argument.html)> [argument](../-command-builder/argument.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), type: ArgumentType<[T](../-command-builder/argument.html)>, builder: [SimpleArgumentBuilder](../-simple-argument-builder/index.html)<[Source](index.html), [T](../-command-builder/argument.html)> = {}): <Error class: unknown class>

Adds a new argument to this command. This variant of the argument function allows you to specify the ArgumentType in the classical Brigadier way.

@[JvmName](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.jvm/-jvm-name/index.html)(name = "argumentWithCustomParser")

inline fun <[T](../-command-builder/argument.html)> [argument](../-command-builder/argument.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), crossinline parser: (StringReader) -> [T](../-command-builder/argument.html), builder: [SimpleArgumentBuilder](../-simple-argument-builder/index.html)<[Source](index.html), [T](../-command-builder/argument.html)> = {}): <Error class: unknown class>

Adds a new argument to this command. This variant of the argument function you to specifiy the argument parse logic using a Kotlin lambda function ([parser](../-command-builder/argument.html)).

@[JvmName](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.jvm/-jvm-name/index.html)(name = "argumentWithContextualType")

inline fun <[T](../-command-builder/argument.html)> [argument](../-command-builder/argument.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), noinline typeProvider: (CommandBuildContext) -> ArgumentType<[T](../-command-builder/argument.html)>, builder: [SimpleArgumentBuilder](../-simple-argument-builder/index.html)<[Source](index.html), [T](../-command-builder/argument.html)> = {}): <Error class: unknown class>

Adds a new argument to this command. This variant of the argument function allows you to pass and argument which depends on the CommandBuildContext.

[brigadier](index.html#-2011478857%2FFunctions%2F-179987238)

Link copied to clipboard

fun [brigadier](index.html#-2011478857%2FFunctions%2F-179987238)(block: RequiredArgumentBuilder<[Source](index.html), [T](index.html)>.(context: CommandBuildContext) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>

This function allows you to access the regular Brigadier builder. The type of `this` in its context will equal the type of [Builder](../-command-builder/index.html).

[literal](../-command-builder/literal.html)

Link copied to clipboard

inline fun [literal](../-command-builder/literal.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), builder: [LiteralCommandBuilder](../-literal-command-builder/index.html)<[Source](index.html)>.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html) = {}): <Error class: unknown class>

Adds a new subcommand / literal to this command.

[requires](../-command-builder/requires.html)

Link copied to clipboard

fun [requires](../-command-builder/requires.html)(predicate: (source: [Source](index.html)) -> [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)): <Error class: unknown class>

Specifies that the given predicate must return true for the [Source](../-command-builder/index.html) in order for it to be able to execute this part of the command tree. Use this function on the root command node to secure the whole command.

[requiresPermissionLevel](../-command-builder/requires-permission-level.html)

Link copied to clipboard

fun [requiresPermissionLevel](../-command-builder/requires-permission-level.html)(level: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): <Error class: unknown class>

Specifies that the given permission [level](../-command-builder/requires-permission-level.html) is required to execute this part of the command tree. A shortcut delegating to [requires](../-command-builder/requires.html).

fun [requiresPermissionLevel](../-command-builder/requires-permission-level.html)(level: PermissionLevel): <Error class: unknown class>

Specifies that the PermissionLevel given as [level](../-command-builder/requires-permission-level.html) is required to execute this part of the command tree. A shortcut delegating to [requires](../-command-builder/requires.html).

[runs](../-command-builder/runs.html)

Link copied to clipboard

infix inline fun [runs](../-command-builder/runs.html)(crossinline block: CommandContext<[Source](index.html)>.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>

Adds execution logic to this command. The place where this function is called matters, as this defines for which path in the command tree this executor should be called.

[runsAsync](../-command-builder/runs-async.html)

Link copied to clipboard

infix inline fun [runsAsync](../-command-builder/runs-async.html)(crossinline block: suspend CommandContext<[Source](index.html)>.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>

Does the same as [runs](../-command-builder/runs.html) (see its docs for more information), but launches the command logic in an async coroutine.

[simpleExecutes](../-command-builder/simple-executes.html)

Link copied to clipboard

infix inline fun [simpleExecutes](../-command-builder/simple-executes.html)(crossinline executor: CommandContext<[Source](index.html)>.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>

Adds custom execution logic to this command. **DEPRECATED** Use [runs](../-command-builder/runs.html) instead.

[simpleSuggests](simple-suggests.html)

Link copied to clipboard

fun [simpleSuggests](simple-suggests.html)(coroutineScope: CoroutineScope = silkCoroutineScope, suggestionBuilder: suspend (CommandContext<[Source](index.html)>) -> [Iterable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-iterable/index.html)<[Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)?>?): [ArgumentCommandBuilder](index.html)<[Source](index.html), [T](index.html)>

Adds custom suspending suggestion logic for an argument.

[suggestList](suggest-list.html)

Link copied to clipboard

inline fun [suggestList](suggest-list.html)(crossinline suggestionsBuilder: (CommandContext<[Source](index.html)>) -> [Iterable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-iterable/index.html)<[Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)?>?): [ArgumentCommandBuilder](index.html)<[Source](index.html), [T](index.html)>

Suggest the entries of the iterable which is the result of the [suggestionsBuilder](suggest-list.html).

[suggestListSuspending](suggest-list-suspending.html)

Link copied to clipboard

inline fun [suggestListSuspending](suggest-list-suspending.html)(coroutineScope: CoroutineScope = silkCoroutineScope, crossinline suggestionsBuilder: suspend (CommandContext<[Source](index.html)>) -> [Iterable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-iterable/index.html)<[Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)?>?): [ArgumentCommandBuilder](index.html)<[Source](index.html), [T](index.html)>

Suggest the entries of the iterable which is the result of the [suggestionsBuilder](suggest-list-suspending.html).

[suggestListWithTooltips](suggest-list-with-tooltips.html)

Link copied to clipboard

inline fun [suggestListWithTooltips](suggest-list-with-tooltips.html)(crossinline suggestionsBuilder: (CommandContext<[Source](index.html)>) -> [Iterable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-iterable/index.html)<[Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html)<[Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)?, Message>?>?): [ArgumentCommandBuilder](index.html)<[Source](index.html), [T](index.html)>

Suggest the entries of the iterable which is the result of the [suggestionsBuilder](suggest-list-with-tooltips.html). Additionaly, a separate tooltip associated with each suggestion will be shown as well.

[suggestListWithTooltipsSuspending](suggest-list-with-tooltips-suspending.html)

Link copied to clipboard

inline fun [suggestListWithTooltipsSuspending](suggest-list-with-tooltips-suspending.html)(coroutineScope: CoroutineScope = silkCoroutineScope, crossinline suggestionsBuilder: (CommandContext<[Source](index.html)>) -> [Iterable](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-iterable/index.html)<[Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html)<[Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)?, Message>?>?): [ArgumentCommandBuilder](index.html)<[Source](index.html), [T](index.html)>

Suggest the entries of the iterable which is the result of the [suggestionsBuilder](suggest-list-with-tooltips-suspending.html). Additionaly, a separate tooltip associated with each suggestion will be shown as well.

[suggestSingle](suggest-single.html)

Link copied to clipboard

inline fun [suggestSingle](suggest-single.html)(crossinline suggestionBuilder: (CommandContext<[Source](index.html)>) -> [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)?): [ArgumentCommandBuilder](index.html)<[Source](index.html), [T](index.html)>

Suggest the value which is the result of the [suggestionBuilder](suggest-single.html).

[suggestSingleSuspending](suggest-single-suspending.html)

Link copied to clipboard

inline fun [suggestSingleSuspending](suggest-single-suspending.html)(coroutineScope: CoroutineScope = silkCoroutineScope, crossinline suggestionBuilder: suspend (CommandContext<[Source](index.html)>) -> [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)?): [ArgumentCommandBuilder](index.html)<[Source](index.html), [T](index.html)>

Suggest the value which is the result of the [suggestionBuilder](suggest-single-suspending.html).

[suggestSingleWithTooltip](suggest-single-with-tooltip.html)

Link copied to clipboard

inline fun [suggestSingleWithTooltip](suggest-single-with-tooltip.html)(crossinline suggestionBuilder: (CommandContext<[Source](index.html)>) -> [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html)<[Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html), Message>?): [ArgumentCommandBuilder](index.html)<[Source](index.html), [T](index.html)>

Suggest the value which is the result of the [suggestionBuilder](suggest-single-with-tooltip.html). Additionaly, a separate tooltip associated with the suggestion will be shown as well.

[suggestSingleWithTooltipSuspending](suggest-single-with-tooltip-suspending.html)

Link copied to clipboard

inline fun [suggestSingleWithTooltipSuspending](suggest-single-with-tooltip-suspending.html)(coroutineScope: CoroutineScope = silkCoroutineScope, crossinline suggestionBuilder: suspend (CommandContext<[Source](index.html)>) -> [Pair](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-pair/index.html)<[Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)?, Message>?): [ArgumentCommandBuilder](index.html)<[Source](index.html), [T](index.html)>

Suggest the value which is the result of the [suggestionBuilder](suggest-single-with-tooltip-suspending.html). Additionaly, a separate tooltip associated with the suggestion will be shown as well.

[toBrigadier](../-command-builder/to-brigadier.html)

Link copied to clipboard

open fun [toBrigadier](../-command-builder/to-brigadier.html)(context: CommandBuildContext): [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<ArgumentCommandNode<[Source](index.html), [T](index.html)>>

Converts this Kotlin command builder abstraction to an ArgumentBuilder of Brigadier.