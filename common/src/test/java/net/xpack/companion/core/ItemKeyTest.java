package net.xpack.companion.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ItemKeyTest {
    @Test
    void variante() {
        assertEquals("gregtech:gt.metaitem.01@32700", ItemKey.of("gregtech:gt.metaitem.01", 32700));
        assertEquals("gregtech:gt.metaitem.01", ItemKey.id("gregtech:gt.metaitem.01@32700"));
        assertEquals(32700, ItemKey.damage("gregtech:gt.metaitem.01@32700"));
    }

    @Test
    void sansVarianteLIdentifiantNeChangePas() {
        assertEquals("minecraft:wool", ItemKey.of("minecraft:wool", 0));
        assertEquals("minecraft:wool", ItemKey.of("minecraft:wool", 32767), "« n'importe laquelle »");
        assertEquals("minecraft:wool", ItemKey.of("minecraft:wool", -1));
        assertNull(ItemKey.of(null, 3));
        assertEquals("BuildCraft|Energy:blockOil", ItemKey.id("BuildCraft|Energy:blockOil"));
        assertEquals(0, ItemKey.damage("minecraft:wool"));
        assertEquals("a:b@c", ItemKey.id("a:b@c"));
        assertEquals(0, ItemKey.damage(null));
    }
}
