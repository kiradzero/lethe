[silk-core](../index.html)/[net.silkmc.silk.core.task](index.html)/initWithServerAsync

# initWithServerAsync

inline fun <[T](init-with-server-async.html)> [initWithServerAsync](init-with-server-async.html)(crossinline block: suspend CoroutineScope.(MinecraftServer) -> [T](init-with-server-async.html)): <Error class: unknown class>([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/task/LifecycleTasks.kt#L41))

Returns a `Deferred<T>` which will be completed as soon as the server is starting.