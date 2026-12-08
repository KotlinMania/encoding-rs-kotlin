// port-lint: tests mem.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.encodingrs.mem

import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.string.RustAllocString
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.alloc.vec.withCapacity
import io.github.kotlinmania.rustlang.core.char.fromU32
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

// Functions for converting between different in-RAM representations of text
// and for quickly checking if the Unicode Bidirectional Algorithm can be
// avoided.
//
// By using slices for output, the functions here seek to enable by-register
// (ALU register or SIMD register as available) operations in order to
// outperform iterator-based conversions available in the Rust standard
// library.
//
// _Note:_ "Latin1" in this module refers to the Unicode range from U+0000 to
// U+00FF, inclusive, and does not refer to the windows-1252 range. This
// in-memory encoding is sometimes used as a storage optimization of text
// when UTF-16 indexing and length semantics are exposed.
//
// The FFI binding for this module are in the
// [encodingCMem crate](https://github.com/hsivonen/encodingCMem).

public fun referenceIsCharBidi(c: Char): Boolean =
    when (c) {
        in '\u0590'..'\u08ff', in '\ufb1d'..'\ufdff', in '\ufe70'..'\ufefe', in 0x10800..0x10fff, in 0x1e800..0x1efff, '\u200f', '\u202b', '\u202e', '\u2067' -> true
        else -> false
    }

public fun referenceIsUtf16CodeUnitBidi(u: UShort): Boolean =
    when (u) {
        in 0x0590u.toUShort()..0x08FFu.toUShort(), in 0xFB1Du.toUShort()..0xFDFFu.toUShort(), in 0xFE70u.toUShort()..0xFEFEu.toUShort(), 0xD802u.toUShort(), 0xD803u.toUShort(), 0xD83Au.toUShort(), 0xD83Bu.toUShort(), 0x200Fu.toUShort(), 0x202Bu.toUShort(), 0x202Eu.toUShort(), 0x2067u.toUShort() -> true
        else -> false
    }

public class MemInlineTests {
    @kotlin.test.Test
    public fun testIsAsciiSuccess() {
        val src: Vec<UByte, Global> = Vec.withCapacity(128)
        src.resize(128, 0)
        for (i in 0 until src.len()) {
            src.set(i, i.toUByte())
        }
        for (i1 in 0 until src.len()) {
            check(isAscii(((src).asSlice().subList(i1, (src).len()))))
        }
    }

    @kotlin.test.Test
    public fun testIsAsciiFail() {
        val src: Vec<UByte, Global> = Vec.withCapacity(128)
        src.resize(128, 0)
        for (i in 0 until src.len()) {
            src.set(i, i.toUByte())
        }
        for (i1 in 0 until src.len()) {
            val tail = src.asSlice().subList(i1, src.len())
            for (j in 0 until tail.size) {
                tail[j] = 0xA0u.toUByte()
                check(!isAscii(tail))
            }
        }
    }

    @kotlin.test.Test
    public fun testIsBasicLatinSuccess() {
        val src: Vec<UShort, Global> = Vec.withCapacity(128)
        src.resize(128, 0)
        for (i in 0 until src.len()) {
            src.set(i, i.toUShort())
        }
        for (i1 in 0 until src.len()) {
            check(isBasicLatin(((src).asSlice().subList(i1, (src).len()))))
        }
    }

    @kotlin.test.Test
    public fun testIsBasicLatinFail() {
        val src: Vec<UShort, Global> = Vec.withCapacity(128)
        src.resize(128, 0)
        for (i in 0 until src.len()) {
            src.set(i, i.toUShort())
        }
        for (i1 in 0 until src.len()) {
            val tail = src.asSlice().subList(i1, src.len())
            for (j in 0 until tail.size) {
                tail[j] = 0xA0u.toUShort()
                check(!isBasicLatin(tail))
            }
        }
    }

    @kotlin.test.Test
    public fun testIsUtf16Latin1Success() {
        val src: Vec<UShort, Global> = Vec.withCapacity(256)
        src.resize(256, 0)
        for (i in 0 until src.len()) {
            src.set(i, i.toUShort())
        }
        for (i1 in 0 until src.len()) {
            check(isUtf16Latin1(((src).asSlice().subList(i1, (src).len()))))
            check(checkUtf16ForLatin1AndBidi(((src).asSlice().subList(i1, (src).len()))) == Latin1Bidi.Latin1)
        }
    }

    @kotlin.test.Test
    public fun testIsUtf16Latin1Fail() {
        val len =
            if (false) {
                64
            } else {
                256
            }
        // Miri is too slow
        val src: Vec<UShort, Global> = Vec.withCapacity(len.toInt())
        src.resize(len, 0)
        for (i in 0 until src.len()) {
            src.set(i, i.toUShort())
        }
        for (i1 in 0 until src.len()) {
            val tail = src.asSlice().subList(i1, src.len())
            for (j in 0 until tail.size) {
                tail[j] = (0x100u.toUShort() + j.toUShort()).toUShort()
                check(!isUtf16Latin1(tail))
                check(checkUtf16ForLatin1AndBidi(tail) != Latin1Bidi.Latin1)
            }
        }
    }

