// port-lint: tests simd_funcs.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.encodingrs.simdfuncs

import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.alloc.vec.withCapacity
import io.github.kotlinmania.rustlang.core.mem.AddressableArrayLocal
import io.github.kotlinmania.rustlang.core.mem.AddressableLocal
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.num.trailingZeros
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.ptr.constptr.add
import io.github.kotlinmania.rustlang.core.ptr.copyNonoverlapping
import io.github.kotlinmania.rustlang.core.ptr.mutptr.add
import io.github.kotlinmania.rustlang.core.slice.asMutPtr

public class SimdFuncsAndroidNativeArm64InlineTests {
    @kotlin.test.Test
    public fun testUnpack() {
        val localStorageL358C8 = AddressableArrayLocal.fromUByteArray(ubyteArrayOf(0x61u.toUByte(), 0x62u.toUByte(), 0x63u.toUByte(), 0x64u.toUByte(), 0x65u.toUByte(), 0x66u.toUByte(), 0x67u.toUByte(), 0x68u.toUByte(), 0x69u.toUByte(), 0x70u.toUByte(), 0x71u.toUByte(), 0x72u.toUByte(), 0x73u.toUByte(), 0x74u.toUByte(), 0x75u.toUByte(), 0x76u.toUByte()))
        val basicLatin: UShortArray = ushortArrayOf(0x61u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x70u.toUShort(), 0x71u.toUShort(), 0x72u.toUShort(), 0x73u.toUShort(), 0x74u.toUShort(), 0x75u.toUShort(), 0x76u.toUShort())
        val simd = load16Unaligned(localStorageL358C8.elementConstPtr(0))
        val vec = Vec.withCapacity(16)
        vec.resize(16, 0u.toUShort())
        val (first, second) = simdUnpack(simd)
        val ptr = vec.asMutPtr()
        run {
            store8Unaligned(ptr, first)
            store8Unaligned(ptr.add(8, PrimitiveLayouts.U8), second)
        }
        check((vec).asSlice() == basicLatin)
    }

    @kotlin.test.Test
    public fun testSimdIsBasicLatinSuccess() {
        val ascii: UByteArray = ubyteArrayOf(0x61u.toUByte(), 0x62u.toUByte(), 0x63u.toUByte(), 0x64u.toUByte(), 0x65u.toUByte(), 0x66u.toUByte(), 0x67u.toUByte(), 0x68u.toUByte(), 0x69u.toUByte(), 0x70u.toUByte(), 0x71u.toUByte(), 0x72u.toUByte(), 0x73u.toUByte(), 0x74u.toUByte(), 0x75u.toUByte(), 0x76u.toUByte())
        val localStorageL384C8 = AddressableArrayLocal.fromUShortArray(ushortArrayOf(0x61u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x64u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x70u.toUShort(), 0x71u.toUShort(), 0x72u.toUShort(), 0x73u.toUShort(), 0x74u.toUShort(), 0x75u.toUShort(), 0x76u.toUShort()))
        val first = load8Unaligned(localStorageL384C8.elementConstPtr(0))
        val second = load8Unaligned(localStorageL384C8.elementConstPtr(0).add(8, PrimitiveLayouts.U16))
        val vec = Vec.withCapacity(16)
        vec.resize(16, 0u.toUByte())
        val ptr = vec.asMutPtr()
        check(simdIsBasicLatin(first or second))
        run {
            store16Unaligned(ptr, simdPack(first, second))
        }
        check((vec).asSlice() == ascii)
    }

    @kotlin.test.Test
    public fun testSimdIsBasicLatinC0() {
        val localStorageL402C8 = AddressableArrayLocal.fromUShortArray(ushortArrayOf(0x61u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x81u.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x70u.toUShort(), 0x71u.toUShort(), 0x72u.toUShort(), 0x73u.toUShort(), 0x74u.toUShort(), 0x75u.toUShort(), 0x76u.toUShort()))
        val first = load8Unaligned(localStorageL402C8.elementConstPtr(0))
        val second = load8Unaligned(localStorageL402C8.elementConstPtr(0).add(8, PrimitiveLayouts.U16))
        check(!simdIsBasicLatin(first or second))
    }

    @kotlin.test.Test
    public fun testSimdIsBasicLatin0fff() {
        val localStorageL413C8 = AddressableArrayLocal.fromUShortArray(ushortArrayOf(0x61u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0x0FFFu.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x70u.toUShort(), 0x71u.toUShort(), 0x72u.toUShort(), 0x73u.toUShort(), 0x74u.toUShort(), 0x75u.toUShort(), 0x76u.toUShort()))
        val first = load8Unaligned(localStorageL413C8.elementConstPtr(0))
        val second = load8Unaligned(localStorageL413C8.elementConstPtr(0).add(8, PrimitiveLayouts.U16))
        check(!simdIsBasicLatin(first or second))
    }

