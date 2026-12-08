// port-lint: source simd_funcs.rs
package io.github.kotlinmania.encodingrs.simdfuncs

import io.github.kotlinmania.anyallworkaround.allMask16x8
import io.github.kotlinmania.anyallworkaround.allMask8x16
import io.github.kotlinmania.anyallworkaround.anyMask16x8
import io.github.kotlinmania.anyallworkaround.anyMask8x16
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.UnresolvedTypeLayout
import io.github.kotlinmania.rustlang.core.mem.constPtrFromRustCast
import io.github.kotlinmania.rustlang.core.mem.maybeuninit.MaybeUninit
import io.github.kotlinmania.rustlang.core.mem.mutPtrFromRustCast
import io.github.kotlinmania.rustlang.core.mem.rustDerefPtr
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.ptr.copyNonoverlapping
import io.github.kotlinmania.rustlang.core.simd.U16x8
import io.github.kotlinmania.rustlang.core.simd.U8x16
import io.github.kotlinmania.rustlang.core.slice.asMutPtr

// Note: Migrate unaligned access to stdlib code if/when the RFC
// https://github.com/rust-lang/rfcs/pull/1725 is implemented.

/**
 * Safety invariant: ptr must be valid for an unaligned read of 16 bytes
 */
public fun load16Unaligned(ptr: ConstPtr): U8x16 {
    val simd = MaybeUninit.uninit(UnresolvedTypeLayout<U8x16>())
    copyNonoverlapping<UByte>(ptr, mutPtrFromRustCast(simd.asMutPtr()), 16, typeLayoutT = PrimitiveLayouts.U8)
    // Safety: copied 16 bytes of initialized memory into this, it is now initialized
    return simd.assumeInit()
}

/**
 * Safety invariant: ptr must be valid for an aligned-for-u8x16 read of 16 bytes
 */
public fun load16Aligned(ptr: ConstPtr): U8x16 = rustDerefPtr<U8x16>((ConstPtr(ptr.rawAddress, ptr.rawMeta)))

/**
 * Safety invariant: ptr must be valid for an unaligned store of 16 bytes
 */
public fun store16Unaligned(ptr: MutPtr, s: U8x16) {
    copyNonoverlapping<UByte>((constPtrFromRustCast(s)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) }, ptr, 16, typeLayoutT = PrimitiveLayouts.U8)
}

/**
 * Safety invariant: ptr must be valid for an aligned-for-u8x16 store of 16 bytes
 */
public fun store16Aligned(ptr: MutPtr, s: U8x16) {
    (UnresolvedTypeLayout<U8x16>()).writeNative(((MutPtr(ptr.rawAddress, ptr.rawMeta))).rawAddress, s)
}

/**
 * Safety invariant: ptr must be valid for an unaligned read of 16 bytes
 */
public fun load8Unaligned(ptr: ConstPtr): U16x8 {
    val simd = MaybeUninit.uninit(UnresolvedTypeLayout<U16x8>())
    copyNonoverlapping<UByte>(ConstPtr(ptr.rawAddress, ptr.rawMeta), mutPtrFromRustCast(simd.asMutPtr()), 16, typeLayoutT = PrimitiveLayouts.U8)
    // Safety: copied 16 bytes of initialized memory into this, it is now initialized
    return simd.assumeInit()
}

/**
 * Safety invariant: ptr must be valid for an aligned-for-u16x8 read of 16 bytes
 */
public fun load8Aligned(ptr: ConstPtr): U16x8 = rustDerefPtr<U16x8>((ConstPtr(ptr.rawAddress, ptr.rawMeta)))

/**
 * Safety invariant: ptr must be valid for an unaligned store of 16 bytes
 */
public fun store8Unaligned(ptr: MutPtr, s: U16x8) {
    copyNonoverlapping<UByte>((constPtrFromRustCast(s)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) }, MutPtr(ptr.rawAddress, ptr.rawMeta), 16, typeLayoutT = PrimitiveLayouts.U8)
}

/**
 * Safety invariant: ptr must be valid for an aligned-for-u16x8 store of 16 bytes
 */
public fun store8Aligned(ptr: MutPtr, s: U16x8) {
    (UnresolvedTypeLayout<U16x8>()).writeNative(((MutPtr(ptr.rawAddress, ptr.rawMeta))).rawAddress, s)
}

// @inline(always)
// fn simdByteSwapU8(s: u8x16) -> u8x16 (
// unchecked (
// shuffle(s, s, [1, 0, 3, 2, 5, 4, 7, 6, 9, 8, 11, 10, 13, 12, 15, 14])
// )
// )
// @inline(always)
// pub fn simdByteSwap(s: u16x8) -> u16x8 (
// toU16Lanes(simdByteSwapU8(toU8Lanes(s)))
// )
public fun simdByteSwap(s: U16x8): U16x8 {
    val left = s shl 8
    val right = s shr 8
    return left or right
}

