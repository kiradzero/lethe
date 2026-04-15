[silk-core](../index.html)/[net.silkmc.silk.core.task](index.html)/infiniteMcCoroutineTask

# infiniteMcCoroutineTask

inline fun [infiniteMcCoroutineTask](infinite-mc-coroutine-task.html)(sync: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, client: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = false, scope: CoroutineScope = if (sync) { if (client) mcClientCoroutineScope else mcCoroutineScope } else silkCoroutineScope, period: [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html) = 1.ticks, delay: [Duration](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.time/-duration/index.html) = Duration.ZERO, crossinline task: suspend CoroutineScope.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): Job([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/task/CoroutineTask.kt#L96))

Allows you to use coroutines for infinitely repeating tasks.

#### Return

the Job for this task, which is cancellable

#### Parameters

sync

if true, the coroutine will be executed by the Minecraft main thread

client

if true, a dispatcher for syncing with the client main thread will be used

period

the duration between each "round" of execution

delay

the delay before the first execution begins

task

the task which should be executed