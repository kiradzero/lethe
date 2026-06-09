package com.dzero.lethe.client.editor

/**
 * Context when [SpellEditorScreen] is opened from the book (S4) rather than the debug **G** editor
 * (which passes null). Carries the target library entry: [spellId] null = a new spell (server mints
 * an id on save), [payload] null = start empty. [initialName] prefills the editor's name field.
 */
data class BookEditContext(val spellId: String?, val initialName: String, val payload: String?)
