# silk-persistence

Allows you to persistently store any (serializable) data on chunks, entities (including players), worlds and more.

If the component is currently loaded, the data is kept in memory as well for faster access.

### Dependency

```
modImplementation("net.silkmc:silk-persistence:1.11.5")
```

Content copied to clipboard

## Define a compound key

A compound key is required to write and write values to a persistent compound. These read and write operations can then happen type-safe thanks to the compound key.

Such a key can be created in the following way:

```
val personKey = compoundKey<Person>(identifier)
```

Content copied to clipboard

Note: `Person` must be serializable here

### Other compound key types

There are other compound key types:

- [nbtElementCompoundKey](net.silkmc.silk.persistence/nbt-element-compound-key.html) for storing NbtElements, as they don't have to (and cannot) be serialized
- [customCompoundKey](net.silkmc.silk.persistence/custom-compound-key.html) for defining custom serialization logic (object to net.minecraft.nbt.NbtElement), for example if the class you are storing is not serializable, or if it is significantly faster than the built-in NBT serialization of silk-nbt

## Retrieve a persistent compound

A compound can be retrieved from any compound provider, currently these are net.minecraft.world.chunk.Chunk, net.minecraft.entity.Entity and net.minecraft.world.World.

For easy access, use the `provider.persistentCompound` extension value:

```
chunk.persistentCompound  
entity.persistentCompound  
world.persistentCompound
```

Content copied to clipboard

## Use a persistent compound

### Thread safety

Currently, persistent compounds are not thread safe, you should only modify them on the main game / server thread.

### Write operations

You can write to a compound using the index operator.

```
with(chunk.persistentCompound) {  
    it[personKey] = Person("John", 32, "France")  
}
```

Content copied to clipboard

### Read operations

You can read from a compound using the index operator.

```
with(chunk.persistentCompound) {  
    val person = it[personKey]  
    // and then do something with it  
    log.info(person.toString())  
}
```

Content copied to clipboard

### More functions

Compounds offer more functions for more specific operations, see [PersistentCompound](net.silkmc.silk.persistence/-persistent-compound/index.html) for a list of these functions.

## Packages

[net.silkmc.silk.persistence](net.silkmc.silk.persistence/index.html)

Link copied to clipboard

jvm

Contains compound key creation and access to persistent compounds