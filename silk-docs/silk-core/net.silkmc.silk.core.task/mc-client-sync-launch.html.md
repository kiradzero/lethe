[silk-core](../index.html)/[net.silkmc.silk.core.task](index.html)/mcClientSyncLaunch

# mcClientSyncLaunch

fun CoroutineScope.[mcClientSyncLaunch](mc-client-sync-launch.html)(block: suspend CoroutineScope.() -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)): <Error class: unknown class>([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/task/MinecraftClientSync.kt#L35))

Does the same as launch, but the dispatcher defaults to [mcClientCoroutineDispatcher](mc-client-coroutine-dispatcher.html).

This way, you can execute code synchronously (to the MinecraftServer main thread) very easily.

```
coroutineScope {  
    mcClientSyncLaunch {  
        // suspending and sync now  
    }  
}
```

Content copied to clipboard