    @kotlin.test.Test
    public fun testIsStrLatin1Success() {
        val len =
            if (false) {
                64
            } else {
                256
            }
        // Miri is too slow
        val src: Vec<UShort, Global> = Vec.withCapacity(len.toInt())
        src.resize(len, 0)
        for (i in 0 until src.len()) {
            src.set(i, i.toUShort())
        }
        for (i1 in 0 until src.len()) {
            val s = RustAllocString.fromUtf16(((src).asSlice().subList(i1, (src).len()))).unwrap()
            check(isStrLatin1(s))
            check(checkStrForLatin1AndBidi(s) == Latin1Bidi.Latin1)
        }
    }

    @kotlin.test.Test
    public fun testIsStrLatin1Fail() {
        val len =
            if (false) {
                32
            } else {
                256
            }
        // Miri is too slow
        val src: Vec<UShort, Global> = Vec.withCapacity(len.toInt())
        src.resize(len, 0)
        for (i in 0 until src.len()) {
            src.set(i, i.toUShort())
        }
        for (i1 in 0 until src.len()) {
            val tail = src.asSlice().subList(i1, src.len())
            for (j in 0 until tail.size) {
                tail[j] = (0x100u.toUShort() + j.toUShort()).toUShort()
                val s = RustAllocString.fromUtf16(tail).unwrap()
                check(!isStrLatin1(s))
                check(checkStrForLatin1AndBidi(s) != Latin1Bidi.Latin1)
            }
        }
    }

    @kotlin.test.Test
    public fun testIsUtf8Latin1Success() {
        val len =
            if (false) {
                64
            } else {
                256
            }
        // Miri is too slow
        val src: Vec<UShort, Global> = Vec.withCapacity(len.toInt())
        src.resize(len, 0)
        for (i in 0 until src.len()) {
            src.set(i, i.toUShort())
        }
        for (i1 in 0 until src.len()) {
            val s = RustAllocString.fromUtf16(((src).asSlice().subList(i1, (src).len()))).unwrap()
            check(isUtf8Latin1(s.encodeToByteArray().map { it.toUByte() }))
            check(checkUtf8ForLatin1AndBidi(s.encodeToByteArray().map { it.toUByte() }) == Latin1Bidi.Latin1)
        }
    }

    @kotlin.test.Test
    public fun testIsUtf8Latin1Fail() {
        val len =
            if (false) {
                32
            } else {
                256
            }
        // Miri is too slow
        val src: Vec<UShort, Global> = Vec.withCapacity(len.toInt())
        src.resize(len, 0)
        for (i in 0 until src.len()) {
            src.set(i, i.toUShort())
        }
        for (i1 in 0 until src.len()) {
            val tail = src.asSlice().subList(i1, src.len())
            for (j in 0 until tail.size) {
                tail[j] = (0x100u.toUShort() + j.toUShort()).toUShort()
                val s = RustAllocString.fromUtf16(tail).unwrap()
                check(!isUtf8Latin1(s.encodeToByteArray().map { it.toUByte() }))
                check(checkUtf8ForLatin1AndBidi(s.encodeToByteArray().map { it.toUByte() }) != Latin1Bidi.Latin1)
            }
        }
    }

    @kotlin.test.Test
    public fun testIsUtf8Latin1Invalid() {
        check(!isUtf8Latin1("Ã".encodeToByteArray().map { it.toUByte() }))
        check(!isUtf8Latin1("aÃ".encodeToByteArray().map { it.toUByte() }))
        check(!isUtf8Latin1("ÿ".encodeToByteArray().map { it.toUByte() }))
        check(!isUtf8Latin1("aÿ".encodeToByteArray().map { it.toUByte() }))
        check(!isUtf8Latin1("Ãÿ".encodeToByteArray().map { it.toUByte() }))
        check(!isUtf8Latin1("aÃÿ".encodeToByteArray().map { it.toUByte() }))
    }

    @kotlin.test.Test
    public fun testConvertUtf8ToUtf16() {
        val src = "abcdefghijklmnopqrstu💩v☃w¶xyzz"
        val dst: Vec<UShort, Global> = Vec.withCapacity(src.length + 1)
        dst.resize(src.length + 1, 0)
        val len = convertUtf8ToUtf16(src.encodeToByteArray().map { it.toUByte() }, dst.asSlice().toMutableList())
        dst.truncate(len)
        val reference: Vec<UShort, Global> = Vec.from(src.encodeUtf16().toList())
        check(dst == reference)
    }

