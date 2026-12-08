// port-lint: source handles.rs
package io.github.kotlinmania.encodingrs.handles

import io.github.kotlinmania.encodingrs.DecoderResult
import io.github.kotlinmania.encodingrs.EncoderResult
import io.github.kotlinmania.encodingrs.ascii.asciiToAscii
import io.github.kotlinmania.encodingrs.ascii.asciiToBasicLatin
import io.github.kotlinmania.encodingrs.ascii.basicLatinToAscii
import io.github.kotlinmania.encodingrs.inRange16
import io.github.kotlinmania.encodingrs.utf8.convertUtf8ToUtf16UpToInvalid
import io.github.kotlinmania.encodingrs.utf8.utf8ValidUpTo
import io.github.kotlinmania.rustlang.core.char.fromU32Unchecked
import io.github.kotlinmania.rustlang.core.cmp.min
import io.github.kotlinmania.rustlang.core.convert.num.from
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.TypeLayout
import io.github.kotlinmania.rustlang.core.mem.maybeuninit.MaybeUninit
import io.github.kotlinmania.rustlang.core.mem.mutPtrFromRustCast
import io.github.kotlinmania.rustlang.core.num.swapBytes
import io.github.kotlinmania.rustlang.core.num.wrappingSub
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.constptr.add
import io.github.kotlinmania.rustlang.core.ptr.constptr.len
import io.github.kotlinmania.rustlang.core.ptr.constptr.read
import io.github.kotlinmania.rustlang.core.ptr.constptr.wrappingSub
import io.github.kotlinmania.rustlang.core.ptr.copyNonoverlapping
import io.github.kotlinmania.rustlang.core.ptr.mutptr.add
import io.github.kotlinmania.rustlang.core.ptr.mutptr.len
import io.github.kotlinmania.rustlang.core.ptr.mutptr.read
import io.github.kotlinmania.rustlang.core.ptr.mutptr.wrappingSub
import io.github.kotlinmania.rustlang.core.slice.asMutPtr
import io.github.kotlinmania.rustlang.core.slice.asPtr
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

// This module provides structs that use scopes to couple bounds checking
// and space availability checking and detaching those from actual slice
// reading/writing.
//
// At present, the internals of the implementation are safe code, so the
// bound checks currently also happen on read/write. Once this code works,
// the plan is to replace the internals with unchecked code that omits the
// bound check at the read/write time.

public sealed class Space<T> {
    public data class Available<T>(public var value: T) : Space<T>()
    public data class Full<T>(public var value: Int) : Space<T>()
}

public sealed class CopyAsciiResult<T, U> {
    public data class Stop<T, U>(public var value: T) : CopyAsciiResult<T, U>()
    public data class GoOn<T, U>(public var value: U) : CopyAsciiResult<T, U>()
}

public sealed class NonAscii {
    public data class BmpExclAscii(public var value: UShort) : NonAscii()
    public data class Astral(public var value: Char) : NonAscii()
}

public sealed class Unicode {
    public data class Ascii(public var value: UByte) : Unicode()
    public data class NonAscii(public var value: io.github.kotlinmania.encodingrs.handles.NonAscii) : Unicode()
}

// Start UTF-16LE/BE fast path
public interface Endian {
    public val OPPOSITE_ENDIAN: Boolean
}

public open class BigEndian : Endian {
    public override val OPPOSITE_ENDIAN: Boolean
        get() = Companion.OPPOSITE_ENDIAN

    public companion object {
        public fun typeLayout(): TypeLayout<BigEndian> =
            object : TypeLayout<BigEndian> {
                override val alignBytes: Long = 1L
                override val sizeBytes: Long = 0L
                override fun readNative(addr: Long): BigEndian =
                    BigEndian()
                override fun writeNative(addr: Long, value: BigEndian) {
                }
                override fun readBytes(buf: ByteArray, offset: Int): BigEndian =
                    BigEndian()
                override fun writeBytes(buf: ByteArray, offset: Int, value: BigEndian) {
                }
            }

        public val OPPOSITE_ENDIAN: Boolean = true
    }
}

public open class LittleEndian : Endian {
    public override val OPPOSITE_ENDIAN: Boolean
        get() = Companion.OPPOSITE_ENDIAN

    public companion object {
        public fun typeLayout(): TypeLayout<LittleEndian> =
            object : TypeLayout<LittleEndian> {
                override val alignBytes: Long = 1L
                override val sizeBytes: Long = 0L
                override fun readNative(addr: Long): LittleEndian =
                    LittleEndian()
                override fun writeNative(addr: Long, value: LittleEndian) {
                }
                override fun readBytes(buf: ByteArray, offset: Int): LittleEndian =
                    LittleEndian()
                override fun writeBytes(buf: ByteArray, offset: Int, value: LittleEndian) {
                }
            }

        public val OPPOSITE_ENDIAN: Boolean = false
    }
}

public open class UnalignedU16Slice internal constructor(
    ptrCtorArg: ConstPtr,
    internal var len: Int,
) {
    // Safety invariant: ptr must be valid for reading 2*len bytes
    public var ptr: ConstPtr = ptrCtorArg
        internal set

    public open fun clone(): UnalignedU16Slice = UnalignedU16Slice(ptr, len)

    public open fun trimLast() {
        check(this.len > 0)
        // Safety: invariant upheld here: a slice is still valid with a shorter len
        this.len -= 1
    }

    public open fun at(i: Int): UShort {
        check(i < this.len)
        return run {
            val u: MaybeUninit<UShort> = MaybeUninit.uninit(PrimitiveLayouts.U16)
            // Safety: i is at most len - 1, which works here
            copyNonoverlapping<UByte>(this.ptr.add(i * 2, PrimitiveLayouts.U8), mutPtrFromRustCast(u.asMutPtr()), 2, typeLayoutT = PrimitiveLayouts.U8)
            // Safety: valid read above lets us do this
            u.assumeInit()
        }
    }

    public open fun len(): Int = this.len

    public open fun tail(from: Int): UnalignedU16Slice {
        // Note the return value should be restricted not to
        // outlive self.
        check(from <= this.len)
        // Safety: This upholds the same invariant: `from` is in bounds and we're returning a shorter slice
        return UnalignedU16Slice.new(this.ptr.add(from * 2, PrimitiveLayouts.U8), this.len - from)
    }

    public open fun <E> copyBmpTo(other: MutableList<UShort>, oppositeEndianEVal: Boolean = false): Pair<UShort, Int>? {
        check(this.len <= other.size)
        for ((i, target) in other.mapIndexed { index, item -> Pair(index, item) }.take(this.len)) {
            val unit = swapIfOppositeEndian<E>(this.at(i), oppositeEndianEVal)
            target = unit
            if (inRange16(unit, 0xD800u.toUShort(), 0xE000u.toUShort())) {
                return Pair(unit, i)
            }
        }
        return null
    }

    public companion object {
        public fun typeLayout(): TypeLayout<UnalignedU16Slice> =
            object : TypeLayout<UnalignedU16Slice> {
                override val alignBytes: Long = 8L
                override val sizeBytes: Long = 16L
                override fun readNative(addr: Long): UnalignedU16Slice =
                    UnalignedU16Slice(
                        (PrimitiveLayouts.constPtrLayout(64)).readNative(addr),
                        (PrimitiveLayouts.USIZE32).readNative(addr + 8L),
                    )
                override fun writeNative(addr: Long, value: UnalignedU16Slice) {
                    (PrimitiveLayouts.constPtrLayout(64)).writeNative(addr, value.ptr)
                    (PrimitiveLayouts.USIZE32).writeNative(addr + 8L, value.len)
                }
                override fun readBytes(buf: ByteArray, offset: Int): UnalignedU16Slice =
                    UnalignedU16Slice(
                        (PrimitiveLayouts.constPtrLayout(64)).readBytes(buf, offset),
                        (PrimitiveLayouts.USIZE32).readBytes(buf, offset + 8),
                    )
                override fun writeBytes(buf: ByteArray, offset: Int, value: UnalignedU16Slice) {
                    (PrimitiveLayouts.constPtrLayout(64)).writeBytes(buf, offset, value.ptr)
                    (PrimitiveLayouts.USIZE32).writeBytes(buf, offset + 8, value.len)
                }
            }

        public operator fun invoke(
            ptr: ConstPtr,
            len: Int,
        ): UnalignedU16Slice = UnalignedU16Slice(
            ptrCtorArg = ptr,
            len = len,
        )

        /**
         * Safety: ptr must be valid for reading 2*len bytes
         */
        public fun new(ptr: ConstPtr, len: Int): UnalignedU16Slice {
            // Safety: field invariant passed up to caller here
            return UnalignedU16Slice(ptr = ptr, len = len)
        }
    }
}

