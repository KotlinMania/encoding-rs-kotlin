// port-lint: tests replacement.rs
package io.github.kotlinmania.encodingrs.replacement

import io.github.kotlinmania.encodingrs.REPLACEMENT
import io.github.kotlinmania.encodingrs.UTF_8
import io.github.kotlinmania.encodingrs.testing.decodeWithoutPadding
import io.github.kotlinmania.encodingrs.testing.encode

internal fun decodeReplacement(bytes: List<UByte>, expect: String) {
    decodeWithoutPadding(REPLACEMENT, bytes, expect)
}

internal fun encodeReplacement(string: String, expect: List<UByte>) {
    encode(REPLACEMENT, string, expect)
}

public class ReplacementAllocInlineTests {
    @kotlin.test.Test
    public fun testReplacementDecode() {
        decodeReplacement("".encodeToByteArray().map { it.toUByte() }, "")
        decodeReplacement("A".encodeToByteArray().map { it.toUByte() }, "�")
        decodeReplacement("AB".encodeToByteArray().map { it.toUByte() }, "�")
    }

    @kotlin.test.Test
    public fun testReplacementEncode() {
        // Empty
        encodeReplacement("", "".encodeToByteArray().map { it.toUByte() })
        check(REPLACEMENT.newEncoder().encoding() == UTF_8)
        encodeReplacement("💩☃", ("💩☃").encodeToByteArray().map { it.toUByte() })
    }
}