    @kotlin.test.Test
    public fun testConvertStrToUtf16() {
        val src = "abcdefghijklmnopqrstu💩v☃w¶xyzz"
        val dst: Vec<UShort, Global> = Vec.withCapacity(src.length)
        dst.resize(src.length, 0)
        val len = convertStrToUtf16(src.asStr(), dst.asSlice().toMutableList())
        dst.truncate(len)
        val reference: Vec<UShort, Global> = Vec.from(src.encodeUtf16().toList())
        check(dst == reference)
    }

    @kotlin.test.Test
    public fun testConvertUtf16ToUtf8Partial() {
        val reference = "abcdefghijklmnopqrstu💩v☃w¶xyzz"
        val src: Vec<UShort, Global> = Vec.from(reference.encodeUtf16().toList())
        val dst: Vec<UByte, Global> = Vec.withCapacity(src.len() * 3 + 1)
        dst.resize(src.len() * 3 + 1, 0)
        val (read, written) = run { val subSlice1 = dst.asSlice().subList(0, 24).toMutableList(); try { convertUtf16ToUtf8Partial((src).asSlice(), subSlice1) } finally { for (subIdx1 in subSlice1.indices) dst.set(subIdx1, subSlice1[subIdx1]) } }
        val len = written + run { val subSlice1 = dst.asSlice().subList(written, dst.len()).toMutableList(); try { convertUtf16ToUtf8(((src).asSlice().subList(read, (src).len())), subSlice1) } finally { for (subIdx1 in subSlice1.indices) dst.set((written) + subIdx1, subSlice1[subIdx1]) } }
        dst.truncate(len)
        check(dst.asSlice() == reference.encodeToByteArray().map { it.toUByte() })
    }

    @kotlin.test.Test
    public fun testConvertUtf16ToUtf8() {
        val reference = "abcdefghijklmnopqrstu💩v☃w¶xyzz"
        val src: Vec<UShort, Global> = Vec.from(reference.encodeUtf16().toList())
        val dst: Vec<UByte, Global> = Vec.withCapacity(src.len() * 3 + 1)
        dst.resize(src.len() * 3 + 1, 0)
        val len = convertUtf16ToUtf8((src).asSlice(), dst.asSlice().toMutableList())
        dst.truncate(len)
        check(dst.asSlice() == reference.encodeToByteArray().map { it.toUByte() })
    }

    @kotlin.test.Test
    public fun testConvertLatin1ToUtf16() {
        val src: Vec<UByte, Global> = Vec.withCapacity(256)
        src.resize(256, 0)
        val reference: Vec<UShort, Global> = Vec.withCapacity(256)
        reference.resize(256, 0)
        for (i in 0 until 256) {
            src.set(i, i.toUByte())
            reference.set(i, i.toUShort())
        }
        val dst: Vec<UShort, Global> = Vec.withCapacity(src.len())
        dst.resize(src.len(), 0)
        convertLatin1ToUtf16((src).asSlice(), dst.asSlice().toMutableList())
        check(dst == reference)
    }

    @kotlin.test.Test
    public fun testConvertLatin1ToUtf8Partial() {
        val dst = mutableListOf(0u.toUByte(), 2u.toUByte())
        val (read, written) = convertLatin1ToUtf8Partial("aÿ".encodeToByteArray().map { it.toUByte() }, dst.toMutableList())
        check(read == 1)
        check(written == 1)
    }

    @kotlin.test.Test
    public fun testConvertLatin1ToUtf8() {
        val src: Vec<UByte, Global> = Vec.withCapacity(256)
        src.resize(256, 0)
        val reference: Vec<UShort, Global> = Vec.withCapacity(256)
        reference.resize(256, 0)
        for (i in 0 until 256) {
            src.set(i, i.toUByte())
            reference.set(i, i.toUShort())
        }
        val s = RustAllocString.fromUtf16((reference).asSlice()).unwrap()
        val dst: Vec<UByte, Global> = Vec.withCapacity(src.len() * 2)
        dst.resize(src.len() * 2, 0)
        val len = convertLatin1ToUtf8((src).asSlice(), dst.asSlice().toMutableList())
        dst.truncate(len)
        check((dst).asSlice() == s.encodeToByteArray().map { it.toUByte() })
    }

    @kotlin.test.Test
    public fun testConvertUtf8ToLatin1Lossy() {
        val reference: Vec<UByte, Global> = Vec.withCapacity(256)
        reference.resize(256, 0)
        val src16: Vec<UShort, Global> = Vec.withCapacity(256)
        src16.resize(256, 0)
        for (i in 0 until 256) {
            src16.set(i, i.toUShort())
            reference.set(i, i.toUByte())
        }
        val src = RustAllocString.fromUtf16((src16).asSlice()).unwrap()
        val dst: Vec<UByte, Global> = Vec.withCapacity(src.len())
        dst.resize(src.len(), 0)
        val len = convertUtf8ToLatin1Lossy(src.encodeToByteArray().map { it.toUByte() }, dst.asSlice().toMutableList())
        dst.truncate(len)
        check(dst == reference)
    }

