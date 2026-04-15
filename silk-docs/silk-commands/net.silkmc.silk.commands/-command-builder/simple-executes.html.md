[silk-commands](../../index.html)/[net.silkmc.silk.commands](../index.html)/[CommandBuilder](index.html)/simpleExecutes

# simpleExecutes

infix inline fun [simpleExecutes](simple-executes.html)(crossinline executor: CommandContext<[Source](index.html)>.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L121))

### Deprecated (with error)

The name 'simpleExecutes' has been superseded by 'runs'.

#### Replace with

```
runs { executor.invoke() }
```

Content copied to clipboard

Adds custom execution logic to this command. **DEPRECATED** Use [runs](runs.html) instead.