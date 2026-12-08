// port-lint: tests single_byte.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.encodingrs.singlebyte

import io.github.kotlinmania.encodingrs.CoderResult
import io.github.kotlinmania.encodingrs.Encoding
import io.github.kotlinmania.encodingrs.IBM866
import io.github.kotlinmania.encodingrs.ISO_8859_10
import io.github.kotlinmania.encodingrs.ISO_8859_13
import io.github.kotlinmania.encodingrs.ISO_8859_14
import io.github.kotlinmania.encodingrs.ISO_8859_15
import io.github.kotlinmania.encodingrs.ISO_8859_16
import io.github.kotlinmania.encodingrs.ISO_8859_2
import io.github.kotlinmania.encodingrs.ISO_8859_3
import io.github.kotlinmania.encodingrs.ISO_8859_4
import io.github.kotlinmania.encodingrs.ISO_8859_5
import io.github.kotlinmania.encodingrs.ISO_8859_6
import io.github.kotlinmania.encodingrs.ISO_8859_7
import io.github.kotlinmania.encodingrs.ISO_8859_8
import io.github.kotlinmania.encodingrs.KOI8_R
import io.github.kotlinmania.encodingrs.KOI8_U
import io.github.kotlinmania.encodingrs.MACINTOSH
import io.github.kotlinmania.encodingrs.WINDOWS_1250
import io.github.kotlinmania.encodingrs.WINDOWS_1251
import io.github.kotlinmania.encodingrs.WINDOWS_1252
import io.github.kotlinmania.encodingrs.WINDOWS_1253
import io.github.kotlinmania.encodingrs.WINDOWS_1254
import io.github.kotlinmania.encodingrs.WINDOWS_1255
import io.github.kotlinmania.encodingrs.WINDOWS_1256
import io.github.kotlinmania.encodingrs.WINDOWS_1257
import io.github.kotlinmania.encodingrs.WINDOWS_1258
import io.github.kotlinmania.encodingrs.WINDOWS_874
import io.github.kotlinmania.encodingrs.X_MAC_CYRILLIC
import io.github.kotlinmania.encodingrs.data.SINGLE_BYTE_DATA
import io.github.kotlinmania.encodingrs.testing.decode
import io.github.kotlinmania.encodingrs.testing.decodeToUtf16
import io.github.kotlinmania.encodingrs.testing.encode
import io.github.kotlinmania.encodingrs.testing.encodeFromUtf16