    @kotlin.test.Test
    public fun testConvertUtf8ToLatin1LossyPanics() {
        kotlin.test.assertFails(block = fun() {
            val dst = MutableList(16) { 0u.toUByte() }
            convertUtf8ToLatin1Lossy("Ā".encodeToByteArray().map { it.toUByte() }, dst.toMutableList())
        })
    }

    @kotlin.test.Test
    public fun testConvertUtf16ToLatin1Lossy() {
        val src: Vec<UShort, Global> = Vec.withCapacity(256)
        src.resize(256, 0)
        val reference: Vec<UByte, Global> = Vec.withCapacity(256)
        reference.resize(256, 0)
        for (i in 0 until 256) {
            src.set(i, i.toUShort())
            reference.set(i, i.toUByte())
        }
        val dst: Vec<UByte, Global> = Vec.withCapacity(src.len())
        dst.resize(src.len(), 0)
        convertUtf16ToLatin1Lossy((src).asSlice(), dst.asSlice().toMutableList())
        check(dst == reference)
    }

    // @shouldPanic
    @kotlin.test.Test
    public fun testConvertUtf16ToLatin1LossyPanics() {
        val dst = MutableList(16) { 0u.toUByte() }
        convertUtf16ToLatin1Lossy(listOf(0x0100u.toUShort()), dst.toMutableList())
    }

    @kotlin.test.Test
    public fun testUtf16ValidUpTo() {
        val valid = Vec.from(listOf(0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0x2603u.toUShort(), 0xD83Du.toUShort(), 0xDCA9u.toUShort(), 0x00B6u.toUShort()))
        check(utf16ValidUpTo((valid).asSlice()) == 16)
        val loneHigh = Vec.from(listOf(0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0x2603u.toUShort(), 0xD83Du.toUShort(), 0x00B6u.toUShort()))
        check(utf16ValidUpTo((loneHigh).asSlice()) == 14)
        val loneLow = Vec.from(listOf(0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0x2603u.toUShort(), 0xDCA9u.toUShort(), 0x00B6u.toUShort()))
        check(utf16ValidUpTo((loneLow).asSlice()) == 14)
        val loneHighAtEnd = Vec.from(listOf(0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0x2603u.toUShort(), 0x00B6u.toUShort(), 0xD83Du.toUShort()))
        check(utf16ValidUpTo((loneHighAtEnd).asSlice()) == 15)
    }

    @kotlin.test.Test
    public fun testEnsureUtf16Validity() {
        val src = Vec.from(listOf(0u.toUShort(), 0xD83Du.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0xD83Du.toUShort(), 0xDCA9u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0xDCA9u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort()))
        val reference = Vec.from(listOf(0u.toUShort(), 0xFFFDu.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0xD83Du.toUShort(), 0xDCA9u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0xFFFDu.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort(), 0u.toUShort()))
        ensureUtf16Validity(src.asSlice().toMutableList())
        check(src == reference)
    }

    @kotlin.test.Test
    public fun testIsCharBidi() {
        check(!isCharBidi('a'))
        check(!isCharBidi('\u03b1'))
        check(!isCharBidi('\u3041'))
        check(!isCharBidi(0x1f4a9))
        check(!isCharBidi('\ufe00'))
        check(!isCharBidi('\u202c'))
        check(!isCharBidi('\ufeff'))
        check(isCharBidi('\u0590'))
        check(isCharBidi('\u08ff'))
        check(isCharBidi('\u061c'))
        check(isCharBidi('\ufb50'))
        check(isCharBidi('\ufdff'))
        check(isCharBidi('\ufe70'))
        check(isCharBidi('\ufefe'))
        check(isCharBidi('\u200f'))
        check(isCharBidi('\u202b'))
        check(isCharBidi('\u202e'))
        check(isCharBidi('\u2067'))
        check(isCharBidi(0x10800))
        check(isCharBidi(0x10fff))
        check(isCharBidi(0x1e800))
        check(isCharBidi(0x1efff))
    }