internal fun <E> copyUnalignedBasicLatinToAsciiAlu(src: UnalignedU16Slice, dst: MutableList<UByte>, offset: Int, oppositeEndianEVal: Boolean = false): CopyAsciiResult<Int, Pair<UShort, Int>> {
    val len = min(src.len(), dst.size)
    var i = 0
    while (true) {
        if (i == len) {
            return CopyAsciiResult.Stop(i + offset)
        }
        val unit = swapIfOppositeEndian<E>(src.at(i), oppositeEndianEVal)
        if (unit > 0x7Fu.toUShort()) {
            return CopyAsciiResult.GoOn(Pair(unit, i + offset))
        }
        dst[i] = unit.toUByte()
        i += 1
    }
}

internal fun <E> swapIfOppositeEndian(unit: UShort, oppositeEndianEVal: Boolean = false): UShort =
    if (oppositeEndianEVal) {
        unit.swapBytes()
    } else {
        unit
    }

internal fun <E> copyUnalignedBasicLatinToAscii(src: UnalignedU16Slice, dst: MutableList<UByte>, oppositeEndianEVal: Boolean = false): CopyAsciiResult<Int, Pair<UShort, Int>> = copyUnalignedBasicLatinToAsciiAlu<E>(src, dst, 0, oppositeEndianEVal)

internal fun <E> convertUnalignedUtf16ToUtf8(src: UnalignedU16Slice, dst: MutableList<UByte>, oppositeEndianEVal: Boolean = false): Triple<Int, Int, Boolean> {
    if (dst.size < 4) {
        return Triple(0, 0, false)
    }
    var srcPos = 0
    var dstPos = 0
    val srcLen = src.len()
    val dstLenMinusThree = dst.size - 3
    while (true) {
        var nonAscii =
            when (val matchVal = copyUnalignedBasicLatinToAscii<E>(src.tail(srcPos), dst.subList(dstPos, dst.size), oppositeEndianEVal)) {
                is CopyAsciiResult.GoOn -> {
                    val unit = matchVal.value.first
                    val readWritten = matchVal.value.second
                    srcPos += readWritten
                    dstPos += readWritten
                    unit
                }
                is CopyAsciiResult.Stop -> {
                    val (readWritten1) = matchVal
                    return Triple(srcPos + readWritten1, dstPos + readWritten1, false)
                }
            }
        if (dstPos >= dstLenMinusThree) {
            break
        }
        // We have enough destination space to commit to
        // having read `nonAscii`.
        srcPos += 1
        while (true) {
            val nonAsciiMinusSurrogateStart = nonAscii.wrappingSub(0xD800)
            if (nonAsciiMinusSurrogateStart > (0xDFFF - 0xD800)) {
                if (nonAscii < 0x800) {
                    dst[dstPos] = ((nonAscii shr 6) or 0xC0).toUByte()
                    dstPos += 1
                    dst[dstPos] = ((nonAscii and 0x3F) or 0x80).toUByte()
                    dstPos += 1
                } else {
                    dst[dstPos] = ((nonAscii shr 12) or 0xE0).toUByte()
                    dstPos += 1
                    dst[dstPos] = (((nonAscii and 0xFC0) shr 6) or 0x80).toUByte()
                    dstPos += 1
                    dst[dstPos] = ((nonAscii and 0x3F) or 0x80).toUByte()
                    dstPos += 1
                }
            } else if (nonAsciiMinusSurrogateStart <= (0xDBFF - 0xD800)) {
                // high surrogate
                if (srcPos < srcLen) {
                    val second = swapIfOppositeEndian<E>(src.at(srcPos), oppositeEndianEVal)
                    val secondMinusLowSurrogateStart = second.wrappingSub(0xDC00u.toUShort())
                    if (secondMinusLowSurrogateStart <= (0xDFFFu.toUShort() - 0xDC00u.toUShort())) {
                        // The next code unit is a low surrogate. Advance position.
                        srcPos += 1
                        val point = (UInt.from(nonAscii) shl 10) + second.toUInt() - (((0xD800u shl 10) - 0x10000u) + 0xDC00u)
                        dst[dstPos] = ((point shr 18) or 0xF0u).toUByte()
                        dstPos += 1
                        dst[dstPos] = (((point and 0x3F000u) shr 12) or 0x80u).toUByte()
                        dstPos += 1
                        dst[dstPos] = (((point and 0xFC0u) shr 6) or 0x80u).toUByte()
                        dstPos += 1
                        dst[dstPos] = ((point and 0x3Fu) or 0x80u).toUByte()
                        dstPos += 1
                    } else {
                        // The next code unit is not a low surrogate. Don't advance
                        // position and treat the high surrogate as unpaired.
                        return Triple(srcPos, dstPos, true)
                    }
                } else {
                    // Unpaired surrogate at the end of buffer
                    return Triple(srcPos, dstPos, true)
                }
            } else {
                // Unpaired low surrogate
                return Triple(srcPos, dstPos, true)
            }
            if (dstPos >= dstLenMinusThree || srcPos == srcLen) {
                break
            }
            val unit1 = swapIfOppositeEndian<E>(src.at(srcPos), oppositeEndianEVal)
            srcPos += 1
            if (unit1 > 0x7Fu.toUShort()) {
                nonAscii = unit1
                continue
            }
            dst[dstPos] = unit1.toUByte()
            dstPos += 1
            continue
        }
    }
    return Triple(srcPos, dstPos, false)
}

// Byte source
public open class ByteSource(
    public var slice: List<UByte>,
    public var pos: Int,
) {
    public open fun checkAvailable(): Space<ByteReadHandle> =
        if (this.pos < this.slice.size) {
            Space.Available(ByteReadHandle.new(this))
        } else {
            Space.Full(this.consumed())
        }

    public open fun read(): UByte {
        val ret = this.slice[this.pos]
        this.pos += 1
        return ret
    }

    public open fun unread(): Int {
        this.pos -= 1
        return this.pos
    }

    public open fun consumed(): Int = this.pos

    public companion object {
        public fun new(src: List<UByte>): ByteSource = ByteSource(slice = src, pos = 0)
    }
}

public open class ByteReadHandle(
    public var source: ByteSource,
) {
    public open fun read(): Pair<UByte, ByteUnreadHandle> {
        val byte = this.source.read()
        val handle = ByteUnreadHandle.new(this.source)
        return Pair(byte, handle)
    }

    public open fun consumed(): Int = this.source.consumed()

    public companion object {
        public fun new(src: ByteSource): ByteReadHandle = ByteReadHandle(source = src)
    }
}

public open class ByteUnreadHandle(
    public var source: ByteSource,
) {
    public open fun unread(): Int = this.source.unread()

    public open fun consumed(): Int = this.source.consumed()

    public open fun commit(): ByteSource = this.source

    public companion object {
        public fun new(src: ByteSource): ByteUnreadHandle = ByteUnreadHandle(source = src)
    }
}

// UTF-16 destination
public open class Utf16BmpHandle(
    public var dest: Utf16Destination,
) {
    public open fun written(): Int = this.dest.written()

    public open fun writeAscii(ascii: UByte): Utf16Destination {
        this.dest.writeAscii(ascii)
        return this.dest
    }

    public open fun writeBmp(bmp: UShort): Utf16Destination {
        this.dest.writeBmp(bmp)
        return this.dest
    }

    public open fun writeBmpExclAscii(bmp: UShort): Utf16Destination {
        this.dest.writeBmpExclAscii(bmp)
        return this.dest
    }

    public open fun writeMidBmp(bmp: UShort): Utf16Destination {
        this.dest.writeMidBmp(bmp)
        return this.dest
    }

    public open fun writeUpperBmp(bmp: UShort): Utf16Destination {
        this.dest.writeUpperBmp(bmp)
        return this.dest
    }

    public open fun commit(): Utf16Destination = this.dest

    public companion object {
        public fun new(dst: Utf16Destination): Utf16BmpHandle = Utf16BmpHandle(dest = dst)
    }
}

