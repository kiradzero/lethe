[silk-commands](../../index.html)/[net.silkmc.silk.commands](../index.html)/[CommandBuilder](index.html)/requiresPermissionLevel

# requiresPermissionLevel

fun [requiresPermissionLevel](requires-permission-level.html)(level: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): <Error class: unknown class>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L231))

Specifies that the given permission [level](requires-permission-level.html) is required to execute this part of the command tree. A shortcut delegating to [requires](requires.html).

---

fun [requiresPermissionLevel](requires-permission-level.html)(level: PermissionLevel): <Error class: unknown class>([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/CommandBuilder.kt#L241))

Specifies that the PermissionLevel given as [level](requires-permission-level.html) is required to execute this part of the command tree. A shortcut delegating to [requires](requires.html).