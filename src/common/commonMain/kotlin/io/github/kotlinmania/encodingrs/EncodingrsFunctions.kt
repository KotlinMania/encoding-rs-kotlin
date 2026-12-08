package io.github.kotlinmania.encodingrs

import io.github.kotlinmania.rustlang.core.cmp.min
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.num.checkedDiv
import io.github.kotlinmania.rustlang.core.num.checkedMul
import io.github.kotlinmania.rustlang.core.num.nextPowerOfTwo
import io.github.kotlinmania.rustlang.core.num.wrappingSub

/**
 * Format an unmappable as NCR without heap allocation.
 */
internal fun writeNcr(unmappable: Char, dst: MutableList<UByte>): Int {
    // len is the number of decimal digits needed to represent unmappable plus
    // 3 (the length of "&#" and ";").
    var number = unmappable.code.toUInt()
    val len =
        if (number >= 1000000u) {
            10
        } else if (number >= 100000u) {
            9
        } else if (number >= 10000u) {
            8
        } else if (number >= 1000u) {
            7
        } else if (number >= 100u) {
            6
        } else {
            // Review the outcome of https://github.com/whatwg/encoding/issues/15
            // to see if this case is possible
            5
        }
    check(number >= 10u)
    check(len <= dst.size)
    var pos = len - 1
    dst[pos] = 59u.toUByte()
    pos -= 1
    while (true) {
        val rightmost = number % 10u
        dst[pos] = (rightmost.toUByte() + 48u.toUByte()).toUByte()
        pos -= 1
        if (number < 10u) {
            break
        }
        number /= 10u
    }
    dst[1] = 35u.toUByte()
    dst[0] = 38u.toUByte()
    return len
}

internal fun inRange16(i: UShort, start: UShort, end: UShort): Boolean = i.wrappingSub(start) < ((end - start).toUShort())

internal fun inRange32(i: UInt, start: UInt, end: UInt): Boolean = i.wrappingSub(start) < (end - start)

internal fun inInclusiveRange8(i: UByte, start: UByte, end: UByte): Boolean = i.wrappingSub(start) <= ((end - start).toUByte())

internal fun inInclusiveRange16(i: UShort, start: UShort, end: UShort): Boolean = i.wrappingSub(start) <= ((end - start).toUShort())

internal fun inInclusiveRange32(i: UInt, start: UInt, end: UInt): Boolean = i.wrappingSub(start) <= (end - start)

internal fun inInclusiveRange(i: Int, start: Int, end: Int): Boolean = i.wrappingSub(start) <= (end - start)

internal fun checkedAdd(num: Int, opt: Int?): Int? =
    if (opt != null) {
        val n = opt
        n.checkedAdd(num)
    } else {
        null
    }

internal fun checkedAddOpt(one: Int?, other: Int?): Int? =
    if (one != null) {
        val n = one
        checkedAdd(n, other)
    } else {
        null
    }

internal fun checkedMul(num: Int, opt: Int?): Int? =
    if (opt != null) {
        val n = opt
        n.checkedMul(num)
    } else {
        null
    }

internal fun checkedDiv(opt: Int?, num: Int): Int? =
    if (opt != null) {
        val n = opt
        n.checkedDiv(num)
    } else {
        null
    }

internal fun checkedNextPowerOfTwo(opt: Int?): Int? = opt?.let({ n -> n.nextPowerOfTwo() })

internal fun checkedMin(one: Int?, other: Int?): Int? =
    if (one != null) {
        val a = one
        if (other != null) {
            val b = other
            min(a, b)
        } else {
            a
        }
    } else {
        other
    }
