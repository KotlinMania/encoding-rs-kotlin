// port-lint: tests utf_8.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.encodingrs.utf8

import io.github.kotlinmania.encodingrs.CoderResult
import io.github.kotlinmania.encodingrs.EncoderResult
import io.github.kotlinmania.encodingrs.UTF_8
import io.github.kotlinmania.encodingrs.testing.decodeToUtf8
import io.github.kotlinmania.encodingrs.testing.encodeFromUtf16
import io.github.kotlinmania.encodingrs.testing.encodeFromUtf8
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.alloc.vec.new
import io.github.kotlinmania.rustlang.core.convert.num.from
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

// fn decodeUtf8ToUtf16(bytes: &[u8], expect: &[u16]) (
// decodeToUtf16WithoutReplacement(UTF_8, bytes, expect);
// )
internal fun decodeUtf8ToUtf8(bytes: List<UByte>, expect: String) {
    decodeToUtf8(UTF_8, bytes, expect)
}

internal fun decodeValidUtf8(string: String) {
    decodeUtf8ToUtf8(string.encodeToByteArray().map { it.toUByte() }, string)
}

internal fun encodeUtf8FromUtf16(string: List<UShort>, expect: List<UByte>) {
    encodeFromUtf16(UTF_8, string, expect)
}

internal fun encodeUtf8FromUtf8(string: String, expect: List<UByte>) {
    encodeFromUtf8(UTF_8, string, expect)
}

internal fun encodeUtf8FromUtf16WithOutputLimit(string: List<UShort>, expect: String, limit: Int, expectResult: EncoderResult) {
    val dst = Vec.new()
    run {
        dst.resize(limit, 0u.toUByte())
        val encoder = UTF_8.newEncoder()
        val (result, read, written) = encoder.encodeFromUtf16WithoutReplacement(string, dst, false)
        check(result == expectResult)
        if (expectResult == EncoderResult.InputEmpty) {
            check(read == string.size)
        }
        check(((dst).asSlice().subList(0, written)) == expect.encodeToByteArray().map { it.toUByte() })
    }
    run {
        dst.resize(64, 0u.toUByte())
        for (i in dst.indices) {
            dst[i] = i.toUByte()
        }
        val encoder1 = UTF_8.newEncoder()
        var (_, _, j) = encoder1.encodeFromUtf16WithoutReplacement(string, dst, false)
        while (j < dst.len()) {
            check(Int.from(dst.get(j)) == j)
            j += 1
        }
    }
}