public fun toU16Lanes(s: U8x16): U16x8 = U16x8.fromNeBytes(s)

// Expose low-level mask instead of higher-level conclusion,
// because the non-ASCII case would perform less well otherwise.
// Safety-usable invariant: This returned value is whether each high bit is set
public fun maskAscii(s: U8x16): Int = mmMovemaskEpi8(s.into())

public fun simdIsAscii(s: U8x16): Boolean = mmMovemaskEpi8(s.into()) == 0

public fun simdIsStrLatin1(s: U8x16): Boolean {
    if (simdIsAscii(s)) {
        return true
    }
    val aboveStrLatin1 = Simd<UByte>(List(16) { 0xC4u.toUByte() })
    return s.simdLt(aboveStrLatin1).all()
}

public fun simdIsBasicLatin(s: U16x8): Boolean = vmaxvqU16(s.into()) < 0x80

public fun simdIsLatin1(s: U16x8): Boolean = vmaxvqU16(s.into()) < 0x100

public fun containsSurrogates(s: U16x8): Boolean {
    val mask = Simd<UShort>(List(8) { 0xF800u.toUShort() })
    val surrogateBits = Simd<UShort>(List(8) { 0xD800u.toUShort() })
    return anyMask16x8((s and mask).simdEq(surrogateBits))
}

public fun isU16x8Bidi(s: U16x8): Boolean {
    if (vmaxvqU16(s.into()) < 0x0590) {
        return false
    }
    val belowHebrew = s.simdLt(Simd<UShort>(List(8) { 0x0590u.toUShort() }))
    if (allMask16x8(belowHebrew or (s - Simd<UShort>(List(8) { 0x0900u.toUShort() })).simdLt(Simd<UShort>(List(8) { (0x200Fu.toUShort() - 0x0900u.toUShort()).toUShort() })) or (s - Simd<UShort>(List(8) { 0x2068u.toUShort() })).simdLt(Simd<UShort>(List(8) { (0xD802u.toUShort() - 0x2068u.toUShort()).toUShort() })))) {
        return false
    }
    // Quick refutation failed. Let's do the full check.
    return anyMask16x8(((s - Simd<UShort>(List(8) { 0x0590u.toUShort() })).simdLt(Simd<UShort>(List(8) { (0x0900u.toUShort() - 0x0590u.toUShort()).toUShort() })) or (s - Simd<UShort>(List(8) { 0xFB1Du.toUShort() })).simdLt(Simd<UShort>(List(8) { (0xFE00u.toUShort() - 0xFB1Du.toUShort()).toUShort() })) or (s - Simd<UShort>(List(8) { 0xFE70u.toUShort() })).simdLt(Simd<UShort>(List(8) { (0xFEFFu.toUShort() - 0xFE70u.toUShort()).toUShort() })) or (s - Simd<UShort>(List(8) { 0xD802u.toUShort() })).simdLt(Simd<UShort>(List(8) { (0xD804u.toUShort() - 0xD802u.toUShort()).toUShort() })) or (s - Simd<UShort>(List(8) { 0xD83Au.toUShort() })).simdLt(Simd<UShort>(List(8) { (0xD83Cu.toUShort() - 0xD83Au.toUShort()).toUShort() })) or s.simdEq(Simd<UShort>(List(8) { 0x200Fu.toUShort() })) or s.simdEq(Simd<UShort>(List(8) { 0x202Bu.toUShort() })) or s.simdEq(Simd<UShort>(List(8) { 0x202Eu.toUShort() })) or s.simdEq(Simd<UShort>(List(8) { 0x2067u.toUShort() }))))
}

public fun simdUnpack(s: U8x16): Pair<U16x8, U16x8> {
    val first: U8x16 = simdSwizzle(s, Simd<UByte>(List(16) { 0u.toUByte() }), listOf(0, 16, 1, 17, 2, 18, 3, 19, 4, 20, 5, 21, 6, 22, 7, 23))
    val second: U8x16 = simdSwizzle(s, Simd<UByte>(List(16) { 0u.toUByte() }), listOf(8, 24, 9, 25, 10, 26, 11, 27, 12, 28, 13, 29, 14, 30, 15, 31))
    return Pair(U16x8.fromNeBytes(first), U16x8.fromNeBytes(second))
}

public fun simdPack(a: U16x8, b: U16x8): U8x16 = mmPackusEpi16(a.into(), b.into()).into()
