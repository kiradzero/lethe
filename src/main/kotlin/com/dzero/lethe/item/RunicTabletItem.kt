package com.dzero.lethe.item

import net.minecraft.world.item.Item

/**
 * The Runic Tablet — an item that records a single sigil **subtree** for reuse. The subtree is written
 * to the held tablet by casting `write_runic_tablet`, and read back into a new spell by the editor's
 * `read_runic_tablet` glyph. It is a plain data carrier (the recorded subtree rides a data component);
 * there is no tablet UI. See docs/user-glyphs.md.
 */
class RunicTabletItem(properties: Properties) : Item(properties)
