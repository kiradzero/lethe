package com.dzero.lethe.spell.runtime

import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.LivingEntity

data class SpellContext(
    val caster: LivingEntity,
    val level: ServerLevel,
)
