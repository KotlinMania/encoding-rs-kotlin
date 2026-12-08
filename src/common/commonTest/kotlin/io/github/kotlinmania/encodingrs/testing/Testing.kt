// port-lint: tests testing.rs
package io.github.kotlinmania.encodingrs.testing

import io.github.kotlinmania.encodingrs.CoderResult
import io.github.kotlinmania.encodingrs.DecoderResult
import io.github.kotlinmania.encodingrs.Encoding
import io.github.kotlinmania.encodingrs.UTF_8
import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.alloc.vec.withCapacity
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.slice.splitAt
import io.github.kotlinmania.rustlang.core.str.len

public fun decode(encoding: Encoding, bytes: List<UByte>, expect: String) {
    val vec = Vec.withCapacity(bytes.size + 32)
    val string = String.withCapacity(expect.length + 32)
    val range =
        if (false) {
            0 until 4
        } else {
            0 until 32
        }
    for (i in range) {
        vec.clear()
        string.clear()
        for (j in 0 until i) {
            val c = (0x40u.toUByte() + (j.toUByte())).toUByte()
            vec.push(c)
            string.push(c.toInt().toChar())
        }
        vec.extendFromSlice(bytes)
        string.pushStr(expect)
        decodeWithoutPaddingImpl(encoding, (vec).asSlice(), string, i)
    }
}

public fun decodeWithoutPadding(encoding: Encoding, bytes: List<UByte>, expect: String) {
    decodeWithoutPaddingImpl(encoding, bytes, expect, 0)
}

internal fun decodeWithoutPaddingImpl(encoding: Encoding, bytes: List<UByte>, expect: String, padding: Int) {
    decodeToUtf8Impl(encoding, bytes, expect, padding)
    decodeToUtf16Impl(encoding, bytes, (utf16FromUtf8(expect)).asSlice(), padding)
    decodeToString(encoding, bytes, expect)
}

public fun encode(encoding: Encoding, str: String, expect: List<UByte>) {
    val vec = Vec.withCapacity(expect.size + 32)
    val string = String.withCapacity(str.length + 32)
    val range =
        if (false) {
            0 until 4
        } else {
            0 until 32
        }
    for (i in range) {
        vec.clear()
        string.clear()
        for (j in 0 until i) {
            val c = (0x40u.toUByte() + (j.toUByte())).toUByte()
            vec.push(c)
            string.push(c.toInt().toChar())
        }
        vec.extendFromSlice(expect)
        string.pushStr(str)
        encodeWithoutPadding(encoding, string, (vec).asSlice())
    }
}

public fun encodeWithoutPadding(encoding: Encoding, string: String, expect: List<UByte>) {
    encodeFromUtf8(encoding, string, expect)
    encodeFromUtf16(encoding, (utf16FromUtf8(string)).asSlice(), expect)
    encodeToVec(encoding, string, expect)
}

public fun decodeToUtf16(encoding: Encoding, bytes: List<UByte>, expect: List<UShort>) {
    decodeToUtf16Impl(encoding, bytes, expect, 0)
}

public fun decodeToUtf16Impl(encoding: Encoding, bytes: List<UByte>, expect: List<UShort>, padding: Int) {
    for (i in padding until bytes.size) {
        val (head, tail) = bytes.splitAt(i)
        decodeToUtf16WithBoundary(encoding, head, tail, expect)
    }
}

public fun decodeToUtf16WithBoundary(encoding: Encoding, head: List<UByte>, tail: List<UByte>, expect: List<UShort>) {
    val decoder = encoding.newDecoder()
    val dest: Vec<UShort, Global> = Vec.withCapacity(decoder.maxUtf16BufferLength(head.size + tail.size)!!)
    val capacity = dest.capacity()
    dest.resize(capacity, 0u.toUShort())
    var totalRead = 0
    var totalWritten = 0
    run {
        val tupleVal = decoder.decodeToUtf16(head, dest, false)
        val complete = tupleVal[0] as CoderResult
        val read = tupleVal[1] as Int
        val written = tupleVal[2] as Int
        when (complete) {
            CoderResult.InputEmpty -> {}
            CoderResult.OutputFull -> {
                error("unreachable")
            }
        }
        totalRead += read
        totalWritten += written
    }
    run {
        val tupleVal1 = run { val subSlice1 = dest.asSlice().subList(totalWritten, dest.len()).toMutableList(); try { decoder.decodeToUtf16(tail, subSlice1, true) } finally { for (subIdx1 in subSlice1.indices) dest.set((totalWritten) + subIdx1, subSlice1[subIdx1]) } }
        val complete1 = tupleVal1[0] as CoderResult
        val read1 = tupleVal1[1] as Int
        val written1 = tupleVal1[2] as Int
        when (complete1) {
            CoderResult.InputEmpty -> {}
            CoderResult.OutputFull -> {
                error("unreachable")
            }
        }
        totalRead += read1
        totalWritten += written1
    }
    check(totalRead == head.size + tail.size)
    check(totalWritten == expect.size)
    dest.truncate(totalWritten)
    check((dest).asSlice() == expect)
}