public open class Utf16AstralHandle(
    public var dest: Utf16Destination,
) {
    public open fun written(): Int = this.dest.written()

    public open fun writeAscii(ascii: UByte): Utf16Destination {
        this.dest.writeAscii(ascii)
        return this.dest
    }

    public open fun writeBmp(bmp: UShort): Utf16Destination {
        this.dest.writeBmp(bmp)
        return this.dest
    }

    public open fun writeBmpExclAscii(bmp: UShort): Utf16Destination {
        this.dest.writeBmpExclAscii(bmp)
        return this.dest
    }

    public open fun writeUpperBmp(bmp: UShort): Utf16Destination {
        this.dest.writeUpperBmp(bmp)
        return this.dest
    }

    public open fun writeAstral(astral: UInt): Utf16Destination {
        this.dest.writeAstral(astral)
        return this.dest
    }

    public open fun writeSurrogatePair(high: UShort, low: UShort): Utf16Destination {
        this.dest.writeSurrogatePair(high, low)
        return this.dest
    }

    public open fun writeBig5Combination(combined: UShort, combining: UShort): Utf16Destination {
        this.dest.writeBig5Combination(combined, combining)
        return this.dest
    }

    public open fun commit(): Utf16Destination = this.dest

    public companion object {
        public fun new(dst: Utf16Destination): Utf16AstralHandle = Utf16AstralHandle(dest = dst)
    }
}

public open class Utf16Destination(
    public var slice: MutableList<UShort>,
    public var pos: Int,
) {
    public open fun checkSpaceBmp(): Space<Utf16BmpHandle> =
        if (this.pos < this.slice.size) {
            Space.Available(Utf16BmpHandle.new(this))
        } else {
            Space.Full(this.written())
        }

    public open fun checkSpaceAstral(): Space<Utf16AstralHandle> =
        if (this.pos + 1 < this.slice.size) {
            Space.Available(Utf16AstralHandle.new(this))
        } else {
            Space.Full(this.written())
        }

    public open fun written(): Int = this.pos

    public open fun writeCodeUnit(u: UShort) {
        run {
            // OK, because we checked before handing out a handle.
            (this.slice[this.pos]) = u
        }
        this.pos += 1
    }

    public open fun writeAscii(ascii: UByte) {
        check(ascii < 0x80u.toUByte())
        this.writeCodeUnit(ascii.toUShort())
    }

    public open fun writeBmp(bmp: UShort) {
        this.writeCodeUnit(bmp)
    }

    public open fun writeBmpExclAscii(bmp: UShort) {
        check(bmp >= 0x80u.toUShort())
        this.writeCodeUnit(bmp)
    }

    public open fun writeMidBmp(bmp: UShort) {
        check(bmp >= 0x80u.toUShort())
        // Note
        this.writeCodeUnit(bmp)
    }

    public open fun writeUpperBmp(bmp: UShort) {
        check(bmp >= 0x80u.toUShort())
        this.writeCodeUnit(bmp)
    }

    public open fun writeAstral(astral: UInt) {
        check(astral > 0xFFFFu)
        check(astral <= 0x10FFFFu)
        this.writeCodeUnit((0xD7C0u + (astral shr 10)).toUShort())
        this.writeCodeUnit((0xDC00u + (astral and 0x3FFu)).toUShort())
    }

    public open fun writeSurrogatePair(high: UShort, low: UShort) {
        this.writeCodeUnit(high)
        this.writeCodeUnit(low)
    }

    public open fun writeBig5Combination(combined: UShort, combining: UShort) {
        this.writeBmpExclAscii(combined)
        this.writeBmpExclAscii(combining)
    }

    // Safety-usable invariant: CopyAsciiResult.GoOn will only contain bytes >=0x80
    public open fun copyAsciiFromCheckSpaceBmp(source: ByteSource): CopyAsciiResult<Triple<DecoderResult, Int, Int>, Pair<UByte, Utf16BmpHandle>> {
        val nonAsciiRet = run {
            val srcRemaining = ((source.slice).subList(source.pos, (source.slice).size))
            val dstRemaining = this.slice.subList(this.pos, this.slice.size)
            val (pending, length) =
                if (dstRemaining.size < srcRemaining.size) {
                    Pair(DecoderResult.OutputFull, dstRemaining.size)
                } else {
                    Pair(DecoderResult.InputEmpty, srcRemaining.size)
                }
            // Safety: This function is documented as needing valid pointers for src/dest and len, which
            // is true since we've passed the minumum length of the two
            when (val matchVal = asciiToBasicLatin(srcRemaining.asPtr(), dstRemaining.asMutPtr(), length)) {
                null -> {
                    source.pos += length
                    this.pos += length
                    return CopyAsciiResult.Stop(Triple(pending, source.pos, this.pos))
                }
                // Safety: the function is documented as returning bytes >=0x80 in the Some
                else -> {
                    val nonAscii = matchVal.first
                    val consumed = matchVal.second
                    source.pos += consumed
                    this.pos += consumed
                    source.pos += 1
                    // +1 for nonAscii
                    // Safety: non-ascii bubbled out here
                    nonAscii
                }
            }
        }
        // Safety: non-ascii returned here
        return CopyAsciiResult.GoOn(Pair(nonAsciiRet, Utf16BmpHandle.new(this)))
    }

    // Safety-usable invariant: CopyAsciiResult.GoOn will only contain bytes >=0x80
    public open fun copyAsciiFromCheckSpaceAstral(source: ByteSource): CopyAsciiResult<Triple<DecoderResult, Int, Int>, Pair<UByte, Utf16AstralHandle>> {
        val nonAsciiRet = run {
            val dstLen = this.slice.size
            val srcRemaining = ((source.slice).subList(source.pos, (source.slice).size))
            val dstRemaining = this.slice.subList(this.pos, this.slice.size)
            val (pending, length) =
                if (dstRemaining.size < srcRemaining.size) {
                    Pair(DecoderResult.OutputFull, dstRemaining.size)
                } else {
                    Pair(DecoderResult.InputEmpty, srcRemaining.size)
                }
            // Safety: This function is documented as needing valid pointers for src/dest and len, which
            // is true since we've passed the minumum length of the two
            when (val matchVal = asciiToBasicLatin(srcRemaining.asPtr(), dstRemaining.asMutPtr(), length)) {
                null -> {
                    source.pos += length
                    this.pos += length
                    return CopyAsciiResult.Stop(Triple(pending, source.pos, this.pos))
                }
                // Safety: the function is documented as returning bytes >=0x80 in the Some
                else -> {
                    val nonAscii = matchVal.first
                    val consumed = matchVal.second
                    source.pos += consumed
                    this.pos += consumed
                    if (this.pos + 1 < dstLen) {
                        source.pos += 1
                        // +1 for nonAscii
                        // Safety: non-ascii bubbled out here
                        nonAscii
                    } else {
                        return CopyAsciiResult.Stop(Triple(DecoderResult.OutputFull, source.pos, this.pos))
                    }
                }
            }
        }
        // Safety: non-ascii returned here
        return CopyAsciiResult.GoOn(Pair(nonAsciiRet, Utf16AstralHandle.new(this)))
    }

    public open fun copyUtf8UpToInvalidFrom(source: ByteSource) {
        val srcRemaining = ((source.slice).subList(source.pos, (source.slice).size))
        val dstRemaining = this.slice.subList(this.pos, this.slice.size)
        val (read, written) = convertUtf8ToUtf16UpToInvalid(srcRemaining, dstRemaining)
        source.pos += read
        this.pos += written
    }

    public open fun <E> copyUtf16From(source: ByteSource, oppositeEndianEVal: Boolean = false): Pair<Int, Int>? {
        val srcRemaining = ((source.slice).subList(source.pos, (source.slice).size))
        val dstRemaining = this.slice.subList(this.pos, this.slice.size)
        val srcUnaligned = UnalignedU16Slice.new(srcRemaining.asPtr(), min(srcRemaining.size / 2, dstRemaining.size))
        if (srcUnaligned.len() == 0) {
            return null
        }
        val lastUnit = swapIfOppositeEndian<E>(srcUnaligned.at(srcUnaligned.len() - 1), oppositeEndianEVal)
        if (inRange16(lastUnit, 0xD800u.toUShort(), 0xDC00u.toUShort())) {
            // Last code unit is a high surrogate. It might
            // legitimately form a pair later, so let's not
            // include it.
            srcUnaligned.trimLast()
        }
        var offset = 0
        while (true) {
            when (val matchVal = run {
                val srcLeft = srcUnaligned.tail(offset)
                val dstLeft = dstRemaining.subList(offset, srcUnaligned.len())
                srcLeft.copyBmpTo<E>(dstLeft, oppositeEndianEVal)
            }) {
                null -> {
                    source.pos += srcUnaligned.len() * 2
                    this.pos += srcUnaligned.len()
                    return null
                }
                else -> {
                    val surrogate = matchVal.first
                    val bmpLen = matchVal.second
                    offset += bmpLen
                    // surrogate has not been consumed yet
                    val secondPos = offset + 1
                    if (surrogate > 0xDBFFu.toUShort() || secondPos == srcUnaligned.len()) {
                        // Unpaired surrogate
                        source.pos += secondPos * 2
                        this.pos += offset
                        return Pair(source.pos, this.pos)
                    }
                    val second = swapIfOppositeEndian<E>(srcUnaligned.at(secondPos), oppositeEndianEVal)
                    if (!inRange16(second, 0xDC00u.toUShort(), 0xE000u.toUShort())) {
                        // Unpaired surrogate
                        source.pos += secondPos * 2
                        this.pos += offset
                        return Pair(source.pos, this.pos)
                    }
                    // `surrogate` was already speculatively written
                    dstRemaining[secondPos] = second
                    offset += 2
                    continue
                }
            }
        }
    }

    public companion object {
        public fun new(dst: MutableList<UShort>): Utf16Destination = Utf16Destination(slice = dst, pos = 0)
    }
}

