[silk-core](../index.html)/[net.silkmc.silk.core.task](index.html)/coroutineTask

# coroutineTask

inline fun [coroutineTask](coroutine-task.html)(sync: [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = true, howOften: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html) = 1, period: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html) = 0, delay: [Long](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-long/index.html) = 0, crossinline task: suspend CoroutineScope.(task: [CoroutineTask](-coroutine-task/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): Job([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/task/CoroutineTask.kt#L62))

### Deprecated

Use mcCoroutineTask instead and change the duration parameters type from Long to Duration.

#### Replace with

```
mcCoroutineTask(sync = sync, howOften = howOften, period = period.milliseconds, delay = delay.milliseconds) { task.invoke() }
```

Content copied to clipboard