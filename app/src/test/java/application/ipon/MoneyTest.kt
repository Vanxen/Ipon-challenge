package application.ipon

import application.ipon.utils.*
import org.junit.Assert.*
import org.junit.Test

class MoneyTest {
    @Test fun parses() { assertEquals(525050L, toCents("5,250.50")); assertNull(toCents("-1")); assertNull(toCents("0")) }
    @Test fun counts() { assertEquals(2, streak(setOf(8L, 9L), 10L)) }
}