public fun decodeToUtf8(encoding: Encoding, bytes: List<UByte>, expect: String) {
    decodeToUtf8Impl(encoding, bytes, expect, 0)
}

public fun decodeToUtf8Impl(encoding: Encoding, bytes: List<UByte>, expect: String, padding: Int) {
    for (i in padding until bytes.size) {
        val (head, tail) = bytes.splitAt(i)
        decodeToUtf8WithBoundary(encoding, head, tail, expect)
    }
}

public fun decodeToUtf8WithBoundary(encoding: Encoding, head: List<UByte>, tail: List<UByte>, expect: String) {
    val decoder = encoding.newDecoder()
    val dest: Vec<UByte, Global> = Vec.withCapacity(decoder.maxUtf8BufferLength(head.size + tail.size)!!)
    val capacity = dest.capacity()
    dest.resize(capacity, 0u.toUByte())
    var totalRead = 0
    var totalWritten = 0
    run {
        val tupleVal = decoder.decodeToUtf8(head, dest, false)
        val complete = tupleVal[0] as CoderResult
        val read = tupleVal[1] as Int
        val written = tupleVal[2] as Int
        when (complete) {
            CoderResult.InputEmpty -> {}
            CoderResult.OutputFull -> {
                error("unreachable")
            }
        }
        totalRead += read
        totalWritten += written
    }
    run {
        val tupleVal1 = run { val subSlice1 = dest.asSlice().subList(totalWritten, dest.len()).toMutableList(); try { decoder.decodeToUtf8(tail, subSlice1, true) } finally { for (subIdx1 in subSlice1.indices) dest.set((totalWritten) + subIdx1, subSlice1[subIdx1]) } }
        val complete1 = tupleVal1[0] as CoderResult
        val read1 = tupleVal1[1] as Int
        val written1 = tupleVal1[2] as Int
        when (complete1) {
            CoderResult.InputEmpty -> {}
            CoderResult.OutputFull -> {
                error("unreachable")
            }
        }
        totalRead += read1
        totalWritten += written1
    }
    check(totalRead == head.size + tail.size)
    check(totalWritten == expect.length)
    dest.truncate(totalWritten)
    check((dest).asSlice() == expect.encodeToByteArray().map { it.toUByte() })
}

public fun decodeToString(encoding: Encoding, bytes: List<UByte>, expect: String) {
    val (cow, _, _) = encoding.decode(bytes)
    check(cow == expect)
}

public fun encodeFromUtf8(encoding: Encoding, string: String, expect: List<UByte>) {
    val encoder = encoding.newEncoder()
    val dest: Vec<UByte, Global> = Vec.withCapacity(10 * (string.length + 1))
    // 10 is replacement worst case
    val capacity = dest.capacity()
    dest.resize(capacity, 0u.toUByte())
    val tupleVal = encoder.encodeFromUtf8(string, dest, true)
    val complete = tupleVal[0] as CoderResult
    val read = tupleVal[1] as Int
    val written = tupleVal[2] as Int
    when (complete) {
        CoderResult.InputEmpty -> {}
        CoderResult.OutputFull -> {
            error("unreachable")
        }
    }
    check(read == string.length)
    check(written == expect.size)
    dest.truncate(written)
    check((dest).asSlice() == expect)
}

public fun encodeFromUtf16(encoding: Encoding, string: List<UShort>, expect: List<UByte>) {
    val encoder = encoding.newEncoder()
    val dest: Vec<UByte, Global> = Vec.withCapacity(10 * (string.size + 1))
    // 10 is replacement worst case
    val capacity = dest.capacity()
    dest.resize(capacity, 0u.toUByte())
    val tupleVal = encoder.encodeFromUtf16(string, dest, true)
    val complete = tupleVal[0] as CoderResult
    val read = tupleVal[1] as Int
    val written = tupleVal[2] as Int
    when (complete) {
        CoderResult.InputEmpty -> {}
        CoderResult.OutputFull -> {
            error("unreachable")
        }
    }
    check(read == string.size)
    // assertEq(written, expect.len());
    dest.truncate(written)
    check((dest).asSlice() == expect)
}

public fun encodeToVec(encoding: Encoding, string: String, expect: List<UByte>) {
    val (cow, _, _) = encoding.encode(string)
    check(cow == expect)
}

public fun utf16FromUtf8(string: String): Vec<UShort, Global> {
    val decoder = UTF_8.newDecoderWithoutBomHandling()
    val vec = Vec.withCapacity<UShort>(decoder.maxUtf16BufferLength(string.length)!!)
    val capacity = vec.capacity()
    vec.resize(capacity, 0)
    val (result, read, written) = decoder.decodeToUtf16WithoutReplacement(string.encodeToByteArray().map { it.toUByte() }, vec.asSlice(), true)
    return when (result) {
        DecoderResult.InputEmpty -> {
            check(read == string.length)
            vec.resize(written, 0)
            vec
        }
        is DecoderResult.Malformed -> error("Malformed")
        DecoderResult.OutputFull -> error("Output full")
    }
}