public val HIGH_BYTES: UByteArray = ubyteArrayOf(0x80u.toUByte(), 0x81u.toUByte(), 0x82u.toUByte(), 0x83u.toUByte(), 0x84u.toUByte(), 0x85u.toUByte(), 0x86u.toUByte(), 0x87u.toUByte(), 0x88u.toUByte(), 0x89u.toUByte(), 0x8Au.toUByte(), 0x8Bu.toUByte(), 0x8Cu.toUByte(), 0x8Du.toUByte(), 0x8Eu.toUByte(), 0x8Fu.toUByte(), 0x90u.toUByte(), 0x91u.toUByte(), 0x92u.toUByte(), 0x93u.toUByte(), 0x94u.toUByte(), 0x95u.toUByte(), 0x96u.toUByte(), 0x97u.toUByte(), 0x98u.toUByte(), 0x99u.toUByte(), 0x9Au.toUByte(), 0x9Bu.toUByte(), 0x9Cu.toUByte(), 0x9Du.toUByte(), 0x9Eu.toUByte(), 0x9Fu.toUByte(), 0xA0u.toUByte(), 0xA1u.toUByte(), 0xA2u.toUByte(), 0xA3u.toUByte(), 0xA4u.toUByte(), 0xA5u.toUByte(), 0xA6u.toUByte(), 0xA7u.toUByte(), 0xA8u.toUByte(), 0xA9u.toUByte(), 0xAAu.toUByte(), 0xABu.toUByte(), 0xACu.toUByte(), 0xADu.toUByte(), 0xAEu.toUByte(), 0xAFu.toUByte(), 0xB0u.toUByte(), 0xB1u.toUByte(), 0xB2u.toUByte(), 0xB3u.toUByte(), 0xB4u.toUByte(), 0xB5u.toUByte(), 0xB6u.toUByte(), 0xB7u.toUByte(), 0xB8u.toUByte(), 0xB9u.toUByte(), 0xBAu.toUByte(), 0xBBu.toUByte(), 0xBCu.toUByte(), 0xBDu.toUByte(), 0xBEu.toUByte(), 0xBFu.toUByte(), 0xC0u.toUByte(), 0xC1u.toUByte(), 0xC2u.toUByte(), 0xC3u.toUByte(), 0xC4u.toUByte(), 0xC5u.toUByte(), 0xC6u.toUByte(), 0xC7u.toUByte(), 0xC8u.toUByte(), 0xC9u.toUByte(), 0xCAu.toUByte(), 0xCBu.toUByte(), 0xCCu.toUByte(), 0xCDu.toUByte(), 0xCEu.toUByte(), 0xCFu.toUByte(), 0xD0u.toUByte(), 0xD1u.toUByte(), 0xD2u.toUByte(), 0xD3u.toUByte(), 0xD4u.toUByte(), 0xD5u.toUByte(), 0xD6u.toUByte(), 0xD7u.toUByte(), 0xD8u.toUByte(), 0xD9u.toUByte(), 0xDAu.toUByte(), 0xDBu.toUByte(), 0xDCu.toUByte(), 0xDDu.toUByte(), 0xDEu.toUByte(), 0xDFu.toUByte(), 0xE0u.toUByte(), 0xE1u.toUByte(), 0xE2u.toUByte(), 0xE3u.toUByte(), 0xE4u.toUByte(), 0xE5u.toUByte(), 0xE6u.toUByte(), 0xE7u.toUByte(), 0xE8u.toUByte(), 0xE9u.toUByte(), 0xEAu.toUByte(), 0xEBu.toUByte(), 0xECu.toUByte(), 0xEDu.toUByte(), 0xEEu.toUByte(), 0xEFu.toUByte(), 0xF0u.toUByte(), 0xF1u.toUByte(), 0xF2u.toUByte(), 0xF3u.toUByte(), 0xF4u.toUByte(), 0xF5u.toUByte(), 0xF6u.toUByte(), 0xF7u.toUByte(), 0xF8u.toUByte(), 0xF9u.toUByte(), 0xFAu.toUByte(), 0xFBu.toUByte(), 0xFCu.toUByte(), 0xFDu.toUByte(), 0xFEu.toUByte(), 0xFFu.toUByte())

internal fun decodeSingleByte(encoding: Encoding, data: UShortArray) {
    val withReplacement = UShortArray(128) { 0u.toUShort() }
    val it = data.mapIndexed { index, item -> Pair(index, item) }
    while (true) {
        when (val matchVal = it.next()) {
            null -> {
                break
            }
            else -> {
                val i = matchVal.first
                val codePoint = matchVal.second
                if (codePoint == 0u.toUShort()) {
                    withReplacement[i] = 0xFFFDu.toUShort()
                } else {
                    withReplacement[i] = codePoint
                }
            }
        }
    }
    decodeToUtf16(encoding, HIGH_BYTES.asList(), withReplacement.asList())
}

internal fun encodeSingleByte(encoding: Encoding, data: UShortArray) {
    val withZeros = UByteArray(128) { 0u.toUByte() }
    val it = data.mapIndexed { index, item -> Pair(index, item) }
    while (true) {
        when (val matchVal = it.next()) {
            null -> {
                break
            }
            else -> {
                val i = matchVal.first
                val codePoint = matchVal.second
                if (codePoint == 0u.toUShort()) {
                    withZeros[i] = 0u.toUByte()
                } else {
                    withZeros[i] = HIGH_BYTES[i]
                }
            }
        }
    }
    encodeFromUtf16(encoding, data.asList(), withZeros.asList())
}

public class SingleByteAllocInlineTests {
    @kotlin.test.Test
    public fun testWindows1255Ca() {
        decode(WINDOWS_1255, "Ê".encodeToByteArray(), "ֺ")
        encode(WINDOWS_1255, "ֺ", "Ê".encodeToByteArray())
    }

