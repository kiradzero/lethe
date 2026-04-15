[silk-commands](../../index.html)/[net.silkmc.silk.commands.event](../index.html)/CommandEvents

# CommandEvents

object [CommandEvents](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/event/CommandEvents.kt#L19))

Members

## Types

[RegisterClientEvent](-register-client-event/index.html)

Link copied to clipboard

class [RegisterClientEvent](-register-client-event/index.html)(val dispatcher: CommandDispatcher<[ClientCommandSourceStack](../../net.silkmc.silk.commands/-client-command-source-stack/index.html)>, val context: CommandBuildContext)

[RegisterEvent](-register-event/index.html)

Link copied to clipboard

class [RegisterEvent](-register-event/index.html)(val dispatcher: CommandDispatcher<CommandSourceStack>, val context: CommandBuildContext, val selection: Commands.CommandSelection)

## Properties

[register](register.html)

Link copied to clipboard

val [register](register.html): [Event](../../../silk-core/net.silkmc.silk.core.event/-event/index.html)<[CommandEvents.RegisterEvent](-register-event/index.html)>

Called when server commands are registered.

[registerClient](register-client.html)

Link copied to clipboard

val [registerClient](register-client.html): [Event](../../../silk-core/net.silkmc.silk.core.event/-event/index.html)<[CommandEvents.RegisterClientEvent](-register-client-event/index.html)>

Called when client commands are registered.