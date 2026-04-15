[silk-core](../../index.html)/[net.silkmc.silk.core.event](../index.html)/EntityEvents

# EntityEvents

object [EntityEvents](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/EntityEvents.kt#L9))

Members

## Types

[EntityCheckInvulnerabilityEvent](-entity-check-invulnerability-event/index.html)

Link copied to clipboard

open class [EntityCheckInvulnerabilityEvent](-entity-check-invulnerability-event/index.html)(entity: Entity, val source: DamageSource, val isInvulnerable: [EventScopeProperty](../-event-scope-property/index.html)<[Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)>) : [EntityEvents.EntityEvent](-entity-event/index.html)<Entity>

[EntityDamageEvent](-entity-damage-event/index.html)

Link copied to clipboard

open class [EntityDamageEvent](-entity-damage-event/index.html)(entity: LivingEntity, val amount: [Float](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-float/index.html), val source: DamageSource) : [EntityEvents.EntityEvent](-entity-event/index.html)<LivingEntity>

[EntityEvent](-entity-event/index.html)

Link copied to clipboard

open class [EntityEvent](-entity-event/index.html)<[T](-entity-event/index.html) : Entity>(val entity: [T](-entity-event/index.html))

## Properties

[checkInvulnerability](check-invulnerability.html)

Link copied to clipboard

val [checkInvulnerability](check-invulnerability.html): [Event](../-event/index.html)<[EntityEvents.EntityCheckInvulnerabilityEvent](-entity-check-invulnerability-event/index.html)>

Called when a regular invulnerability check is being performed. This event allows listeners to modify the result of that check.

[damageLivingEntity](damage-living-entity.html)

Link copied to clipboard

val [damageLivingEntity](damage-living-entity.html): [Event](../-event/index.html)<[EntityEvents.EntityDamageEvent](-entity-damage-event/index.html)>

Called when a LivingEntity is being hurt. When this event occurs, at least one invulnerability check has already passed.