// UTF-8 destination
public open class Utf8BmpHandle(
    public var dest: Utf8Destination,
) {
    public open fun written(): Int = this.dest.written()

    public open fun writeAscii(ascii: UByte): Utf8Destination {
        this.dest.writeAscii(ascii)
        return this.dest
    }

    public open fun writeBmp(bmp: UShort): Utf8Destination {
        this.dest.writeBmp(bmp)
        return this.dest
    }

    public open fun writeBmpExclAscii(bmp: UShort): Utf8Destination {
        this.dest.writeBmpExclAscii(bmp)
        return this.dest
    }

    public open fun writeMidBmp(bmp: UShort): Utf8Destination {
        this.dest.writeMidBmp(bmp)
        return this.dest
    }

    public open fun writeUpperBmp(bmp: UShort): Utf8Destination {
        this.dest.writeUpperBmp(bmp)
        return this.dest
    }

    public open fun commit(): Utf8Destination = this.dest

    public companion object {
        public fun new(dst: Utf8Destination): Utf8BmpHandle = Utf8BmpHandle(dest = dst)
    }
}

public open class Utf8AstralHandle(
    public var dest: Utf8Destination,
) {
    public open fun written(): Int = this.dest.written()

    public open fun writeAscii(ascii: UByte): Utf8Destination {
        this.dest.writeAscii(ascii)
        return this.dest
    }

    public open fun writeBmp(bmp: UShort): Utf8Destination {
        this.dest.writeBmp(bmp)
        return this.dest
    }

    public open fun writeBmpExclAscii(bmp: UShort): Utf8Destination {
        this.dest.writeBmpExclAscii(bmp)
        return this.dest
    }

    public open fun writeUpperBmp(bmp: UShort): Utf8Destination {
        this.dest.writeUpperBmp(bmp)
        return this.dest
    }

    public open fun writeAstral(astral: UInt): Utf8Destination {
        this.dest.writeAstral(astral)
        return this.dest
    }

    public open fun writeSurrogatePair(high: UShort, low: UShort): Utf8Destination {
        this.dest.writeSurrogatePair(high, low)
        return this.dest
    }

    public open fun writeBig5Combination(combined: UShort, combining: UShort): Utf8Destination {
        this.dest.writeBig5Combination(combined, combining)
        return this.dest
    }

    public open fun commit(): Utf8Destination = this.dest

    public companion object {
        public fun new(dst: Utf8Destination): Utf8AstralHandle = Utf8AstralHandle(dest = dst)
    }
}