public class Utf8AllocInlineTests {
    @kotlin.test.Test
    public fun testUtf8Decode() {
        // Empty
        decodeValidUtf8("")
        // ASCII
        decodeValidUtf8("ab")
        // Low BMP
        decodeValidUtf8("aäZ")
        // High BMP
        decodeValidUtf8("a☃Z")
        // Astral
        decodeValidUtf8("a💩Z")
        // Low BMP with last byte missing
        decodeUtf8ToUtf8("aÃZ".encodeToByteArray().map { it.toUByte() }, "a�Z")
        decodeUtf8ToUtf8("aÃ".encodeToByteArray().map { it.toUByte() }, "a�")
        // High BMP with last byte missing
        decodeUtf8ToUtf8("aâZ".encodeToByteArray().map { it.toUByte() }, "a�Z")
        decodeUtf8ToUtf8("aâ".encodeToByteArray().map { it.toUByte() }, "a�")
        // Astral with last byte missing
        decodeUtf8ToUtf8("aðZ".encodeToByteArray().map { it.toUByte() }, "a�Z")
        decodeUtf8ToUtf8("að".encodeToByteArray().map { it.toUByte() }, "a�")
        // Lone highest continuation
        decodeUtf8ToUtf8("a¿Z".encodeToByteArray().map { it.toUByte() }, "a�Z")
        decodeUtf8ToUtf8("a¿".encodeToByteArray().map { it.toUByte() }, "a�")
        // Two lone highest continuations
        decodeUtf8ToUtf8("a¿¿Z".encodeToByteArray().map { it.toUByte() }, "a��Z")
        decodeUtf8ToUtf8("a¿¿".encodeToByteArray().map { it.toUByte() }, "a��")
        // Low BMP followed by lowest lone continuation
        decodeUtf8ToUtf8("aÃ¤Z".encodeToByteArray().map { it.toUByte() }, "aä�Z")
        decodeUtf8ToUtf8("aÃ¤".encodeToByteArray().map { it.toUByte() }, "aä�")
        // Low BMP followed by highest lone continuation
        decodeUtf8ToUtf8("aÃ¤¿Z".encodeToByteArray().map { it.toUByte() }, "aä�Z")
        decodeUtf8ToUtf8("aÃ¤¿".encodeToByteArray().map { it.toUByte() }, "aä�")
        // High BMP followed by lowest lone continuation
        decodeUtf8ToUtf8("aâZ".encodeToByteArray().map { it.toUByte() }, "a☃�Z")
        decodeUtf8ToUtf8("aâ".encodeToByteArray().map { it.toUByte() }, "a☃�")
        // High BMP followed by highest lone continuation
        decodeUtf8ToUtf8("aâ¿Z".encodeToByteArray().map { it.toUByte() }, "a☃�Z")
        decodeUtf8ToUtf8("aâ¿".encodeToByteArray().map { it.toUByte() }, "a☃�")
        // Astral followed by lowest lone continuation
        decodeUtf8ToUtf8("að©Z".encodeToByteArray().map { it.toUByte() }, "a💩�Z")
        decodeUtf8ToUtf8("að©".encodeToByteArray().map { it.toUByte() }, "a💩�")
        // Astral followed by highest lone continuation
        decodeUtf8ToUtf8("að©¿Z".encodeToByteArray().map { it.toUByte() }, "a💩�Z")
        decodeUtf8ToUtf8("að©¿".encodeToByteArray().map { it.toUByte() }, "a💩�")
        // Boundary conditions
        // Lowest single-byte
        decodeValidUtf8("Z\u0000")
        decodeValidUtf8("Z\u0000Z")
        // Lowest single-byte as two-byte overlong sequence
        decodeUtf8ToUtf8("aÀ".encodeToByteArray().map { it.toUByte() }, "a��")
        decodeUtf8ToUtf8("aÀZ".encodeToByteArray().map { it.toUByte() }, "a��Z")
        // Lowest single-byte as three-byte overlong sequence
        decodeUtf8ToUtf8("aà".encodeToByteArray().map { it.toUByte() }, "a���")
        decodeUtf8ToUtf8("aàZ".encodeToByteArray().map { it.toUByte() }, "a���Z")
        // Lowest single-byte as four-byte overlong sequence
        decodeUtf8ToUtf8("að".encodeToByteArray().map { it.toUByte() }, "a����")
        decodeUtf8ToUtf8("aðZ".encodeToByteArray().map { it.toUByte() }, "a����Z")
        // One below lowest single-byte
        decodeUtf8ToUtf8("aÿ".encodeToByteArray().map { it.toUByte() }, "a�")
        decodeUtf8ToUtf8("aÿZ".encodeToByteArray().map { it.toUByte() }, "a�Z")
        // Highest single-byte
        decodeValidUtf8("a")
        decodeValidUtf8("aZ")
        // Highest single-byte as two-byte overlong sequence
        decodeUtf8ToUtf8("aÁ¿".encodeToByteArray().map { it.toUByte() }, "a��")
        decodeUtf8ToUtf8("aÁ¿Z".encodeToByteArray().map { it.toUByte() }, "a��Z")
        // Highest single-byte as three-byte overlong sequence
        decodeUtf8ToUtf8("aà¿".encodeToByteArray().map { it.toUByte() }, "a���")
        decodeUtf8ToUtf8("aà¿Z".encodeToByteArray().map { it.toUByte() }, "a���Z")
        // Highest single-byte as four-byte overlong sequence
        decodeUtf8ToUtf8("að¿".encodeToByteArray().map { it.toUByte() }, "a����")
        decodeUtf8ToUtf8("að¿Z".encodeToByteArray().map { it.toUByte() }, "a����Z")
        // One past highest single byte (also lone continuation)
        decodeUtf8ToUtf8("aZ".encodeToByteArray().map { it.toUByte() }, "a�Z")
        decodeUtf8ToUtf8("a".encodeToByteArray().map { it.toUByte() }, "a�")
        // Two lone continuations
        decodeUtf8ToUtf8("aZ".encodeToByteArray().map { it.toUByte() }, "a��Z")
        decodeUtf8ToUtf8("a".encodeToByteArray().map { it.toUByte() }, "a��")
        // Three lone continuations
        decodeUtf8ToUtf8("aZ".encodeToByteArray().map { it.toUByte() }, "a���Z")
        decodeUtf8ToUtf8("a".encodeToByteArray().map { it.toUByte() }, "a���")
        // Four lone continuations
        decodeUtf8ToUtf8("aZ".encodeToByteArray().map { it.toUByte() }, "a����Z")
        decodeUtf8ToUtf8("a".encodeToByteArray().map { it.toUByte() }, "a����")
        // Lowest two-byte
        decodeUtf8ToUtf8("aÂ".encodeToByteArray().map { it.toUByte() }, "a")
        decodeUtf8ToUtf8("aÂZ".encodeToByteArray().map { it.toUByte() }, "aZ")
        // Lowest two-byte as three-byte overlong sequence
        decodeUtf8ToUtf8("aà".encodeToByteArray().map { it.toUByte() }, "a���")
        decodeUtf8ToUtf8("aàZ".encodeToByteArray().map { it.toUByte() }, "a���Z")
        // Lowest two-byte as four-byte overlong sequence
        decodeUtf8ToUtf8("að".encodeToByteArray().map { it.toUByte() }, "a����")
        decodeUtf8ToUtf8("aðZ".encodeToByteArray().map { it.toUByte() }, "a����Z")
        // Lead one below lowest two-byte
        decodeUtf8ToUtf8("aÁ".encodeToByteArray().map { it.toUByte() }, "a��")
        decodeUtf8ToUtf8("aÁZ".encodeToByteArray().map { it.toUByte() }, "a��Z")
        // Trail one below lowest two-byte
        decodeUtf8ToUtf8("aÂ".encodeToByteArray().map { it.toUByte() }, "a�")
        decodeUtf8ToUtf8("aÂZ".encodeToByteArray().map { it.toUByte() }, "a�Z")
        // Highest two-byte
        decodeUtf8ToUtf8("aß¿".encodeToByteArray().map { it.toUByte() }, "a߿")
        decodeUtf8ToUtf8("aß¿Z".encodeToByteArray().map { it.toUByte() }, "a߿Z")
        // Highest two-byte as three-byte overlong sequence
        decodeUtf8ToUtf8("aà¿".encodeToByteArray().map { it.toUByte() }, "a���")
        decodeUtf8ToUtf8("aà¿Z".encodeToByteArray().map { it.toUByte() }, "a���Z")
        // Highest two-byte as four-byte overlong sequence
        decodeUtf8ToUtf8("að¿".encodeToByteArray().map { it.toUByte() }, "a����")
        decodeUtf8ToUtf8("að¿Z".encodeToByteArray().map { it.toUByte() }, "a����Z")
        // Lowest three-byte
        decodeUtf8ToUtf8("aà ".encodeToByteArray().map { it.toUByte() }, "aࠀ")
        decodeUtf8ToUtf8("aà Z".encodeToByteArray().map { it.toUByte() }, "aࠀZ")
        // Lowest three-byte as four-byte overlong sequence
        decodeUtf8ToUtf8("að ".encodeToByteArray().map { it.toUByte() }, "a����")
        decodeUtf8ToUtf8("að Z".encodeToByteArray().map { it.toUByte() }, "a����Z")
        // Highest below surrogates
        decodeUtf8ToUtf8("aí¿".encodeToByteArray().map { it.toUByte() }, "a퟿")
        decodeUtf8ToUtf8("aí¿Z".encodeToByteArray().map { it.toUByte() }, "a퟿Z")
        // Highest below surrogates as four-byte overlong sequence
        decodeUtf8ToUtf8("að¿".encodeToByteArray().map { it.toUByte() }, "a����")
        decodeUtf8ToUtf8("að¿Z".encodeToByteArray().map { it.toUByte() }, "a����Z")
        // First surrogate
        decodeUtf8ToUtf8("aí ".encodeToByteArray().map { it.toUByte() }, "a���")
        decodeUtf8ToUtf8("aí Z".encodeToByteArray().map { it.toUByte() }, "a���Z")
        // First surrogate as four-byte overlong sequence
        decodeUtf8ToUtf8("að ".encodeToByteArray().map { it.toUByte() }, "a����")
        decodeUtf8ToUtf8("að Z".encodeToByteArray().map { it.toUByte() }, "a����Z")
        // Last surrogate
        decodeUtf8ToUtf8("aí¿¿".encodeToByteArray().map { it.toUByte() }, "a���")
        decodeUtf8ToUtf8("aí¿¿Z".encodeToByteArray().map { it.toUByte() }, "a���Z")
        // Last surrogate as four-byte overlong sequence
        decodeUtf8ToUtf8("að¿¿".encodeToByteArray().map { it.toUByte() }, "a����")
        decodeUtf8ToUtf8("að¿¿Z".encodeToByteArray().map { it.toUByte() }, "a����Z")
        // Lowest above surrogates
        decodeUtf8ToUtf8("aî".encodeToByteArray().map { it.toUByte() }, "a")
        decodeUtf8ToUtf8("aîZ".encodeToByteArray().map { it.toUByte() }, "aZ")
        // Lowest above surrogates as four-byte overlong sequence
        decodeUtf8ToUtf8("að".encodeToByteArray().map { it.toUByte() }, "a����")
        decodeUtf8ToUtf8("aðZ".encodeToByteArray().map { it.toUByte() }, "a����Z")
        // Highest three-byte
        decodeUtf8ToUtf8("aï¿¿".encodeToByteArray().map { it.toUByte() }, "a￿")
        decodeUtf8ToUtf8("aï¿¿Z".encodeToByteArray().map { it.toUByte() }, "a￿Z")
        // Highest three-byte as four-byte overlong sequence
        decodeUtf8ToUtf8("að¿¿".encodeToByteArray().map { it.toUByte() }, "a����")
        decodeUtf8ToUtf8("að¿¿Z".encodeToByteArray().map { it.toUByte() }, "a����Z")
        // Lowest four-byte
        decodeUtf8ToUtf8("að".encodeToByteArray().map { it.toUByte() }, "a𐀀")
        decodeUtf8ToUtf8("aðZ".encodeToByteArray().map { it.toUByte() }, "a𐀀Z")
        // Highest four-byte
        decodeUtf8ToUtf8("aô¿¿".encodeToByteArray().map { it.toUByte() }, "a􏿿")
        decodeUtf8ToUtf8("aô¿¿Z".encodeToByteArray().map { it.toUByte() }, "a􏿿Z")
        // One past highest four-byte
        decodeUtf8ToUtf8("aô".encodeToByteArray().map { it.toUByte() }, "a����")
        decodeUtf8ToUtf8("aôZ".encodeToByteArray().map { it.toUByte() }, "a����Z")
        // Highest four-byte with last byte replaced with 0xFF
        decodeUtf8ToUtf8("aô¿ÿ".encodeToByteArray().map { it.toUByte() }, "a��")
        decodeUtf8ToUtf8("aô¿ÿZ".encodeToByteArray().map { it.toUByte() }, "a��Z")
    }

