[silk-core](../index.html)/[net.silkmc.silk.core.server](index.html)/serverPath

# serverPath

val MinecraftServer.[serverPath](server-path.html): [Path](https://docs.oracle.com/javase/8/docs/api/java/nio/file/Path.html)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/server/ServerExtensions.kt#L43))

### Deprecated

Minecraft now offers a 'serverDirectory' property, use that instead.

#### Replace with

```
import kotlin.io.path.absolute
```

Content copied to clipboard

```
serverDirectory.absolute()
```

Content copied to clipboard

Returns the current run directory of the server as an absolute [Path](https://docs.oracle.com/javase/8/docs/api/java/nio/file/Path.html).