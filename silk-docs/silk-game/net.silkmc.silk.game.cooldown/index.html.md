[silk-game](../index.html)/net.silkmc.silk.game.cooldown

# Package-level declarations

Functions for handling cooldown for actions performed on or by entities, including players

## Cooldown management

### Create a cooldown "key"

Each *type* of cooldown can be represented by a new instance of net.silkmc.silk.game.Cooldown.

```
val myCooldown = Cooldown()
```

Content copied to clipboard

You can also pass an net.minecraft.util.Identifier to the `Cooldown` constructor.

#### Specify a default cooldown length

Optionally, you can specify a default cooldown length, because the `defaultLength` has a default value of `50L` which you probably don't want. This step is irrelevant for you, if you are specifying the length of the cooldown explicitly each time.

```
val myCooldown = Cooldown(defaultLength = 1000L)
```

Content copied to clipboard

The time unit is `ms`.

### Cooldown actions

#### hasCooldown

You can check whether a player has a cooldown or not using the [hasCooldown](-cooldown/has-cooldown.html) function.

```
if (myCooldown.hasCooldown(entity).not()) {  
    // no cooldown  
}
```

Content copied to clipboard

#### applyCooldown

You can apply a cooldown instance using the [applyCooldown](-cooldown/apply-cooldown.html) function.

```
myCooldown.applyCooldown(entity, delay = 2000L)  
  
// the following will be true now  
myCooldown.hasCooldown(entity)
```

Content copied to clipboard

Note: This function also takes a `delay` parameter, but that one is not required.

#### withCooldown

Often you want to execute some code if the player or entity does not have an active cooldown, and then apply the cooldown. This can be done in a short form using the [withCooldown](-cooldown/with-cooldown.html) function.

```
myCooldown.withCooldown(entity, delay = 2000L) {  
    // this will be executed at a maximum of 1 time per 2 seconds  
    logInfo("hey")  
}
```

Content copied to clipboard

Types

## Types

[Cooldown](-cooldown/index.html)

Link copied to clipboard

class [Cooldown](-cooldown/index.html)

A key used by all cooldown functions in net.silkmc.silk.game.cooldown for storing cooldowns.#