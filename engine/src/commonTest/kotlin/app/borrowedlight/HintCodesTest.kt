package app.borrowedlight

import app.borrowedlight.codes.HintCodes
import app.borrowedlight.codes.Sha256
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HintCodesTest {
    @Test
    fun sha256MatchesKnownVectors() {
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", Sha256.hex(""))
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Sha256.hex("abc"))
        assertEquals(
            "248d6a61d20638b8e5c026930c3e6039a33ce45964ff2167f6ecedd419db06c1",
            Sha256.hex("abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq"),
        )
        // Crosses a block boundary with the padding.
        assertEquals(
            "cdc76e5c9914fb9281a1c7e284d73e67f1809a48a497200e046d39ccc7112cd0",
            Sha256.hex("a".repeat(1_000_000)),
        )
    }

    @Test
    fun rejectsWrongCodes() {
        assertNull(HintCodes.check(""))
        assertNull(HintCodes.check("ABCDEFGHJ"))
        assertNull(HintCodes.check("1234567890"))
    }

    @Test
    fun normalizesInput() {
        assertEquals("AB12CD34E", HintCodes.normalize(" ab12-cd34 e "))
    }
}
