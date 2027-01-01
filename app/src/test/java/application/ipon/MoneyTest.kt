package application.ipon

import application.ipon.utils.*
import org.junit.Assert.*
import org.junit.Test

class MoneyTest {
    @Test fun parses() { assertEquals(525050L, toCents("5,250.50")); assertNull(toCents("-1")); assertNull(toCents("0")) }
    @Test fun counts() { assertEquals(2, streak(setOf(8L, 9L), 10L)) }
    @Test fun edits() { assertTrue(balanceOk(500, 500, 100)); assertFalse(balanceOk(100, 500, 100)); assertEquals("12.50", plain(1250)) }
}
