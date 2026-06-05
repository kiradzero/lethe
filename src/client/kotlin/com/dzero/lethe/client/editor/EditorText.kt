package com.dzero.lethe.client.editor

/** A glyph id without its namespace, for editor labels ("lethe:fireball" -> "fireball"). */
fun shortId(id: String): String = id.substringAfter(':')
