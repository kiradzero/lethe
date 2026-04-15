[silk-core](../index.html)/[net.silkmc.silk.core.task](index.html)/initWithServerSync

# initWithServerSync

inline fun <[T](init-with-server-sync.html)> [initWithServerSync](init-with-server-sync.html)(crossinline block: suspend CoroutineScope.(MinecraftServer) -> [T](init-with-server-sync.html)): <Error class: unknown class>([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/task/LifecycleTasks.kt#L29))

Returns a `Deferred<T>` which will be completed as soon as the server is starting.