public open class Utf8Destination(
    public var slice: MutableList<UByte>,
    public var pos: Int,
) {
    public open fun checkSpaceBmp(): Space<Utf8BmpHandle> =
        if (this.pos + 2 < this.slice.size) {
            Space.Available(Utf8BmpHandle.new(this))
        } else {
            Space.Full(this.written())
        }

    public open fun checkSpaceAstral(): Space<Utf8AstralHandle> =
        if (this.pos + 3 < this.slice.size) {
            Space.Available(Utf8AstralHandle.new(this))
        } else {
            Space.Full(this.written())
        }

    public open fun written(): Int = this.pos

    public open fun writeCodeUnit(u: UByte) {
        run {
            // OK, because we checked before handing out a handle.
            (this.slice[this.pos]) = u
        }
        this.pos += 1
    }

    public open fun writeAscii(ascii: UByte) {
        check(ascii < 0x80u.toUByte())
        this.writeCodeUnit(ascii)
    }

    public open fun writeBmp(bmp: UShort) {
        if (bmp < 0x80u.toUShort()) {
            this.writeAscii(bmp.toUByte())
        } else if (bmp < 0x800u.toUShort()) {
            this.writeMidBmp(bmp)
        } else {
            this.writeUpperBmp(bmp)
        }
    }

    public open fun writeMidBmp(midBmp: UShort) {
        check(midBmp >= 0x80u.toUShort())
        check(midBmp < 0x800u.toUShort())
        this.writeCodeUnit((((midBmp.toUInt() shr 6).toUShort()) or 0xC0u.toUShort()).toUByte())
        this.writeCodeUnit(((midBmp and 0x3Fu.toUShort()) or 0x80u.toUShort()).toUByte())
    }

    public open fun writeUpperBmp(upperBmp: UShort) {
        check(upperBmp >= 0x800u.toUShort())
        this.writeCodeUnit((((upperBmp.toUInt() shr 12).toUShort()) or 0xE0u.toUShort()).toUByte())
        this.writeCodeUnit(((((upperBmp and 0xFC0u.toUShort()).toUInt() shr 6).toUShort()) or 0x80u.toUShort()).toUByte())
        this.writeCodeUnit(((upperBmp and 0x3Fu.toUShort()) or 0x80u.toUShort()).toUByte())
    }

    public open fun writeBmpExclAscii(bmp: UShort) {
        if (bmp < 0x800u.toUShort()) {
            this.writeMidBmp(bmp)
        } else {
            this.writeUpperBmp(bmp)
        }
    }

    public open fun writeAstral(astral: UInt) {
        check(astral > 0xFFFFu)
        check(astral <= 0x10FFFFu)
        this.writeCodeUnit(((astral shr 18) or 0xF0u).toUByte())
        this.writeCodeUnit((((astral and 0x3F000u) shr 12) or 0x80u).toUByte())
        this.writeCodeUnit((((astral and 0xFC0u) shr 6) or 0x80u).toUByte())
        this.writeCodeUnit(((astral and 0x3Fu) or 0x80u).toUByte())
    }

    public open fun writeSurrogatePair(high: UShort, low: UShort) {
        this.writeAstral((high.toUInt() shl 10) + low.toUInt() - (((0xD800u shl 10) - 0x10000u) + 0xDC00u))
    }

    public open fun writeBig5Combination(combined: UShort, combining: UShort) {
        this.writeMidBmp(combined)
        this.writeMidBmp(combining)
    }

    public open fun copyAsciiFromCheckSpaceBmp(source: ByteSource): CopyAsciiResult<Triple<DecoderResult, Int, Int>, Pair<UByte, Utf8BmpHandle>> {
        val nonAsciiRet = run {
            val dstLen = this.slice.size
            val srcRemaining = ((source.slice).subList(source.pos, (source.slice).size))
            val dstRemaining = this.slice.subList(this.pos, this.slice.size)
            val (pending, length) =
                if (dstRemaining.size < srcRemaining.size) {
                    Pair(DecoderResult.OutputFull, dstRemaining.size)
                } else {
                    Pair(DecoderResult.InputEmpty, srcRemaining.size)
                }
            when (val matchVal = asciiToAscii(srcRemaining.asPtr(), dstRemaining.asMutPtr(), length)) {
                null -> {
                    source.pos += length
                    this.pos += length
                    return CopyAsciiResult.Stop(Triple(pending, source.pos, this.pos))
                }
                else -> {
                    val nonAscii = matchVal.first
                    val consumed = matchVal.second
                    source.pos += consumed
                    this.pos += consumed
                    if (this.pos + 2 < dstLen) {
                        source.pos += 1
                        // +1 for nonAscii
                        nonAscii
                    } else {
                        return CopyAsciiResult.Stop(Triple(DecoderResult.OutputFull, source.pos, this.pos))
                    }
                }
            }
        }
        return CopyAsciiResult.GoOn(Pair(nonAsciiRet, Utf8BmpHandle.new(this)))
    }

    public open fun copyAsciiFromCheckSpaceAstral(source: ByteSource): CopyAsciiResult<Triple<DecoderResult, Int, Int>, Pair<UByte, Utf8AstralHandle>> {
        val nonAsciiRet = run {
            val dstLen = this.slice.size
            val srcRemaining = ((source.slice).subList(source.pos, (source.slice).size))
            val dstRemaining = this.slice.subList(this.pos, this.slice.size)
            val (pending, length) =
                if (dstRemaining.size < srcRemaining.size) {
                    Pair(DecoderResult.OutputFull, dstRemaining.size)
                } else {
                    Pair(DecoderResult.InputEmpty, srcRemaining.size)
                }
            when (val matchVal = asciiToAscii(srcRemaining.asPtr(), dstRemaining.asMutPtr(), length)) {
                null -> {
                    source.pos += length
                    this.pos += length
                    return CopyAsciiResult.Stop(Triple(pending, source.pos, this.pos))
                }
                else -> {
                    val nonAscii = matchVal.first
                    val consumed = matchVal.second
                    source.pos += consumed
                    this.pos += consumed
                    if (this.pos + 3 < dstLen) {
                        source.pos += 1
                        // +1 for nonAscii
                        nonAscii
                    } else {
                        return CopyAsciiResult.Stop(Triple(DecoderResult.OutputFull, source.pos, this.pos))
                    }
                }
            }
        }
        return CopyAsciiResult.GoOn(Pair(nonAsciiRet, Utf8AstralHandle.new(this)))
    }

    public open fun copyUtf8UpToInvalidFrom(source: ByteSource) {
        val srcRemaining = ((source.slice).subList(source.pos, (source.slice).size))
        val dstRemaining = this.slice.subList(this.pos, this.slice.size)
        val minLen = min(srcRemaining.size, dstRemaining.size)
        // Validate first, then memcpy to let memcpy do its thing even for
        // non-ASCII. (And potentially do something better than SSE2 for ASCII.)
        val validLen = utf8ValidUpTo(((srcRemaining).subList(0, minLen)))
        run { val dstTmp0 = dstRemaining; val srcTmp0 = ((srcRemaining).subList(0, validLen)); for (idxTmp0 in srcTmp0.indices) dstTmp0[idxTmp0] = srcTmp0[idxTmp0] }
        source.pos += validLen
        this.pos += validLen
    }

    public open fun <E> copyUtf16From(source: ByteSource, oppositeEndianEVal: Boolean = false): Pair<Int, Int>? {
        val srcRemaining = ((source.slice).subList(source.pos, (source.slice).size))
        val dstRemaining = this.slice.subList(this.pos, this.slice.size)
        val srcUnaligned = UnalignedU16Slice.new(srcRemaining.asPtr(), srcRemaining.size / 2)
        if (srcUnaligned.len() == 0) {
            return null
        }
        var lastUnit = srcUnaligned.at(srcUnaligned.len() - 1)
        if (oppositeEndianEVal) {
            lastUnit = lastUnit.swapBytes()
        }
        if (inRange16(lastUnit, 0xD800u.toUShort(), 0xDC00u.toUShort())) {
            // Last code unit is a high surrogate. It might
            // legitimately form a pair later, so let's not
            // include it.
            srcUnaligned.trimLast()
        }
        val (read, written, hadError) = convertUnalignedUtf16ToUtf8<E>(srcUnaligned, dstRemaining, oppositeEndianEVal)
        source.pos += read * 2
        this.pos += written
        return if (hadError) {
            Pair(source.pos, this.pos)
        } else {
            null
        }
    }

    public companion object {
        public fun new(dst: MutableList<UByte>): Utf8Destination = Utf8Destination(slice = dst, pos = 0)
    }
}