    @kotlin.test.Test
    public fun testIsUtf16CodeUnitBidi() {
        check(!isUtf16CodeUnitBidi(0x0062u.toUShort()))
        check(!isUtf16CodeUnitBidi(0x03B1u.toUShort()))
        check(!isUtf16CodeUnitBidi(0x3041u.toUShort()))
        check(!isUtf16CodeUnitBidi(0xD801u.toUShort()))
        check(!isUtf16CodeUnitBidi(0xFE00u.toUShort()))
        check(!isUtf16CodeUnitBidi(0x202Cu.toUShort()))
        check(!isUtf16CodeUnitBidi(0xFEFFu.toUShort()))
        check(isUtf16CodeUnitBidi(0x0590u.toUShort()))
        check(isUtf16CodeUnitBidi(0x08FFu.toUShort()))
        check(isUtf16CodeUnitBidi(0x061Cu.toUShort()))
        check(isUtf16CodeUnitBidi(0xFB1Du.toUShort()))
        check(isUtf16CodeUnitBidi(0xFB50u.toUShort()))
        check(isUtf16CodeUnitBidi(0xFDFFu.toUShort()))
        check(isUtf16CodeUnitBidi(0xFE70u.toUShort()))
        check(isUtf16CodeUnitBidi(0xFEFEu.toUShort()))
        check(isUtf16CodeUnitBidi(0x200Fu.toUShort()))
        check(isUtf16CodeUnitBidi(0x202Bu.toUShort()))
        check(isUtf16CodeUnitBidi(0x202Eu.toUShort()))
        check(isUtf16CodeUnitBidi(0x2067u.toUShort()))
        check(isUtf16CodeUnitBidi(0xD802u.toUShort()))
        check(isUtf16CodeUnitBidi(0xD803u.toUShort()))
        check(isUtf16CodeUnitBidi(0xD83Au.toUShort()))
        check(isUtf16CodeUnitBidi(0xD83Bu.toUShort()))
    }

    @kotlin.test.Test
    public fun testIsStrBidi() {
        check(!isStrBidi("abcdefghijklmnopaabcdefghijklmnop"))
        check(!isStrBidi("abcdefghijklmnopαabcdefghijklmnop"))
        check(!isStrBidi("abcdefghijklmnopぁabcdefghijklmnop"))
        check(!isStrBidi("abcdefghijklmnop💩abcdefghijklmnop"))
        check(!isStrBidi("abcdefghijklmnop︀abcdefghijklmnop"))
        check(!isStrBidi("abcdefghijklmnop‬abcdefghijklmnop"))
        check(!isStrBidi("abcdefghijklmnop﻿abcdefghijklmnop"))
        check(isStrBidi("abcdefghijklmnop֐abcdefghijklmnop"))
        check(isStrBidi("abcdefghijklmnopࣿabcdefghijklmnop"))
        check(isStrBidi("abcdefghijklmnop؜abcdefghijklmnop"))
        check(isStrBidi("abcdefghijklmnopﭐabcdefghijklmnop"))
        check(isStrBidi("abcdefghijklmnop﷿abcdefghijklmnop"))
        check(isStrBidi("abcdefghijklmnopﹰabcdefghijklmnop"))
        check(isStrBidi("abcdefghijklmnop﻾abcdefghijklmnop"))
        check(isStrBidi("abcdefghijklmnop‏abcdefghijklmnop"))
        check(isStrBidi("abcdefghijklmnop‫abcdefghijklmnop"))
        check(isStrBidi("abcdefghijklmnop‮abcdefghijklmnop"))
        check(isStrBidi("abcdefghijklmnop⁧abcdefghijklmnop"))
        check(isStrBidi("abcdefghijklmnop𐠀abcdefghijklmnop"))
        check(isStrBidi("abcdefghijklmnop𐿿abcdefghijklmnop"))
        check(isStrBidi("abcdefghijklmnop𞠀abcdefghijklmnop"))
        check(isStrBidi("abcdefghijklmnop𞿿abcdefghijklmnop"))
    }

