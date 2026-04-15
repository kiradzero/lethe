[silk-core](../index.html)/net.silkmc.silk.core.task

# Package-level declarations

Coroutine utilities (for example a Minecraft main thread dispatcher) and coroutine task functions

TypesFunctionsProperties

## Types

[CoroutineTask](-coroutine-task/index.html)

Link copied to clipboard

class [CoroutineTask](-coroutine-task/index.html)(howOften: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html))

## Properties

[fabrikCoroutineScope](fabrik-coroutine-scope.html)

Link copied to clipboard

val [fabrikCoroutineScope](fabrik-coroutine-scope.html): <Error class: unknown class>

[mcClientCoroutineDispatcher](mc-client-coroutine-dispatcher.html)

Link copied to clipboard

lateinit var [mcClientCoroutineDispatcher](mc-client-coroutine-dispatcher.html): CoroutineDispatcher

A CoroutineDispatcher which executes code synchronously to the net.minecraft.client.MinecraftClient main game thread.

[mcClientCoroutineScope](mc-client-coroutine-scope.html)

Link copied to clipboard

lateinit var [mcClientCoroutineScope](mc-client-coroutine-scope.html): CoroutineScope

A CoroutineScope using the current net.minecraft.client.MinecraftClient as the CoroutineDispatcher.

[mcCoroutineDispatcher](mc-coroutine-dispatcher.html)

Link copied to clipboard

lateinit var [mcCoroutineDispatcher](mc-coroutine-dispatcher.html): CoroutineDispatcher

A CoroutineDispatcher which executes code synchronously to the net.minecraft.server.MinecraftServer main server thread.

[mcCoroutineScope](mc-coroutine-scope.html)

Link copied to clipboard

lateinit var [mcCoroutineScope](mc-coroutine-scope.html): CoroutineScope

A CoroutineScope using the current net.minecraft.server.MinecraftServer as the CoroutineDispatcher.

[silkCoroutineScope](silk-coroutine-scope.html)

Link copied to clipboard

val [silkCoroutineScope](silk-coroutine-scope.html): <Error class: unknown class>

A CoroutineScope using the "Default" dispatcher of kotlinx.coroutines.

## Functions

[coroutineTask](coroutine-task.html)

Link copied to clipboard

inline fun [coroutineTask](coroutine-task.html)(sync: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, howOften: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html) = 1, period: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html) = 0, delay: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html) = 0, crossinline task: suspend CoroutineScope.(task: [CoroutineTask](-coroutine-task/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): Job

[infiniteMcCoroutineTask](infinite-mc-coroutine-task.html)

Link copied to clipboard

inline fun [infiniteMcCoroutineTask](infinite-mc-coroutine-task.html)(sync: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, client: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = false, scope: CoroutineScope = if (sync) { if (client) mcClientCoroutineScope else mcCoroutineScope } else silkCoroutineScope, period: [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html) = 1.ticks, delay: [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html) = Duration.ZERO, crossinline task: suspend CoroutineScope.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): Job

Allows you to use coroutines for infinitely repeating tasks.

[initWithServerAsync](init-with-server-async.html)

Link copied to clipboard

inline fun <[T](init-with-server-async.html)> [initWithServerAsync](init-with-server-async.html)(crossinline block: suspend CoroutineScope.(MinecraftServer) -> [T](init-with-server-async.html)): <Error class: unknown class>

Returns a `Deferred<T>` which will be completed as soon as the server is starting.

[initWithServerSync](init-with-server-sync.html)

Link copied to clipboard

inline fun <[T](init-with-server-sync.html)> [initWithServerSync](init-with-server-sync.html)(crossinline block: suspend CoroutineScope.(MinecraftServer) -> [T](init-with-server-sync.html)): <Error class: unknown class>

Returns a `Deferred<T>` which will be completed as soon as the server is starting.

[mcClientSyncLaunch](mc-client-sync-launch.html)

Link copied to clipboard

fun CoroutineScope.[mcClientSyncLaunch](mc-client-sync-launch.html)(block: suspend CoroutineScope.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>

Does the same as launch, but the dispatcher defaults to [mcClientCoroutineDispatcher](mc-client-coroutine-dispatcher.html).

[mcCoroutineTask](mc-coroutine-task.html)

Link copied to clipboard

inline fun [mcCoroutineTask](mc-coroutine-task.html)(sync: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, client: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = false, scope: CoroutineScope = if (sync) { if (client) mcClientCoroutineScope else mcCoroutineScope } else silkCoroutineScope, howOften: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html) = 1, period: [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html) = 1.ticks, delay: [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html) = Duration.ZERO, crossinline task: suspend CoroutineScope.(task: [CoroutineTask](-coroutine-task/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): Job

Allows you to use coroutines for tasks, both repeating and non-repeating.

[mcSyncLaunch](mc-sync-launch.html)

Link copied to clipboard

fun CoroutineScope.[mcSyncLaunch](mc-sync-launch.html)(block: suspend CoroutineScope.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>

Does the same as launch, but the dispatcher defaults to [mcCoroutineDispatcher](mc-coroutine-dispatcher.html).