// UTF-16 source
public open class Utf16Source(
    public var slice: List<UShort>,
    public var pos: Int,
    public var oldPos: Int,
) {
    public open fun checkAvailable(): Space<Utf16ReadHandle> =
        if (this.pos < this.slice.size) {
            Space.Available(Utf16ReadHandle.new(this))
        } else {
            Space.Full(this.consumed())
        }

    public open fun read(): Char {
        this.oldPos = this.pos
        val unit = this.slice[this.pos]
        this.pos += 1
        val unitMinusSurrogateStart = unit.wrappingSub(0xD800u.toUShort())
        if (unitMinusSurrogateStart > (0xDFFFu.toUShort() - 0xD800u.toUShort())) {
            return fromU32Unchecked(unit.toUInt())
        }
        if (unitMinusSurrogateStart <= (0xDBFFu.toUShort() - 0xD800u.toUShort())) {
            // high surrogate
            if (this.pos < this.slice.size) {
                val second = this.slice[this.pos]
                val secondMinusLowSurrogateStart = second.wrappingSub(0xDC00u.toUShort())
                if (secondMinusLowSurrogateStart <= (0xDFFFu.toUShort() - 0xDC00u.toUShort())) {
                    // The next code unit is a low surrogate. Advance position.
                    this.pos += 1
                    return fromU32Unchecked((unit.toUInt() shl 10) + second.toUInt() - (((0xD800u shl 10) - 0x10000u) + 0xDC00u))
                }
                // The next code unit is not a low surrogate. Don't advance
                // position and treat the high surrogate as unpaired.
                // fall through
            }
            // Unpaired surrogate at the end of buffer, fall through
        }
        // Unpaired low surrogate
        return '\ufffd'
    }

    public open fun readEnum(): Unicode {
        this.oldPos = this.pos
        val unit = this.slice[this.pos]
        this.pos += 1
        if (unit < 0x80u.toUShort()) {
            return Unicode.Ascii(unit.toUByte())
        }
        val unitMinusSurrogateStart = unit.wrappingSub(0xD800u.toUShort())
        if (unitMinusSurrogateStart > (0xDFFFu.toUShort() - 0xD800u.toUShort())) {
            return Unicode.NonAscii(NonAscii.BmpExclAscii(unit))
        }
        if (unitMinusSurrogateStart <= (0xDBFFu.toUShort() - 0xD800u.toUShort())) {
            // high surrogate
            if (this.pos < this.slice.size) {
                val second = this.slice[this.pos]
                val secondMinusLowSurrogateStart = second.wrappingSub(0xDC00u.toUShort())
                if (secondMinusLowSurrogateStart <= (0xDFFFu.toUShort() - 0xDC00u.toUShort())) {
                    // The next code unit is a low surrogate. Advance position.
                    this.pos += 1
                    return Unicode.NonAscii(NonAscii.Astral(fromU32Unchecked((unit.toUInt() shl 10) + second.toUInt() - (((0xD800u shl 10) - 0x10000u) + 0xDC00u))))
                }
                // The next code unit is not a low surrogate. Don't advance
                // position and treat the high surrogate as unpaired.
                // fall through
            }
            // Unpaired surrogate at the end of buffer, fall through
        }
        // Unpaired low surrogate
        return Unicode.NonAscii(NonAscii.BmpExclAscii(0xFFFDu.toUShort()))
    }

    public open fun unread(): Int {
        this.pos = this.oldPos
        return this.pos
    }

    public open fun consumed(): Int = this.pos

    public open fun copyAsciiToCheckSpaceTwo(dest: ByteDestination): CopyAsciiResult<Triple<EncoderResult, Int, Int>, Pair<NonAscii, ByteTwoHandle>> {
        val nonAsciiRet = run {
            val dstLen = dest.slice.size
            val srcRemaining = ((this.slice).subList(this.pos, (this.slice).size))
            val dstRemaining = dest.slice.subList(dest.pos, dest.slice.size)
            val (pending, length) =
                if (dstRemaining.size < srcRemaining.size) {
                    Pair(EncoderResult.OutputFull, dstRemaining.size)
                } else {
                    Pair(EncoderResult.InputEmpty, srcRemaining.size)
                }
            when (val matchVal = basicLatinToAscii(srcRemaining.asPtr(), dstRemaining.asMutPtr(), length)) {
                null -> {
                    this.pos += length
                    dest.pos += length
                    return CopyAsciiResult.Stop(Triple(pending, this.pos, dest.pos))
                }
                else -> {
                    val nonAscii = matchVal.first
                    val consumed = matchVal.second
                    this.pos += consumed
                    dest.pos += consumed
                    if (dest.pos + 1 < dstLen) {
                        this.pos += 1
                        // commit to reading `nonAscii`
                        val unit = nonAscii
                        val unitMinusSurrogateStart = unit.wrappingSub(0xD800u.toUShort())
                        if (unitMinusSurrogateStart > (0xDFFFu.toUShort() - 0xD800u.toUShort())) {
                            NonAscii.BmpExclAscii(unit)
                        } else if (unitMinusSurrogateStart <= (0xDBFFu.toUShort() - 0xD800u.toUShort())) {
                            // high surrogate
                            if (this.pos < this.slice.size) {
                                val second = this.slice[this.pos]
                                val secondMinusLowSurrogateStart = second.wrappingSub(0xDC00u.toUShort())
                                if (secondMinusLowSurrogateStart <= (0xDFFFu.toUShort() - 0xDC00u.toUShort())) {
                                    // The next code unit is a low surrogate. Advance position.
                                    this.pos += 1
                                    NonAscii.Astral(fromU32Unchecked((unit.toUInt() shl 10) + second.toUInt() - (((0xD800u shl 10) - 0x10000u) + 0xDC00u)))
                                } else {
                                    // The next code unit is not a low surrogate. Don't advance
                                    // position and treat the high surrogate as unpaired.
                                    NonAscii.BmpExclAscii(0xFFFDu.toUShort())
                                }
                            } else {
                                // Unpaired surrogate at the end of the buffer.
                                NonAscii.BmpExclAscii(0xFFFDu.toUShort())
                            }
                        } else {
                            // Unpaired low surrogate
                            NonAscii.BmpExclAscii(0xFFFDu.toUShort())
                        }
                    } else {
                        return CopyAsciiResult.Stop(Triple(EncoderResult.OutputFull, this.pos, dest.pos))
                    }
                }
            }
        }
        return CopyAsciiResult.GoOn(Pair(nonAsciiRet, ByteTwoHandle.new(dest)))
    }

    public open fun copyAsciiToCheckSpaceFour(dest: ByteDestination): CopyAsciiResult<Triple<EncoderResult, Int, Int>, Pair<NonAscii, ByteFourHandle>> {
        val nonAsciiRet = run {
            val dstLen = dest.slice.size
            val srcRemaining = ((this.slice).subList(this.pos, (this.slice).size))
            val dstRemaining = dest.slice.subList(dest.pos, dest.slice.size)
            val (pending, length) =
                if (dstRemaining.size < srcRemaining.size) {
                    Pair(EncoderResult.OutputFull, dstRemaining.size)
                } else {
                    Pair(EncoderResult.InputEmpty, srcRemaining.size)
                }
            when (val matchVal = basicLatinToAscii(srcRemaining.asPtr(), dstRemaining.asMutPtr(), length)) {
                null -> {
                    this.pos += length
                    dest.pos += length
                    return CopyAsciiResult.Stop(Triple(pending, this.pos, dest.pos))
                }
                else -> {
                    val nonAscii = matchVal.first
                    val consumed = matchVal.second
                    this.pos += consumed
                    dest.pos += consumed
                    if (dest.pos + 3 < dstLen) {
                        this.pos += 1
                        // commit to reading `nonAscii`
                        val unit = nonAscii
                        val unitMinusSurrogateStart = unit.wrappingSub(0xD800u.toUShort())
                        if (unitMinusSurrogateStart > (0xDFFFu.toUShort() - 0xD800u.toUShort())) {
                            NonAscii.BmpExclAscii(unit)
                        } else if (unitMinusSurrogateStart <= (0xDBFFu.toUShort() - 0xD800u.toUShort())) {
                            // high surrogate
                            if (this.pos == this.slice.size) {
                                // Unpaired surrogate at the end of the buffer.
                                NonAscii.BmpExclAscii(0xFFFDu.toUShort())
                            } else {
                                val second = this.slice[this.pos]
                                val secondMinusLowSurrogateStart = second.wrappingSub(0xDC00u.toUShort())
                                if (secondMinusLowSurrogateStart <= (0xDFFFu.toUShort() - 0xDC00u.toUShort())) {
                                    // The next code unit is a low surrogate. Advance position.
                                    this.pos += 1
                                    NonAscii.Astral(fromU32Unchecked((unit.toUInt() shl 10) + second.toUInt() - (((0xD800u shl 10) - 0x10000u) + 0xDC00u)))
                                } else {
                                    // The next code unit is not a low surrogate. Don't advance
                                    // position and treat the high surrogate as unpaired.
                                    NonAscii.BmpExclAscii(0xFFFDu.toUShort())
                                }
                            }
                        } else {
                            // Unpaired low surrogate
                            NonAscii.BmpExclAscii(0xFFFDu.toUShort())
                        }
                    } else {
                        return CopyAsciiResult.Stop(Triple(EncoderResult.OutputFull, this.pos, dest.pos))
                    }
                }
            }
        }
        return CopyAsciiResult.GoOn(Pair(nonAsciiRet, ByteFourHandle.new(dest)))
    }

    public companion object {
        public fun new(src: List<UShort>): Utf16Source = Utf16Source(slice = src, pos = 0, oldPos = 0)
    }
}

public open class Utf16ReadHandle(
    public var source: Utf16Source,
) {
    public open fun read(): Pair<Char, Utf16UnreadHandle> {
        val character = this.source.read()
        val handle = Utf16UnreadHandle.new(this.source)
        return Pair(character, handle)
    }

    public open fun readEnum(): Pair<Unicode, Utf16UnreadHandle> {
        val character = this.source.readEnum()
        val handle = Utf16UnreadHandle.new(this.source)
        return Pair(character, handle)
    }

    public open fun consumed(): Int = this.source.consumed()

    public companion object {
        public fun new(src: Utf16Source): Utf16ReadHandle = Utf16ReadHandle(source = src)
    }
}

public open class Utf16UnreadHandle(
    public var source: Utf16Source,
) {
    public open fun unread(): Int = this.source.unread()

    public open fun consumed(): Int = this.source.consumed()

    public open fun commit(): Utf16Source = this.source

    public companion object {
        public fun new(src: Utf16Source): Utf16UnreadHandle = Utf16UnreadHandle(source = src)
    }
}