    @kotlin.test.Test
    public fun testIsUtf8Bidi() {
        check(!isUtf8Bidi("abcdefghijklmnopaabcdefghijklmnop".encodeToByteArray().map { it.toUByte() }))
        check(!isUtf8Bidi("abcdefghijklmnopαabcdefghijklmnop".encodeToByteArray().map { it.toUByte() }))
        check(!isUtf8Bidi("abcdefghijklmnopぁabcdefghijklmnop".encodeToByteArray().map { it.toUByte() }))
        check(!isUtf8Bidi(("abcdefghijklmnop💩abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }))
        check(!isUtf8Bidi(("abcdefghijklmnop︀abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }))
        check(!isUtf8Bidi(("abcdefghijklmnop‬abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }))
        check(!isUtf8Bidi(("abcdefghijklmnop﻿abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }))
        check(isUtf8Bidi(("abcdefghijklmnop֐abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }))
        check(isUtf8Bidi(("abcdefghijklmnopࣿabcdefghijklmnop").encodeToByteArray().map { it.toUByte() }))
        check(isUtf8Bidi(("abcdefghijklmnop؜abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }))
        check(isUtf8Bidi("abcdefghijklmnopﭐabcdefghijklmnop".encodeToByteArray().map { it.toUByte() }))
        check(isUtf8Bidi(("abcdefghijklmnop﷿abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }))
        check(isUtf8Bidi("abcdefghijklmnopﹰabcdefghijklmnop".encodeToByteArray().map { it.toUByte() }))
        check(isUtf8Bidi(("abcdefghijklmnop﻾abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }))
        check(isUtf8Bidi(("abcdefghijklmnop‏abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }))
        check(isUtf8Bidi(("abcdefghijklmnop‫abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }))
        check(isUtf8Bidi(("abcdefghijklmnop‮abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }))
        check(isUtf8Bidi(("abcdefghijklmnop⁧abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }))
        check(isUtf8Bidi(("abcdefghijklmnop𐠀abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }))
        check(isUtf8Bidi(("abcdefghijklmnop𐿿abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }))
        check(isUtf8Bidi(("abcdefghijklmnop𞠀abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }))
        check(isUtf8Bidi(("abcdefghijklmnop𞿿abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }))
    }

    @kotlin.test.Test
    public fun testIsUtf16Bidi() {
        check(!isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x0062u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(!isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x03B1u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(!isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x3041u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(!isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xD801u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(!isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xFE00u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(!isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x202Cu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(!isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xFEFFu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x0590u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x08FFu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x061Cu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xFB1Du.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xFB50u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xFDFFu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xFE70u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xFEFEu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x200Fu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x202Bu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x202Eu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x2067u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xD802u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xD803u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xD83Au.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xD83Bu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
        check(isUtf16Bidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x0590u.toUShort(), 0x3041u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())))
    }

    @kotlin.test.Test
    public fun testCheckStrForLatin1AndBidi() {
        check(checkStrForLatin1AndBidi("abcdefghijklmnopaabcdefghijklmnop") != Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnopαabcdefghijklmnop") != Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnopぁabcdefghijklmnop") != Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnop💩abcdefghijklmnop") != Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnop︀abcdefghijklmnop") != Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnop‬abcdefghijklmnop") != Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnop﻿abcdefghijklmnop") != Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnop֐abcdefghijklmnop") == Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnopࣿabcdefghijklmnop") == Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnop؜abcdefghijklmnop") == Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnopﭐabcdefghijklmnop") == Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnop﷿abcdefghijklmnop") == Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnopﹰabcdefghijklmnop") == Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnop﻾abcdefghijklmnop") == Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnop‏abcdefghijklmnop") == Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnop‫abcdefghijklmnop") == Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnop‮abcdefghijklmnop") == Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnop⁧abcdefghijklmnop") == Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnop𐠀abcdefghijklmnop") == Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnop𐿿abcdefghijklmnop") == Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnop𞠀abcdefghijklmnop") == Latin1Bidi.Bidi)
        check(checkStrForLatin1AndBidi("abcdefghijklmnop𞿿abcdefghijklmnop") == Latin1Bidi.Bidi)
    }

    @kotlin.test.Test
    public fun testCheckUtf8ForLatin1AndBidi() {
        check(checkUtf8ForLatin1AndBidi("abcdefghijklmnopaabcdefghijklmnop".encodeToByteArray().map { it.toUByte() }) != Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi("abcdefghijklmnopαabcdefghijklmnop".encodeToByteArray().map { it.toUByte() }) != Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi("abcdefghijklmnopぁabcdefghijklmnop".encodeToByteArray().map { it.toUByte() }) != Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi(("abcdefghijklmnop💩abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }) != Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi(("abcdefghijklmnop︀abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }) != Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi(("abcdefghijklmnop‬abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }) != Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi(("abcdefghijklmnop﻿abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }) != Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi(("abcdefghijklmnop֐abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }) == Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi(("abcdefghijklmnopࣿabcdefghijklmnop").encodeToByteArray().map { it.toUByte() }) == Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi(("abcdefghijklmnop؜abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }) == Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi("abcdefghijklmnopﭐabcdefghijklmnop".encodeToByteArray().map { it.toUByte() }) == Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi(("abcdefghijklmnop﷿abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }) == Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi("abcdefghijklmnopﹰabcdefghijklmnop".encodeToByteArray().map { it.toUByte() }) == Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi(("abcdefghijklmnop﻾abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }) == Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi(("abcdefghijklmnop‏abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }) == Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi(("abcdefghijklmnop‫abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }) == Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi(("abcdefghijklmnop‮abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }) == Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi(("abcdefghijklmnop⁧abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }) == Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi(("abcdefghijklmnop𐠀abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }) == Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi(("abcdefghijklmnop𐿿abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }) == Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi(("abcdefghijklmnop𞠀abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }) == Latin1Bidi.Bidi)
        check(checkUtf8ForLatin1AndBidi(("abcdefghijklmnop𞿿abcdefghijklmnop").encodeToByteArray().map { it.toUByte() }) == Latin1Bidi.Bidi)
    }

    @kotlin.test.Test
    public fun testCheckUtf16ForLatin1AndBidi() {
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x0062u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) != Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x03B1u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) != Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x3041u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) != Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xD801u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) != Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xFE00u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) != Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x202Cu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) != Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xFEFFu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) != Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x0590u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) == Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x08FFu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) == Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x061Cu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) == Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xFB1Du.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) == Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xFB50u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) == Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xFDFFu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) == Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xFE70u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) == Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xFEFEu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) == Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x200Fu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) == Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x202Bu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) == Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x202Eu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) == Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x2067u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) == Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xD802u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) == Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xD803u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) == Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xD83Au.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) == Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0xD83Bu.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) == Latin1Bidi.Bidi)
        check(checkUtf16ForLatin1AndBidi(listOf(0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x0590u.toUShort(), 0x3041u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort())) == Latin1Bidi.Bidi)
    }

    // Miri is too slow
    @kotlin.test.Test
    public fun testIsCharBidiThoroughly() {
        for (i in 0u until 0xD800u) {
            val c: Char = fromU32(i)!!
            check(isCharBidi(c) == referenceIsCharBidi(c))
        }
        for (i1 in 0xE000u until 0x110000u) {
            val c1: Char = fromU32(i1)!!
            check(isCharBidi(c1) == referenceIsCharBidi(c1))
        }
    }

    // Miri is too slow
    @kotlin.test.Test
    public fun testIsUtf16CodeUnitBidiThoroughly() {
        for (i in 0u until 0x10000u) {
            val u = i.toUShort()
            check(isUtf16CodeUnitBidi(u) == referenceIsUtf16CodeUnitBidi(u))
        }
    }

    // Miri is too slow
    @kotlin.test.Test
    public fun testIsStrBidiThoroughly() {
        val buf = MutableList(4) { 0 }
        for (i in 0u until 0xD800u) {
            val c: Char = fromU32(i)!!
            check(isStrBidi(c.encodeUtf8(buf)) == referenceIsCharBidi(c))
        }
        for (i1 in 0xE000u until 0x110000u) {
            val c1: Char = fromU32(i1)!!
            check(isStrBidi(c1.encodeUtf8(buf)) == referenceIsCharBidi(c1))
        }
    }

    // Miri is too slow
    @kotlin.test.Test
    public fun testIsUtf8BidiThoroughly() {
        val buf = MutableList(8) { 0 }
        for (i in 0u until 0xD800u) {
            val c: Char = fromU32(i)!!
            val expect = referenceIsCharBidi(c)
            run {
                val len = run {
                    val bytes = c.encodeUtf8(buf).encodeToByteArray().map { it.toUByte() }
                    check(isUtf8Bidi(bytes) == expect)
                    bytes.size
                }
                run {
                    val tail = buf.subList(len, buf.size)
                    for (idx in tail.indices) {
                        tail[idx] = 0
                    }
                }
            }
            check(isUtf8Bidi(buf) == expect)
        }
        for (i1 in 0xE000u until 0x110000u) {
            val c1: Char = fromU32(i1)!!
            val expect1 = referenceIsCharBidi(c1)
            run {
                val len1 = run {
                    val bytes1 = c1.encodeUtf8(buf).encodeToByteArray().map { it.toUByte() }
                    check(isUtf8Bidi(bytes1) == expect1)
                    bytes1.size
                }
                run {
                    val tail1 = buf.subList(len1, buf.size)
                    for (idx1 in tail1.indices) {
                        tail1[idx1] = 0
                    }
                }
            }
            check(isUtf8Bidi(buf) == expect1)
        }
    }

    // Miri is too slow
    @kotlin.test.Test
    public fun testIsUtf16BidiThoroughly() {
        val buf = MutableList(32) { 0 }
        for (i in 0u until 0x10000u) {
            val u = i.toUShort()
            buf[15] = u
            check(isUtf16Bidi(buf) == referenceIsUtf16CodeUnitBidi(u))
        }
    }

    @kotlin.test.Test
    public fun testIsUtf8BidiEdgeCases() {
        check(!isUtf8Bidi("Õ¿a".encodeToByteArray().map { it.toUByte() }))
        check(!isUtf8Bidi("Öa".encodeToByteArray().map { it.toUByte() }))
        check(!isUtf8Bidi("abc".encodeToByteArray().map { it.toUByte() }))
        check(isUtf8Bidi("Õ¿Â".encodeToByteArray().map { it.toUByte() }))
        check(isUtf8Bidi("ÖÂ".encodeToByteArray().map { it.toUByte() }))
        check(isUtf8Bidi("abÂ".encodeToByteArray().map { it.toUByte() }))
    }

    @kotlin.test.Test
    public fun testDecodeLatin1() {
        when (val matchVal = decodeLatin1("ab".encodeToByteArray().map { it.toUByte() })) {
            is Cow.Borrowed -> {
                val (s) = matchVal
                check(s == "ab")
            }
            is Cow.Owned -> {
                error("Should have borrowed")
            }
        }
        check(decodeLatin1("aä".encodeToByteArray().map { it.toUByte() }) == "aä")
    }

    @kotlin.test.Test
    public fun testEncodeLatin1Lossy() {
        when (val matchVal = encodeLatin1Lossy("ab")) {
            is Cow.Borrowed -> {
                val (s) = matchVal
                check(s == "ab".encodeToByteArray())
            }
            is Cow.Owned -> {
                error("Should have borrowed")
            }
        }
        check(encodeLatin1Lossy("aä") == ("aä".encodeToByteArray()))
    }

    @kotlin.test.Test
    public fun testConvertUtf8ToUtf16WithoutReplacement() {
        val buf = UShortArray(5) { 0u.toUShort() }
        check(run { val subSlice1 = buf.slice(0 until 2).toMutableList(); try { convertUtf8ToUtf16WithoutReplacement("ab".encodeToByteArray().map { it.toUByte() }, subSlice1) } finally { for (subIdx1 in subSlice1.indices) buf[subIdx1] = subSlice1[subIdx1] } } == 2)
        check(buf[0] == (97u.toUByte()).toUShort())
        check(buf[1] == (98u.toUByte()).toUShort())
        check(buf[2] == 0u.toUShort())
        check(run { val subSlice1 = buf.slice(0 until 3).toMutableList(); try { convertUtf8ToUtf16WithoutReplacement("Ã¤c".encodeToByteArray().map { it.toUByte() }, subSlice1) } finally { for (subIdx1 in subSlice1.indices) buf[subIdx1] = subSlice1[subIdx1] } } == 2)
        check(buf[0] == 0xE4u.toUShort())
        check(buf[1] == (99u.toUByte()).toUShort())
        check(buf[2] == 0u.toUShort())
        check(run { val subSlice1 = buf.slice(0 until 3).toMutableList(); try { convertUtf8ToUtf16WithoutReplacement("â".encodeToByteArray().map { it.toUByte() }, subSlice1) } finally { for (subIdx1 in subSlice1.indices) buf[subIdx1] = subSlice1[subIdx1] } } == 1)
        check(buf[0] == 0x2603u.toUShort())
        check(buf[1] == (99u.toUByte()).toUShort())
        check(buf[2] == 0u.toUShort())
        check(run { val subSlice1 = buf.slice(0 until 4).toMutableList(); try { convertUtf8ToUtf16WithoutReplacement("âd".encodeToByteArray().map { it.toUByte() }, subSlice1) } finally { for (subIdx1 in subSlice1.indices) buf[subIdx1] = subSlice1[subIdx1] } } == 2)
        check(buf[0] == 0x2603u.toUShort())
        check(buf[1] == (100u.toUByte()).toUShort())
        check(buf[2] == 0u.toUShort())
        check(run { val subSlice1 = buf.slice(0 until 5).toMutableList(); try { convertUtf8ToUtf16WithoutReplacement("âÃ¤".encodeToByteArray().map { it.toUByte() }, subSlice1) } finally { for (subIdx1 in subSlice1.indices) buf[subIdx1] = subSlice1[subIdx1] } } == 2)
        check(buf[0] == 0x2603u.toUShort())
        check(buf[1] == 0xE4u.toUShort())
        check(buf[2] == 0u.toUShort())
        check(run { val subSlice1 = buf.slice(0 until 4).toMutableList(); try { convertUtf8ToUtf16WithoutReplacement("ð".encodeToByteArray().map { it.toUByte() }, subSlice1) } finally { for (subIdx1 in subSlice1.indices) buf[subIdx1] = subSlice1[subIdx1] } } == 2)
        check(buf[0] == 0xD83Du.toUShort())
        check(buf[1] == 0xDCCEu.toUShort())
        check(buf[2] == 0u.toUShort())
        check(run { val subSlice1 = buf.slice(0 until 5).toMutableList(); try { convertUtf8ToUtf16WithoutReplacement("ðe".encodeToByteArray().map { it.toUByte() }, subSlice1) } finally { for (subIdx1 in subSlice1.indices) buf[subIdx1] = subSlice1[subIdx1] } } == 3)
        check(buf[0] == 0xD83Du.toUShort())
        check(buf[1] == 0xDCCEu.toUShort())
        check(buf[2] == (101u.toUByte()).toUShort())
        check(run { val subSlice1 = buf.slice(0 until 5).toMutableList(); try { convertUtf8ToUtf16WithoutReplacement("ð".encodeToByteArray().map { it.toUByte() }, subSlice1) } finally { for (subIdx1 in subSlice1.indices) buf[subIdx1] = subSlice1[subIdx1] } } == null)
    }
}
