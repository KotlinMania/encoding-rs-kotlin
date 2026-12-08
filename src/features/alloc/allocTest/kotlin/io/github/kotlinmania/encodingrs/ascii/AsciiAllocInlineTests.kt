// port-lint: tests ascii.rs
package io.github.kotlinmania.encodingrs.ascii

import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.alloc.vec.withCapacity
import io.github.kotlinmania.rustlang.core.slice.asMutPtr
import io.github.kotlinmania.rustlang.core.slice.asPtr

public class AsciiAllocInlineTests {
    @kotlin.test.Test
    public fun testAsciiToAscii() {
        val src: Vec<UByte, Global> = Vec.withCapacity(32)
        val dst: Vec<UByte, Global> = Vec.withCapacity(32)
        for (i in 0 until 32) {
            src.clear()
            dst.clear()
            dst.resize(32, 0)
            for (j in 0 until 32) {
                val c =
                    if (i == j) {
                        0xAA
                    } else {
                        j + 0x40
                    }
                src.push(c.toUByte())
            }
            when (val matchVal = asciiToAscii(src.asPtr(), dst.asMutPtr(), 32)) {
                null -> error("Should always find non-ASCII")
                else -> {
                    val nonAscii = matchVal.first
                    val numAscii = matchVal.second
                    check(nonAscii == 0xAAu.toUByte())
                    check(numAscii == i)
                    for (j1 in 0 until i) {
                        check(dst.get(j1) == (j1 + 0x40).toUByte())
                    }
                }
            }
        }
    }

    @kotlin.test.Test
    public fun testAsciiToBasicLatin() {
        val src: Vec<UByte, Global> = Vec.withCapacity(32)
        val dst: Vec<UShort, Global> = Vec.withCapacity(32)
        for (i in 0 until 32) {
            src.clear()
            dst.clear()
            dst.resize(32, 0)
            for (j in 0 until 32) {
                val c =
                    if (i == j) {
                        0xAA
                    } else {
                        j + 0x40
                    }
                src.push(c.toUByte())
            }
            when (val matchVal = asciiToBasicLatin(src.asPtr(), dst.asMutPtr(), 32)) {
                null -> error("Should always find non-ASCII")
                else -> {
                    val nonAscii = matchVal.first
                    val numAscii = matchVal.second
                    check(nonAscii == 0xAAu.toUByte())
                    check(numAscii == i)
                    for (j1 in 0 until i) {
                        check(dst.get(j1) == (j1 + 0x40).toUShort())
                    }
                }
            }
        }
    }

    @kotlin.test.Test
    public fun testBasicLatinToAscii() {
        val src: Vec<UShort, Global> = Vec.withCapacity(32)
        val dst: Vec<UByte, Global> = Vec.withCapacity(32)
        for (i in 0 until 32) {
            src.clear()
            dst.clear()
            dst.resize(32, 0)
            for (j in 0 until 32) {
                val c =
                    if (i == j) {
                        0xAA
                    } else {
                        j + 0x40
                    }
                src.push(c.toUShort())
            }
            when (val matchVal = basicLatinToAscii(src.asPtr(), dst.asMutPtr(), 32)) {
                null -> error("Should always find non-ASCII")
                else -> {
                    val nonAscii = matchVal.first
                    val numAscii = matchVal.second
                    check(nonAscii == 0xAAu.toUShort())
                    check(numAscii == i)
                    for (j1 in 0 until i) {
                        check(dst.get(j1) == (j1 + 0x40).toUByte())
                    }
                }
            }
        }
    }
}