// UTF-8 source
public open class Utf8Source(
    public var slice: List<UByte>,
    public var pos: Int,
    public var oldPos: Int,
) {
    public open fun checkAvailable(): Space<Utf8ReadHandle> =
        if (this.pos < this.slice.size) {
            Space.Available(Utf8ReadHandle.new(this))
        } else {
            Space.Full(this.consumed())
        }

    public open fun read(): Char {
        this.oldPos = this.pos
        val unit = this.slice[this.pos]
        if (unit < 0x80u.toUByte()) {
            this.pos += 1
            return unit.toInt().toChar()
        }
        if (unit < 0xE0u.toUByte()) {
            val point = ((unit.toUInt() and 0x1Fu) shl 6) or (this.slice[this.pos + 1].toUInt() and 0x3Fu)
            this.pos += 2
            return fromU32Unchecked(point)
        }
        if (unit < 0xF0u.toUByte()) {
            val point1 = ((unit.toUInt() and 0xFu) shl 12) or ((this.slice[this.pos + 1].toUInt() and 0x3Fu) shl 6) or (this.slice[this.pos + 2].toUInt() and 0x3Fu)
            this.pos += 3
            return fromU32Unchecked(point1)
        }
        val point2 = ((unit.toUInt() and 0x7u) shl 18) or ((this.slice[this.pos + 1].toUInt() and 0x3Fu) shl 12) or ((this.slice[this.pos + 2].toUInt() and 0x3Fu) shl 6) or (this.slice[this.pos + 3].toUInt() and 0x3Fu)
        this.pos += 4
        return fromU32Unchecked(point2)
    }

    public open fun readEnum(): Unicode {
        this.oldPos = this.pos
        val unit = this.slice[this.pos]
        if (unit < 0x80u.toUByte()) {
            this.pos += 1
            return Unicode.Ascii(unit)
        }
        if (unit < 0xE0u.toUByte()) {
            val point = (((unit.toUShort() and 0x1Fu.toUShort()).toUInt() shl 6).toUShort()) or (this.slice[this.pos + 1].toUShort() and 0x3Fu.toUShort())
            this.pos += 2
            return Unicode.NonAscii(NonAscii.BmpExclAscii(point))
        }
        if (unit < 0xF0u.toUByte()) {
            val point1 = (((unit.toUShort() and 0xFu.toUShort()).toUInt() shl 12).toUShort()) or (((this.slice[this.pos + 1].toUShort() and 0x3Fu.toUShort()).toUInt() shl 6).toUShort()) or (this.slice[this.pos + 2].toUShort() and 0x3Fu.toUShort())
            this.pos += 3
            return Unicode.NonAscii(NonAscii.BmpExclAscii(point1))
        }
        val point2 = ((unit.toUInt() and 0x7u) shl 18) or ((this.slice[this.pos + 1].toUInt() and 0x3Fu) shl 12) or ((this.slice[this.pos + 2].toUInt() and 0x3Fu) shl 6) or (this.slice[this.pos + 3].toUInt() and 0x3Fu)
        this.pos += 4
        return Unicode.NonAscii(NonAscii.Astral(fromU32Unchecked(point2)))
    }

    public open fun unread(): Int {
        this.pos = this.oldPos
        return this.pos
    }

    public open fun consumed(): Int = this.pos

    public open fun copyAsciiToCheckSpaceOne(dest: ByteDestination): CopyAsciiResult<Triple<EncoderResult, Int, Int>, Pair<NonAscii, ByteOneHandle>> {
        val nonAsciiRet = run {
            val srcRemaining = ((this.slice).subList(this.pos, (this.slice).size))
            val dstRemaining = dest.slice.subList(dest.pos, dest.slice.size)
            val (pending, length) =
                if (dstRemaining.size < srcRemaining.size) {
                    Pair(EncoderResult.OutputFull, dstRemaining.size)
                } else {
                    Pair(EncoderResult.InputEmpty, srcRemaining.size)
                }
            when (val matchVal = asciiToAscii(srcRemaining.asPtr(), dstRemaining.asMutPtr(), length)) {
                null -> {
                    this.pos += length
                    dest.pos += length
                    return CopyAsciiResult.Stop(Triple(pending, this.pos, dest.pos))
                }
                else -> {
                    val nonAscii = matchVal.first
                    val consumed = matchVal.second
                    this.pos += consumed
                    dest.pos += consumed
                    // We don't need to check space in destination, because
                    // `asciiToAscii()` already did.
                    if (nonAscii < 0xE0u.toUByte()) {
                        val point = (((nonAscii.toUShort() and 0x1Fu.toUShort()).toUInt() shl 6).toUShort()) or (this.slice[this.pos + 1].toUShort() and 0x3Fu.toUShort())
                        this.pos += 2
                        NonAscii.BmpExclAscii(point)
                    } else if (nonAscii < 0xF0u.toUByte()) {
                        val point1 = (((nonAscii.toUShort() and 0xFu.toUShort()).toUInt() shl 12).toUShort()) or (((this.slice[this.pos + 1].toUShort() and 0x3Fu.toUShort()).toUInt() shl 6).toUShort()) or (this.slice[this.pos + 2].toUShort() and 0x3Fu.toUShort())
                        this.pos += 3
                        NonAscii.BmpExclAscii(point1)
                    } else {
                        val point2 = ((nonAscii.toUInt() and 0x7u) shl 18) or ((this.slice[this.pos + 1].toUInt() and 0x3Fu) shl 12) or ((this.slice[this.pos + 2].toUInt() and 0x3Fu) shl 6) or (this.slice[this.pos + 3].toUInt() and 0x3Fu)
                        this.pos += 4
                        NonAscii.Astral(fromU32Unchecked(point2))
                    }
                }
            }
        }
        return CopyAsciiResult.GoOn(Pair(nonAsciiRet, ByteOneHandle.new(dest)))
    }

    public open fun copyAsciiToCheckSpaceTwo(dest: ByteDestination): CopyAsciiResult<Triple<EncoderResult, Int, Int>, Pair<NonAscii, ByteTwoHandle>> {
        val nonAsciiRet = run {
            val dstLen = dest.slice.size
            val srcRemaining = ((this.slice).subList(this.pos, (this.slice).size))
            val dstRemaining = dest.slice.subList(dest.pos, dest.slice.size)
            val (pending, length) =
                if (dstRemaining.size < srcRemaining.size) {
                    Pair(EncoderResult.OutputFull, dstRemaining.size)
                } else {
                    Pair(EncoderResult.InputEmpty, srcRemaining.size)
                }
            when (val matchVal = asciiToAscii(srcRemaining.asPtr(), dstRemaining.asMutPtr(), length)) {
                null -> {
                    this.pos += length
                    dest.pos += length
                    return CopyAsciiResult.Stop(Triple(pending, this.pos, dest.pos))
                }
                else -> {
                    val nonAscii = matchVal.first
                    val consumed = matchVal.second
                    this.pos += consumed
                    dest.pos += consumed
                    if (dest.pos + 1 < dstLen) {
                        if (nonAscii < 0xE0u.toUByte()) {
                            val point = (((nonAscii.toUShort() and 0x1Fu.toUShort()).toUInt() shl 6).toUShort()) or (this.slice[this.pos + 1].toUShort() and 0x3Fu.toUShort())
                            this.pos += 2
                            NonAscii.BmpExclAscii(point)
                        } else if (nonAscii < 0xF0u.toUByte()) {
                            val point1 = (((nonAscii.toUShort() and 0xFu.toUShort()).toUInt() shl 12).toUShort()) or (((this.slice[this.pos + 1].toUShort() and 0x3Fu.toUShort()).toUInt() shl 6).toUShort()) or (this.slice[this.pos + 2].toUShort() and 0x3Fu.toUShort())
                            this.pos += 3
                            NonAscii.BmpExclAscii(point1)
                        } else {
                            val point2 = ((nonAscii.toUInt() and 0x7u) shl 18) or ((this.slice[this.pos + 1].toUInt() and 0x3Fu) shl 12) or ((this.slice[this.pos + 2].toUInt() and 0x3Fu) shl 6) or (this.slice[this.pos + 3].toUInt() and 0x3Fu)
                            this.pos += 4
                            NonAscii.Astral(fromU32Unchecked(point2))
                        }
                    } else {
                        return CopyAsciiResult.Stop(Triple(EncoderResult.OutputFull, this.pos, dest.pos))
                    }
                }
            }
        }
        return CopyAsciiResult.GoOn(Pair(nonAsciiRet, ByteTwoHandle.new(dest)))
    }

    public open fun copyAsciiToCheckSpaceFour(dest: ByteDestination): CopyAsciiResult<Triple<EncoderResult, Int, Int>, Pair<NonAscii, ByteFourHandle>> {
        val nonAsciiRet = run {
            val dstLen = dest.slice.size
            val srcRemaining = ((this.slice).subList(this.pos, (this.slice).size))
            val dstRemaining = dest.slice.subList(dest.pos, dest.slice.size)
            val (pending, length) =
                if (dstRemaining.size < srcRemaining.size) {
                    Pair(EncoderResult.OutputFull, dstRemaining.size)
                } else {
                    Pair(EncoderResult.InputEmpty, srcRemaining.size)
                }
            when (val matchVal = asciiToAscii(srcRemaining.asPtr(), dstRemaining.asMutPtr(), length)) {
                null -> {
                    this.pos += length
                    dest.pos += length
                    return CopyAsciiResult.Stop(Triple(pending, this.pos, dest.pos))
                }
                else -> {
                    val nonAscii = matchVal.first
                    val consumed = matchVal.second
                    this.pos += consumed
                    dest.pos += consumed
                    if (dest.pos + 3 < dstLen) {
                        if (nonAscii < 0xE0u.toUByte()) {
                            val point = (((nonAscii.toUShort() and 0x1Fu.toUShort()).toUInt() shl 6).toUShort()) or (this.slice[this.pos + 1].toUShort() and 0x3Fu.toUShort())
                            this.pos += 2
                            NonAscii.BmpExclAscii(point)
                        } else if (nonAscii < 0xF0u.toUByte()) {
                            val point1 = (((nonAscii.toUShort() and 0xFu.toUShort()).toUInt() shl 12).toUShort()) or (((this.slice[this.pos + 1].toUShort() and 0x3Fu.toUShort()).toUInt() shl 6).toUShort()) or (this.slice[this.pos + 2].toUShort() and 0x3Fu.toUShort())
                            this.pos += 3
                            NonAscii.BmpExclAscii(point1)
                        } else {
                            val point2 = ((nonAscii.toUInt() and 0x7u) shl 18) or ((this.slice[this.pos + 1].toUInt() and 0x3Fu) shl 12) or ((this.slice[this.pos + 2].toUInt() and 0x3Fu) shl 6) or (this.slice[this.pos + 3].toUInt() and 0x3Fu)
                            this.pos += 4
                            NonAscii.Astral(fromU32Unchecked(point2))
                        }
                    } else {
                        return CopyAsciiResult.Stop(Triple(EncoderResult.OutputFull, this.pos, dest.pos))
                    }
                }
            }
        }
        return CopyAsciiResult.GoOn(Pair(nonAsciiRet, ByteFourHandle.new(dest)))
    }

    public companion object {
        public fun new(src: String): Utf8Source = Utf8Source(slice = src.encodeToByteArray().map { it.toUByte() }, pos = 0, oldPos = 0)
    }
}

