[silk-core](../../index.html)/[net.silkmc.silk.core.event](../index.html)/[EntityEvents](index.html)/damageLivingEntity

# damageLivingEntity

val [damageLivingEntity](damage-living-entity.html): [Event](../-event/index.html)<[EntityEvents.EntityDamageEvent](-entity-damage-event/index.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/EntityEvents.kt#L26))

Called when a LivingEntity is being hurt. When this event occurs, at least one invulnerability check has already passed.

This event is (currently) not cancellable, but you can use the [checkInvulnerability](check-invulnerability.html) event for controlling who can be hurt.