    @kotlin.test.Test
    public fun testUtf8Encode() {
        // Empty
        encodeUtf8FromUtf16(listOf(), "".encodeToByteArray().map { it.toUByte() })
        encodeUtf8FromUtf8("", "".encodeToByteArray().map { it.toUByte() })
        encodeUtf8FromUtf16(listOf(0x0000u.toUShort()), ("\u0000").encodeToByteArray().map { it.toUByte() })
        encodeUtf8FromUtf16(listOf(0x007Fu.toUShort()), ("").encodeToByteArray().map { it.toUByte() })
        encodeUtf8FromUtf16(listOf(0x0080u.toUShort()), ("").encodeToByteArray().map { it.toUByte() })
        encodeUtf8FromUtf16(listOf(0x07FFu.toUShort()), ("߿").encodeToByteArray().map { it.toUByte() })
        encodeUtf8FromUtf16(listOf(0x0800u.toUShort()), "ࠀ".encodeToByteArray().map { it.toUByte() })
        encodeUtf8FromUtf16(listOf(0xD7FFu.toUShort()), ("퟿").encodeToByteArray().map { it.toUByte() })
        encodeUtf8FromUtf16(listOf(0xD800u.toUShort()), ("�").encodeToByteArray().map { it.toUByte() })
        encodeUtf8FromUtf16(listOf(0xD800u.toUShort(), 0x0062u.toUShort()), ("�b").encodeToByteArray().map { it.toUByte() })
        encodeUtf8FromUtf16(listOf(0xDFFFu.toUShort()), ("�").encodeToByteArray().map { it.toUByte() })
        encodeUtf8FromUtf16(listOf(0xDFFFu.toUShort(), 0x0062u.toUShort()), ("�b").encodeToByteArray().map { it.toUByte() })
        encodeUtf8FromUtf16(listOf(0xE000u.toUShort()), ("").encodeToByteArray().map { it.toUByte() })
        encodeUtf8FromUtf16(listOf(0xFFFFu.toUShort()), ("￿").encodeToByteArray().map { it.toUByte() })
        encodeUtf8FromUtf16(listOf(0xD800u.toUShort(), 0xDC00u.toUShort()), ("𐀀").encodeToByteArray().map { it.toUByte() })
        encodeUtf8FromUtf16(listOf(0xDBFFu.toUShort(), 0xDFFFu.toUShort()), ("􏿿").encodeToByteArray().map { it.toUByte() })
        encodeUtf8FromUtf16(listOf(0xDC00u.toUShort(), 0xDEDEu.toUShort()), ("��").encodeToByteArray().map { it.toUByte() })
    }