public open class Utf8ReadHandle(
    public var source: Utf8Source,
) {
    public open fun read(): Pair<Char, Utf8UnreadHandle> {
        val character = this.source.read()
        val handle = Utf8UnreadHandle.new(this.source)
        return Pair(character, handle)
    }

    public open fun readEnum(): Pair<Unicode, Utf8UnreadHandle> {
        val character = this.source.readEnum()
        val handle = Utf8UnreadHandle.new(this.source)
        return Pair(character, handle)
    }

    public open fun consumed(): Int = this.source.consumed()

    public companion object {
        public fun new(src: Utf8Source): Utf8ReadHandle = Utf8ReadHandle(source = src)
    }
}

public open class Utf8UnreadHandle(
    public var source: Utf8Source,
) {
    public open fun unread(): Int = this.source.unread()

    public open fun consumed(): Int = this.source.consumed()

    public open fun commit(): Utf8Source = this.source

    public companion object {
        public fun new(src: Utf8Source): Utf8UnreadHandle = Utf8UnreadHandle(source = src)
    }
}

// Byte destination
public open class ByteOneHandle(
    public var dest: ByteDestination,
) {
    public open fun written(): Int = this.dest.written()

    public open fun writeOne(first: UByte): ByteDestination {
        this.dest.writeOne(first)
        return this.dest
    }

    public companion object {
        public fun new(dst: ByteDestination): ByteOneHandle = ByteOneHandle(dest = dst)
    }
}

public open class ByteTwoHandle(
    public var dest: ByteDestination,
) {
    public open fun written(): Int = this.dest.written()

    public open fun writeOne(first: UByte): ByteDestination {
        this.dest.writeOne(first)
        return this.dest
    }

    public open fun writeTwo(first: UByte, second: UByte): ByteDestination {
        this.dest.writeTwo(first, second)
        return this.dest
    }

    public companion object {
        public fun new(dst: ByteDestination): ByteTwoHandle = ByteTwoHandle(dest = dst)
    }
}

public open class ByteThreeHandle(
    public var dest: ByteDestination,
) {
    public open fun written(): Int = this.dest.written()

    public open fun writeOne(first: UByte): ByteDestination {
        this.dest.writeOne(first)
        return this.dest
    }

    public open fun writeTwo(first: UByte, second: UByte): ByteDestination {
        this.dest.writeTwo(first, second)
        return this.dest
    }

    public open fun writeThree(first: UByte, second: UByte, third: UByte): ByteDestination {
        this.dest.writeThree(first, second, third)
        return this.dest
    }

    public open fun writeThreeReturnWritten(first: UByte, second: UByte, third: UByte): Int {
        this.dest.writeThree(first, second, third)
        return this.dest.written()
    }

    public companion object {
        public fun new(dst: ByteDestination): ByteThreeHandle = ByteThreeHandle(dest = dst)
    }
}

public open class ByteFourHandle(
    public var dest: ByteDestination,
) {
    public open fun written(): Int = this.dest.written()

    public open fun writeOne(first: UByte): ByteDestination {
        this.dest.writeOne(first)
        return this.dest
    }

    public open fun writeTwo(first: UByte, second: UByte): ByteDestination {
        this.dest.writeTwo(first, second)
        return this.dest
    }

    public open fun writeFour(first: UByte, second: UByte, third: UByte, fourth: UByte): ByteDestination {
        this.dest.writeFour(first, second, third, fourth)
        return this.dest
    }

    public companion object {
        public fun new(dst: ByteDestination): ByteFourHandle = ByteFourHandle(dest = dst)
    }
}

public open class ByteDestination(
    public var slice: MutableList<UByte>,
    public var pos: Int,
) {
    public open fun checkSpaceOne(): Space<ByteOneHandle> =
        if (this.pos < this.slice.size) {
            Space.Available(ByteOneHandle.new(this))
        } else {
            Space.Full(this.written())
        }

    public open fun checkSpaceTwo(): Space<ByteTwoHandle> =
        if (this.pos + 1 < this.slice.size) {
            Space.Available(ByteTwoHandle.new(this))
        } else {
            Space.Full(this.written())
        }

    public open fun checkSpaceThree(): Space<ByteThreeHandle> =
        if (this.pos + 2 < this.slice.size) {
            Space.Available(ByteThreeHandle.new(this))
        } else {
            Space.Full(this.written())
        }

    public open fun checkSpaceFour(): Space<ByteFourHandle> =
        if (this.pos + 3 < this.slice.size) {
            Space.Available(ByteFourHandle.new(this))
        } else {
            Space.Full(this.written())
        }

    public open fun written(): Int = this.pos

    public open fun writeOne(first: UByte) {
        this.slice[this.pos] = first
        this.pos += 1
    }

    public open fun writeTwo(first: UByte, second: UByte) {
        this.slice[this.pos] = first
        this.slice[this.pos + 1] = second
        this.pos += 2
    }

    public open fun writeThree(first: UByte, second: UByte, third: UByte) {
        this.slice[this.pos] = first
        this.slice[this.pos + 1] = second
        this.slice[this.pos + 2] = third
        this.pos += 3
    }

    public open fun writeFour(first: UByte, second: UByte, third: UByte, fourth: UByte) {
        this.slice[this.pos] = first
        this.slice[this.pos + 1] = second
        this.slice[this.pos + 2] = third
        this.slice[this.pos + 3] = fourth
        this.pos += 4
    }

    public companion object {
        public fun new(dst: MutableList<UByte>): ByteDestination = ByteDestination(slice = dst, pos = 0)
    }
}
