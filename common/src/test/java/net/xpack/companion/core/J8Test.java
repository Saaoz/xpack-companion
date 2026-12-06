package net.xpack.companion.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Les équivalents Java 8 de {@link J8} donnent le même résultat que l'API Java 11+ qu'ils remplacent (tests en Java 21). */
class J8Test {
    @Test
    void stripCommeStringStrip() {
        for (String s : Arrays.asList("", " ", "  xpack  ", "\t/xpack settings\n", " xpack ", " xpack ",
                "x", " \u0000x\u0000 ", "　", "a b", "😀 x 😀")) {
            assertEquals(s.strip(), J8.strip(s), () -> "« " + s + " »");
        }
    }

    @Test
    void toListCommeStreamToList() {
        List<String> list = J8.toList(Stream.of("a", null, "b"));
        assertEquals(Stream.of("a", null, "b").toList(), list);
        assertThrows(UnsupportedOperationException.class, () -> list.add("c"));
    }

    @Test
    void hexCommeHexFormat() {
        byte[] bytes = {0, 1, 15, 16, (byte) 0x7F, (byte) 0x80, (byte) 0xFF};
        assertEquals(java.util.HexFormat.of().formatHex(bytes), J8.hex(bytes));
    }
}