    @kotlin.test.Test
    public fun testAsciiPunctuation() {
        val bytes = "Áõôü åßíáé Ýíá ôåóô. Áõôü åßíáé Ýíá ôåóô.".encodeToByteArray()
        val characters = "Αυτό είναι ένα τεστ. Αυτό είναι ένα τεστ."
        decode(WINDOWS_1253, bytes, characters)
        encode(WINDOWS_1253, characters, bytes)
    }

    @kotlin.test.Test
    public fun testDecodeMalformed() {
        decode(WINDOWS_1253, "ÁõÒôü".encodeToByteArray(), "Αυ�τό")
    }

    @kotlin.test.Test
    public fun testEncodeUnmappables() {
        encode(WINDOWS_1253, "Αυ☃τό", "Áõ&#9731;ôü".encodeToByteArray())
        encode(WINDOWS_1253, "Αυ💩τό", "Áõ&#128169;ôü".encodeToByteArray())
    }

    @kotlin.test.Test
    public fun testEncodeUnpairedSurrogates() {
        encodeFromUtf16(WINDOWS_1253, ushortArrayOf(0x0391u.toUShort(), 0x03C5u.toUShort(), 0xDCA9u.toUShort(), 0x03C4u.toUShort(), 0x03CCu.toUShort()).asList(), "Áõ&#65533;ôü".encodeToByteArray())
        encodeFromUtf16(WINDOWS_1253, ushortArrayOf(0x0391u.toUShort(), 0x03C5u.toUShort(), 0xD83Du.toUShort(), 0x03C4u.toUShort(), 0x03CCu.toUShort()).asList(), "Áõ&#65533;ôü".encodeToByteArray())
        encodeFromUtf16(WINDOWS_1253, ushortArrayOf(0x0391u.toUShort(), 0x03C5u.toUShort(), 0x03C4u.toUShort(), 0x03CCu.toUShort(), 0xD83Du.toUShort()).asList(), "Áõôü&#65533;".encodeToByteArray())
    }

