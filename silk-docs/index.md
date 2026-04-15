Silk [sÉªlk](https://www.oxfordlearnersdictionaries.com/media/english/us_pron_ogg/s/sil/silk_/silk__us_1.ogg) is a Minecraft API for [Kotlin](https://kotlinlang.org/) - targetting [Fabric](https://fabricmc.net/), [Quilt](https://quiltmc.org/) and [Paper](https://papermc.io/).

### About

Silk is a bridge between [Minecraft](https://www.minecraft.net/) and common Kotlin language features, libraries, [DSLs](https://en.wikipedia.org/wiki/Domain-specific_language) and more.

The library offers you stable and simple APIs for common tasks in mod development.

### Setup with Gradle

Click on each module below to get started with it and to see how to use it in your build environment.

#### **IMPORTANT** Temporary setup requirement

**See** [**this gist**](https://gist.github.com/jakobkmar/5068aa14e37b859c3246de91cac74347) **to learn how to use Silk 1.9.1 and above.** This is only temporary, due to Silk already making use of context receivers.

### Provide it at runtime

If you use Silk, it must be available at runtime.

You can declare a dependency on the Silk releases on [Modrinth](https://modrinth.com/mod/silk/versions) or [Curseforge](https://www.curseforge.com/minecraft/mc-mods/silk-kt/files).   
 For users manually downloading your mod you should advise them to download Silk alongside your mod.

## All modules:

[silk-commands](silk-commands/index.html)

Link copied to clipboard

A command DSL, built on top of Brigadier - the idea of this DSL is to bring the Kotlin builder style to Brigadier. This DSL does not hide vanilla Brigadier from you.

[silk-core](silk-core/index.html)

Link copied to clipboard

The core module contains simple, stable and lightweight extensions for some Minecraft classes. It does not use any unstable mixins.

[silk-game](silk-game/index.html)

Link copied to clipboard

Several utilities not fitting for the core module. They can be useful for mini-games, challenges and more - most likely on the server-side.

[silk-igui](silk-igui/index.html)

Link copied to clipboard

The Inventory GUI (`igui` in short) provides a high level *server-side* GUI API. You build the GUI using a custom and easy-to-use builder DSL.

[silk-nbt](silk-nbt/index.html)

Link copied to clipboard

Provides [NBT](https://wiki.vg/NBT) serialization and deserialization using kotlinx.serialization. Additionally, this module contains some NBT utilities, like simple conversion extensions.

[silk-network](silk-network/index.html)

Link copied to clipboard

Send any serializable class as a packet - using kotlinx.serialization. Provides utilities for sending and receiving packets.

[silk-persistence](silk-persistence/index.html)

Link copied to clipboard

Allows you to persistently store any (serializable) data on chunks, entities (including players), worlds and more.