    @kotlin.test.Test
    public fun testEncodeUtf8FromUtf16WithOutputLimit() {
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0062u.toUShort()), "b", 1, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x00A7u.toUShort()), "§", 2, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x2603u.toUShort()), "☃", 3, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0xD83Du.toUShort(), 0xDCA9u.toUShort()), "💩", 4, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x00A7u.toUShort()), "", 1, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x2603u.toUShort()), "", 2, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0xD83Du.toUShort(), 0xDCA9u.toUShort()), "", 3, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x0062u.toUShort()), "cb", 2, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x00A7u.toUShort()), "c§", 3, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x2603u.toUShort()), "c☃", 4, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0xD83Du.toUShort(), 0xDCA9u.toUShort()), "c💩", 5, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x00A7u.toUShort()), "c", 2, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x2603u.toUShort()), "c", 3, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0xD83Du.toUShort(), 0xDCA9u.toUShort()), "c", 4, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x00B6u.toUShort(), 0x0062u.toUShort()), "¶b", 3, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x00B6u.toUShort(), 0x00A7u.toUShort()), "¶§", 4, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x00B6u.toUShort(), 0x2603u.toUShort()), "¶☃", 5, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x00B6u.toUShort(), 0xD83Du.toUShort(), 0xDCA9u.toUShort()), "¶💩", 6, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x00B6u.toUShort(), 0x00A7u.toUShort()), "¶", 3, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x00B6u.toUShort(), 0x2603u.toUShort()), "¶", 4, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x00B6u.toUShort(), 0xD83Du.toUShort(), 0xDCA9u.toUShort()), "¶", 5, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0x0062u.toUShort()), "☺b", 4, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0x00A7u.toUShort()), "☺§", 5, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0x2603u.toUShort()), "☺☃", 6, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0xD83Du.toUShort(), 0xDCA9u.toUShort()), "☺💩", 7, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0x00A7u.toUShort()), "☺", 4, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0x2603u.toUShort()), "☺", 5, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0xD83Du.toUShort(), 0xDCA9u.toUShort()), "☺", 6, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0xD83Du.toUShort(), 0xDE0Eu.toUShort(), 0x0062u.toUShort()), "😎b", 5, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0xD83Du.toUShort(), 0xDE0Eu.toUShort(), 0x00A7u.toUShort()), "😎§", 6, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0xD83Du.toUShort(), 0xDE0Eu.toUShort(), 0x2603u.toUShort()), "😎☃", 7, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0xD83Du.toUShort(), 0xDE0Eu.toUShort(), 0xD83Du.toUShort(), 0xDCA9u.toUShort()), "😎💩", 8, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0xD83Du.toUShort(), 0xDE0Eu.toUShort(), 0x00A7u.toUShort()), "😎", 5, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0xD83Du.toUShort(), 0xDE0Eu.toUShort(), 0x2603u.toUShort()), "😎", 6, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0xD83Du.toUShort(), 0xDE0Eu.toUShort(), 0xD83Du.toUShort(), 0xDCA9u.toUShort()), "😎", 7, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x00B6u.toUShort(), 0x0062u.toUShort(), 0x0062u.toUShort()), "c¶bb", 5, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x00B6u.toUShort(), 0x0062u.toUShort(), 0x0062u.toUShort()), "c¶b", 4, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x00B6u.toUShort(), 0x0062u.toUShort(), 0x0062u.toUShort(), 0x0062u.toUShort()), "c¶bbb", 6, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x00B6u.toUShort(), 0x0062u.toUShort(), 0x0062u.toUShort(), 0x0062u.toUShort()), "c¶bb", 5, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0x0062u.toUShort(), 0x0062u.toUShort()), "☺bb", 5, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0x0062u.toUShort(), 0x0062u.toUShort()), "☺b", 4, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0x0062u.toUShort(), 0x0062u.toUShort(), 0x0062u.toUShort()), "☺bbb", 6, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0x0062u.toUShort(), 0x0062u.toUShort(), 0x0062u.toUShort()), "☺bb", 5, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x00B6u.toUShort(), 0x00A7u.toUShort()), "c¶§", 5, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x00B6u.toUShort(), 0x00A7u.toUShort()), "c¶", 4, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x00B6u.toUShort(), 0x00A7u.toUShort(), 0x0062u.toUShort()), "c¶§b", 6, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x00B6u.toUShort(), 0x00A7u.toUShort(), 0x0062u.toUShort()), "c¶§", 5, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0x00A7u.toUShort(), 0x0062u.toUShort()), "☺§b", 6, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0x00A7u.toUShort(), 0x0062u.toUShort()), "☺§", 5, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x00B6u.toUShort(), 0x0062u.toUShort(), 0x00A7u.toUShort()), "c¶b§", 6, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x00B6u.toUShort(), 0x0062u.toUShort(), 0x00A7u.toUShort()), "c¶b", 5, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0x0062u.toUShort(), 0x00A7u.toUShort()), "☺b§", 6, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0x0062u.toUShort(), 0x00A7u.toUShort()), "☺b", 5, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x00B6u.toUShort(), 0x2603u.toUShort()), "c¶☃", 6, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x00B6u.toUShort(), 0x2603u.toUShort()), "c¶", 5, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0x2603u.toUShort()), "☺☃", 6, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0x2603u.toUShort()), "☺", 5, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x00B6u.toUShort(), 0xD83Du.toUShort()), "c¶�", 6, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x00B6u.toUShort(), 0xD83Du.toUShort()), "c¶", 5, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0xD83Du.toUShort()), "☺�", 6, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0xD83Du.toUShort()), "☺", 5, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x00B6u.toUShort(), 0xDCA9u.toUShort()), "c¶�", 6, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x0063u.toUShort(), 0x00B6u.toUShort(), 0xDCA9u.toUShort()), "c¶", 5, EncoderResult.OutputFull)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0xDCA9u.toUShort()), "☺�", 6, EncoderResult.InputEmpty)
        encodeUtf8FromUtf16WithOutputLimit(listOf(0x263Au.toUShort(), 0xDCA9u.toUShort()), "☺", 5, EncoderResult.OutputFull)
    }

    @kotlin.test.Test
    public fun testUtf8MaxLengthFromUtf16() {
        val encoder = UTF_8.newEncoder()
        val output = UByteArray(13) { 0u.toUByte() }
        val input = ushortArrayOf(0x2C9Fu.toUShort(), 0x2CA9u.toUShort(), 0x2CA3u.toUShort(), 0x2C9Fu.toUShort())
        val needed = encoder.maxBufferLengthFromUtf16WithoutReplacement(input.size)!!
        val (result, _, _) = run { val subSlice1 = output.sliceArray(0 until needed); try { encoder.encodeFromUtf16WithoutReplacement(input.asList(), subSlice1, true) } finally { subSlice1.copyInto(output, destinationOffset = 0) } }
        check(result == EncoderResult.InputEmpty)
    }

    @kotlin.test.Test
    public fun testDecodeBomPrefixedSplitByteTriple() {
        val output = UShortArray(20) { 0u.toUShort() }
        val decoder = UTF_8.newDecoder()
        run {
            val needed = decoder.maxUtf16BufferLength(1)!!
            val tupleVal = run { val subSlice1 = output.sliceArray(0 until needed); try { decoder.decodeToUtf16("ï".encodeToByteArray().map { it.toUByte() }, subSlice1, false) } finally { subSlice1.copyInto(output, destinationOffset = 0) } }
            val result = tupleVal[0] as CoderResult
            val read = tupleVal[1] as Int
            val written = tupleVal[2] as Int
            val hadErrors = tupleVal[3] as Boolean
            check(result == CoderResult.InputEmpty)
            check(read == 1)
            check(written == 0)
            check(!hadErrors)
        }
        run {
            val needed1 = decoder.maxUtf16BufferLength(1)!!
            val tupleVal1 = run { val subSlice1 = output.sliceArray(0 until needed1); try { decoder.decodeToUtf16("¿".encodeToByteArray().map { it.toUByte() }, subSlice1, false) } finally { subSlice1.copyInto(output, destinationOffset = 0) } }
            val result1 = tupleVal1[0] as CoderResult
            val read1 = tupleVal1[1] as Int
            val written1 = tupleVal1[2] as Int
            val hadErrors1 = tupleVal1[3] as Boolean
            check(result1 == CoderResult.InputEmpty)
            check(read1 == 1)
            check(written1 == 0)
            check(!hadErrors1)
        }
        run {
            val needed2 = decoder.maxUtf16BufferLength(1)!!
            val tupleVal2 = run { val subSlice1 = output.sliceArray(0 until needed2); try { decoder.decodeToUtf16("¾".encodeToByteArray().map { it.toUByte() }, subSlice1, true) } finally { subSlice1.copyInto(output, destinationOffset = 0) } }
            val result2 = tupleVal2[0] as CoderResult
            val read2 = tupleVal2[1] as Int
            val written2 = tupleVal2[2] as Int
            val hadErrors2 = tupleVal2[3] as Boolean
            check(result2 == CoderResult.InputEmpty)
            check(read2 == 1)
            check(written2 == 1)
            check(!hadErrors2)
            check(output[0] == 0xFFFEu.toUShort())
        }
    }

    @kotlin.test.Test
    public fun testDecodeBomPrefixedSplitBytePair() {
        val output = UShortArray(20) { 0u.toUShort() }
        val decoder = UTF_8.newDecoder()
        run {
            val needed = decoder.maxUtf16BufferLength(1)!!
            val tupleVal = run { val subSlice1 = output.sliceArray(0 until needed); try { decoder.decodeToUtf16("ï".encodeToByteArray().map { it.toUByte() }, subSlice1, false) } finally { subSlice1.copyInto(output, destinationOffset = 0) } }
            val result = tupleVal[0] as CoderResult
            val read = tupleVal[1] as Int
            val written = tupleVal[2] as Int
            val hadErrors = tupleVal[3] as Boolean
            check(result == CoderResult.InputEmpty)
            check(read == 1)
            check(written == 0)
            check(!hadErrors)
        }
        run {
            val needed1 = decoder.maxUtf16BufferLength(1)!!
            val tupleVal1 = run { val subSlice1 = output.sliceArray(0 until needed1); try { decoder.decodeToUtf16("¼".encodeToByteArray().map { it.toUByte() }, subSlice1, true) } finally { subSlice1.copyInto(output, destinationOffset = 0) } }
            val result1 = tupleVal1[0] as CoderResult
            val read1 = tupleVal1[1] as Int
            val written1 = tupleVal1[2] as Int
            val hadErrors1 = tupleVal1[3] as Boolean
            check(result1 == CoderResult.InputEmpty)
            check(read1 == 1)
            check(written1 == 1)
            check(hadErrors1)
            check(output[0] == 0xFFFDu.toUShort())
        }
    }

    @kotlin.test.Test
    public fun testDecodeBomPrefix() {
        val output = UShortArray(20) { 0u.toUShort() }
        val decoder = UTF_8.newDecoder()
        run {
            val needed = decoder.maxUtf16BufferLength(1)!!
            val tupleVal = run { val subSlice1 = output.sliceArray(0 until needed); try { decoder.decodeToUtf16("ï".encodeToByteArray().map { it.toUByte() }, subSlice1, true) } finally { subSlice1.copyInto(output, destinationOffset = 0) } }
            val result = tupleVal[0] as CoderResult
            val read = tupleVal[1] as Int
            val written = tupleVal[2] as Int
            val hadErrors = tupleVal[3] as Boolean
            check(result == CoderResult.InputEmpty)
            check(read == 1)
            check(written == 1)
            check(hadErrors)
            check(output[0] == 0xFFFDu.toUShort())
        }
    }

    @kotlin.test.Test
    public fun testTail() {
        val output = UShortArray(1) { 0u.toUShort() }
        val decoder = UTF_8.newDecoderWithoutBomHandling()
        run {
            val tupleVal = decoder.decodeToUtf16("äa".encodeToByteArray().map { it.toUByte() }, output.toMutableList(), false)
            val result = tupleVal[0] as CoderResult
            val read = tupleVal[1] as Int
            val written = tupleVal[2] as Int
            val hadErrors = tupleVal[3] as Boolean
            check(result == CoderResult.OutputFull)
            check(read == 2)
            check(written == 1)
            check(!hadErrors)
            check(output[0] == 0x00E4u.toUShort())
        }
    }
}