    @kotlin.test.Test
    public fun testSingleByteFromTwoLowSurrogates() {
        val expectation = "&#65533;&#65533;".encodeToByteArray()
        val output = UByteArray(40) { 0u.toUByte() }
        val encoder = WINDOWS_1253.newEncoder()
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

    // These tests are so self-referential that they are pretty useless.
    // BEGIN GENERATED CODE. PLEASE DO NOT EDIT.
    // Instead, please regenerate using generate-encoding-data.py
    @kotlin.test.Test
    public fun testSingleByteDecode() {
        decodeSingleByte(IBM866, SINGLE_BYTE_DATA.ibm866)
        decodeSingleByte(ISO_8859_10, SINGLE_BYTE_DATA.iso885910)
        if (false) {
            // Miri is too slow
            return
        }
        decodeSingleByte(ISO_8859_13, SINGLE_BYTE_DATA.iso885913)
        decodeSingleByte(ISO_8859_14, SINGLE_BYTE_DATA.iso885914)
        decodeSingleByte(ISO_8859_15, SINGLE_BYTE_DATA.iso885915)
        decodeSingleByte(ISO_8859_16, SINGLE_BYTE_DATA.iso885916)
        decodeSingleByte(ISO_8859_2, SINGLE_BYTE_DATA.iso88592)
        decodeSingleByte(ISO_8859_3, SINGLE_BYTE_DATA.iso88593)
        decodeSingleByte(ISO_8859_4, SINGLE_BYTE_DATA.iso88594)
        decodeSingleByte(ISO_8859_5, SINGLE_BYTE_DATA.iso88595)
        decodeSingleByte(ISO_8859_6, SINGLE_BYTE_DATA.iso88596)
        decodeSingleByte(ISO_8859_7, SINGLE_BYTE_DATA.iso88597)
        decodeSingleByte(ISO_8859_8, SINGLE_BYTE_DATA.iso88598)
        decodeSingleByte(KOI8_R, SINGLE_BYTE_DATA.koi8R)
        decodeSingleByte(KOI8_U, SINGLE_BYTE_DATA.koi8U)
        decodeSingleByte(MACINTOSH, SINGLE_BYTE_DATA.macintosh)
        decodeSingleByte(WINDOWS_1250, SINGLE_BYTE_DATA.windows1250)
        decodeSingleByte(WINDOWS_1251, SINGLE_BYTE_DATA.windows1251)
        decodeSingleByte(WINDOWS_1252, SINGLE_BYTE_DATA.windows1252)
        decodeSingleByte(WINDOWS_1253, SINGLE_BYTE_DATA.windows1253)
        decodeSingleByte(WINDOWS_1254, SINGLE_BYTE_DATA.windows1254)
        decodeSingleByte(WINDOWS_1255, SINGLE_BYTE_DATA.windows1255)
        decodeSingleByte(WINDOWS_1256, SINGLE_BYTE_DATA.windows1256)
        decodeSingleByte(WINDOWS_1257, SINGLE_BYTE_DATA.windows1257)
        decodeSingleByte(WINDOWS_1258, SINGLE_BYTE_DATA.windows1258)
        decodeSingleByte(WINDOWS_874, SINGLE_BYTE_DATA.windows874)
        decodeSingleByte(X_MAC_CYRILLIC, SINGLE_BYTE_DATA.xMacCyrillic)
    }

    @kotlin.test.Test
    public fun testSingleByteEncode() {
        encodeSingleByte(IBM866, SINGLE_BYTE_DATA.ibm866)
        encodeSingleByte(ISO_8859_10, SINGLE_BYTE_DATA.iso885910)
        if (false) {
            // Miri is too slow
            return
        }
        encodeSingleByte(ISO_8859_13, SINGLE_BYTE_DATA.iso885913)
        encodeSingleByte(ISO_8859_14, SINGLE_BYTE_DATA.iso885914)
        encodeSingleByte(ISO_8859_15, SINGLE_BYTE_DATA.iso885915)
        encodeSingleByte(ISO_8859_16, SINGLE_BYTE_DATA.iso885916)
        encodeSingleByte(ISO_8859_2, SINGLE_BYTE_DATA.iso88592)
        encodeSingleByte(ISO_8859_3, SINGLE_BYTE_DATA.iso88593)
        encodeSingleByte(ISO_8859_4, SINGLE_BYTE_DATA.iso88594)
        encodeSingleByte(ISO_8859_5, SINGLE_BYTE_DATA.iso88595)
        encodeSingleByte(ISO_8859_6, SINGLE_BYTE_DATA.iso88596)
        encodeSingleByte(ISO_8859_7, SINGLE_BYTE_DATA.iso88597)
        encodeSingleByte(ISO_8859_8, SINGLE_BYTE_DATA.iso88598)
        encodeSingleByte(KOI8_R, SINGLE_BYTE_DATA.koi8R)
        encodeSingleByte(KOI8_U, SINGLE_BYTE_DATA.koi8U)
        encodeSingleByte(MACINTOSH, SINGLE_BYTE_DATA.macintosh)
        encodeSingleByte(WINDOWS_1250, SINGLE_BYTE_DATA.windows1250)
        encodeSingleByte(WINDOWS_1251, SINGLE_BYTE_DATA.windows1251)
        encodeSingleByte(WINDOWS_1252, SINGLE_BYTE_DATA.windows1252)
        encodeSingleByte(WINDOWS_1253, SINGLE_BYTE_DATA.windows1253)
        encodeSingleByte(WINDOWS_1254, SINGLE_BYTE_DATA.windows1254)
        encodeSingleByte(WINDOWS_1255, SINGLE_BYTE_DATA.windows1255)
        encodeSingleByte(WINDOWS_1256, SINGLE_BYTE_DATA.windows1256)
        encodeSingleByte(WINDOWS_1257, SINGLE_BYTE_DATA.windows1257)
        encodeSingleByte(WINDOWS_1258, SINGLE_BYTE_DATA.windows1258)
        encodeSingleByte(WINDOWS_874, SINGLE_BYTE_DATA.windows874)
        encodeSingleByte(X_MAC_CYRILLIC, SINGLE_BYTE_DATA.xMacCyrillic)
    }
}
