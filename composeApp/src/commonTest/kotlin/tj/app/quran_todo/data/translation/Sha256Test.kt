package tj.app.quran_todo.data.translation

import kotlin.test.Test
import kotlin.test.assertEquals

/** The vectors of FIPS 180-4 / NIST, plus the edges of the padding (55, 56, 63, 64 bytes). */
class Sha256Test {
    private fun sum(text: String) = Sha256.hex(text.encodeToByteArray())

    @Test
    fun theStandardVectors() {
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", sum(""))
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", sum("abc"))
        assertEquals(
            "248d6a61d20638b8e5c026930c3e6039a33ce45964ff2167f6ecedd419db06c1",
            sum("abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq"),
        )
        assertEquals("cdc76e5c9914fb9281a1c7e284d73e67f1809a48a497200e046d39ccc7112cd0", sum("a".repeat(1_000_000)))
    }

    @Test
    fun thePaddingEdges() {
        assertEquals("9f4390f8d30c2dd92ec9f095b65e2b9ae9b0a925a5258e241c9f1e910f734318", sum("a".repeat(55)))
        assertEquals("b35439a4ac6f0948b6d6f9e3c6af0f5f590ce20f1bde7090ef7970686ec6738a", sum("a".repeat(56)))
        assertEquals("7d3e74a05d7db15bce4ad9ec0658ea98e3f06eeecf16b4c6fff2da457ddc2f34", sum("a".repeat(63)))
        assertEquals("ffe054fe7ae0cb6dc65c3af9b61d5209f439851db43d0ba5997337df154668eb", sum("a".repeat(64)))
    }
}