    @kotlin.test.Test
    public fun testSimdIsBasicLatinFfff() {
        val localStorageL424C8 = AddressableArrayLocal.fromUShortArray(ushortArrayOf(0x61u.toUShort(), 0x62u.toUShort(), 0x63u.toUShort(), 0xFFFFu.toUShort(), 0x65u.toUShort(), 0x66u.toUShort(), 0x67u.toUShort(), 0x68u.toUShort(), 0x69u.toUShort(), 0x70u.toUShort(), 0x71u.toUShort(), 0x72u.toUShort(), 0x73u.toUShort(), 0x74u.toUShort(), 0x75u.toUShort(), 0x76u.toUShort()))
        val first = load8Unaligned(localStorageL424C8.elementConstPtr(0))
        val second = load8Unaligned(localStorageL424C8.elementConstPtr(0).add(8, PrimitiveLayouts.U16))
        check(!simdIsBasicLatin(first or second))
    }

    @kotlin.test.Test
    public fun testSimdIsAsciiSuccess() {
        val localStorageL435C8 = AddressableArrayLocal.fromUByteArray(ubyteArrayOf(0x61u.toUByte(), 0x62u.toUByte(), 0x63u.toUByte(), 0x64u.toUByte(), 0x65u.toUByte(), 0x66u.toUByte(), 0x67u.toUByte(), 0x68u.toUByte(), 0x69u.toUByte(), 0x70u.toUByte(), 0x71u.toUByte(), 0x72u.toUByte(), 0x73u.toUByte(), 0x74u.toUByte(), 0x75u.toUByte(), 0x76u.toUByte()))
        val simd = load16Unaligned(localStorageL435C8.elementConstPtr(0))
        check(simdIsAscii(simd))
    }

    @kotlin.test.Test
    public fun testSimdIsAsciiFailure() {
        val localStorageL445C8 = AddressableArrayLocal.fromUByteArray(ubyteArrayOf(0x61u.toUByte(), 0x62u.toUByte(), 0x63u.toUByte(), 0x64u.toUByte(), 0x81u.toUByte(), 0x66u.toUByte(), 0x67u.toUByte(), 0x68u.toUByte(), 0x69u.toUByte(), 0x70u.toUByte(), 0x71u.toUByte(), 0x72u.toUByte(), 0x73u.toUByte(), 0x74u.toUByte(), 0x75u.toUByte(), 0x76u.toUByte()))
        val simd = load16Unaligned(localStorageL445C8.elementConstPtr(0))
        check(!simdIsAscii(simd))
    }

    @kotlin.test.Test
    public fun testCheckAscii() {
        val localStorageL456C8 = AddressableArrayLocal.fromUByteArray(ubyteArrayOf(0x61u.toUByte(), 0x62u.toUByte(), 0x63u.toUByte(), 0x64u.toUByte(), 0x81u.toUByte(), 0x66u.toUByte(), 0x67u.toUByte(), 0x68u.toUByte(), 0x69u.toUByte(), 0x70u.toUByte(), 0x71u.toUByte(), 0x72u.toUByte(), 0x73u.toUByte(), 0x74u.toUByte(), 0x75u.toUByte(), 0x76u.toUByte()))
        val simd = load16Unaligned(localStorageL456C8.elementConstPtr(0))
        val mask = maskAscii(simd)
        check(mask != 0)
        check(mask.trailingZeros() == 4u)
    }

    @kotlin.test.Test
    public fun testAlu() {
        val localStorageL468C8 = AddressableArrayLocal.fromUByteArray(ubyteArrayOf(0x61u.toUByte(), 0x62u.toUByte(), 0x63u.toUByte(), 0x64u.toUByte(), 0x81u.toUByte(), 0x66u.toUByte(), 0x67u.toUByte(), 0x68u.toUByte(), 0x69u.toUByte(), 0x70u.toUByte(), 0x71u.toUByte(), 0x72u.toUByte(), 0x73u.toUByte(), 0x74u.toUByte(), 0x75u.toUByte(), 0x76u.toUByte()))
        val localStorageL472C8 = AddressableLocal(0uL, PrimitiveLayouts.U64)
        val alu by localStorageL472C8
        run {
            copyNonoverlapping<UByte>(localStorageL468C8.elementConstPtr(0), (MutPtr(localStorageL472C8.asMutPtr().rawAddress)).let { ptrSrc -> MutPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) }, 8, typeLayoutT = PrimitiveLayouts.U8)
        }
        val masked = alu and 0x8080808080808080uL
        check(masked.trailingZeros() == 39u)
    }
}
