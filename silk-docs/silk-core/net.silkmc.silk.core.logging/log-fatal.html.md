[silk-core](../index.html)/[net.silkmc.silk.core.logging](index.html)/logFatal

# logFatal

inline fun [logFatal](log-fatal.html)(msg: [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html)?)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/logging/Logging.kt#L34))

### Deprecated

Minecraft now uses slf4j for logging, which does not provide a fatal level.

#### Replace with

```
logError(msg)
```

Content copied to clipboard

Logs a message with the `FATAL` level.