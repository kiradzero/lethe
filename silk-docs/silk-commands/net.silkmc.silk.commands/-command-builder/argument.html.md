[silk-commands](../../index.html)/[net.silkmc.silk.commands](../index.html)/[CommandBuilder](index.html)/argument

# argument

inline fun <[T](argument.html)> [argument](argument.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), type: ArgumentType<[T](argument.html)>, builder: [SimpleArgumentBuilder](../-simple-argument-builder/index.html)<[Source](index.html), [T](argument.html)> = {}): <Error class: unknown class>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L154))

Adds a new argument to this command. This variant of the argument function allows you to specify the ArgumentType in the classical Brigadier way.

#### Parameters

name

the name of the argument - This will be displayed to the player, if there is enough room for the tooltip.

type

the type of the argument - There are predefined types like `StringArgumentType.string()` or `IdentifierArgumentType.identifier()`. You can also pass a lambda, as ArgumentType is a functional interface. For simple types, consider using the `inline reified` version of this function instead.

---

@[JvmName](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.jvm/-jvm-name/index.html)(name = "argumentWithContextualType")

inline fun <[T](argument.html)> [argument](argument.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), noinline typeProvider: (CommandBuildContext) -> ArgumentType<[T](argument.html)>, builder: [SimpleArgumentBuilder](../-simple-argument-builder/index.html)<[Source](index.html), [T](argument.html)> = {}): <Error class: unknown class>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L173))

Adds a new argument to this command. This variant of the argument function allows you to pass and argument which depends on the CommandBuildContext.

#### Parameters

name

the name of the argument - This will be displayed to the player, if there is enough room for the tooltip.

typeProvider

the provider for the ArgumentType - there are predefined types like `BlockStateArgument.block(context)` and `ItemArgument.item(context)` or you can pass your own

---

@[JvmName](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.jvm/-jvm-name/index.html)(name = "argumentWithCustomParser")

inline fun <[T](argument.html)> [argument](argument.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), crossinline parser: (StringReader) -> [T](argument.html), builder: [SimpleArgumentBuilder](../-simple-argument-builder/index.html)<[Source](index.html), [T](argument.html)> = {}): <Error class: unknown class>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L192))

Adds a new argument to this command. This variant of the argument function you to specifiy the argument parse logic using a Kotlin lambda function ([parser](argument.html)).

#### Parameters

name

the name of the argument - This will be displayed to the player, if there is enough room for the tooltip.

parser

gives you a StringReader, which allows you to parse the input of the user - you should return a value of the given type [T](argument.html), which will be the argument value

---

inline fun <[T](argument.html)> [argument](argument.html)(name: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html), builder: [SimpleArgumentBuilder](../-simple-argument-builder/index.html)<[Source](index.html), [T](argument.html)> = {}): <Error class: unknown class>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L209))

Adds a new argument to this command. The ArgumentType will be resolved using the reified type [T](argument.html). For a list of supported types, have a look at ArgumentTypeUtils.fromReifiedType, as it is the function used by this builder function.

#### Parameters

name

the name of the argument - This will be displayed to the player, if there is enough room for the tooltip.