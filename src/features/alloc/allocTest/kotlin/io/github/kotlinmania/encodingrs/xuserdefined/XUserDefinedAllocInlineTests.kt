// port-lint: tests x_user_defined.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.encodingrs.xuserdefined

import io.github.kotlinmania.encodingrs.CoderResult
import io.github.kotlinmania.encodingrs.X_USER_DEFINED
import io.github.kotlinmania.encodingrs.testing.decode
import io.github.kotlinmania.encodingrs.testing.encode

internal fun decodeXUserDefined(bytes: List<UByte>, expect: String) {
    decode(X_USER_DEFINED, bytes, expect)
}

internal fun encodeXUserDefined(string: String, expect: List<UByte>) {
    encode(X_USER_DEFINED, string, expect)
}

public class XUserDefinedAllocInlineTests {
    @kotlin.test.Test
    public fun testXUserDefinedDecode() {
        // Empty
        decodeXUserDefined("".encodeToByteArray().map { it.toUByte() }, "")
        // ASCII
        decodeXUserDefined("ab".encodeToByteArray().map { it.toUByte() }, "ab")
        decodeXUserDefined("ÿ".encodeToByteArray().map { it.toUByte() }, "")
        decodeXUserDefined("ÿabÿabÿabÿabÿab".encodeToByteArray().map { it.toUByte() }, "ababababab")
    }

    @kotlin.test.Test
    public fun testXUserDefinedEncode() {
        // Empty
        encodeXUserDefined("", "".encodeToByteArray().map { it.toUByte() })
        // ASCII
        encodeXUserDefined("ab", "ab".encodeToByteArray().map { it.toUByte() })
        encodeXUserDefined("", "ÿ".encodeToByteArray().map { it.toUByte() })
        encodeXUserDefined("", "&#63359;&#63488;".encodeToByteArray().map { it.toUByte() })
    }

    @kotlin.test.Test
    public fun testXUserDefinedFromTwoLowSurrogates() {
        val expectation = "&#65533;&#65533;".encodeToByteArray()
        val output = UByteArray(40) { 0u.toUByte() }
        val encoder = X_USER_DEFINED.newEncoder()
        val tupleVal = encoder.encodeFromUtf16(listOf(0xDC00u.toUShort(), 0xDEDEu.toUShort()), output.toMutableList(), true)
        val result = tupleVal[0] as CoderResult
        val read = tupleVal[1] as Int
        val written = tupleVal[2] as Int
        val hadErrors = tupleVal[3] as Boolean
        check(result == CoderResult.InputEmpty)
        check(read == 2)
        check(written == expectation.size)
        check(hadErrors)
        check(((output).sliceArray(0 until written)) == expectation)
    }
}
