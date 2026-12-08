// port-lint: source gb18030_2022.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.encodingrs.gb180302022

// Copyright © WHATWG (Apple, Google, Mozilla, Microsoft).
//
// Redistribution and use in source and binary forms, with or without
// modification, are permitted provided that the following conditions are met:
//
// 1. Redistributions of source code must retain the above copyright notice, this
// list of conditions and the following disclaimer.
//
// 2. Redistributions in binary form must reproduce the above copyright notice,
// this list of conditions and the following disclaimer in the documentation
// and/or other materials provided with the distribution.
//
// 3. Neither the name of the copyright holder nor the names of its
// contributors may be used to endorse or promote products derived from
// this software without specific prior written permission.
//
// THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
// AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
// IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
// DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
// FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
// DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
// SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
// CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
// OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
// OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.

/**
 * The PUA code points special-cased in the GB18030 encoder.
 */
public var GB18030_2022_OVERRIDE_PUA: UShortArray = ushortArrayOf(0xE78Du.toUShort(), 0xE78Eu.toUShort(), 0xE78Fu.toUShort(), 0xE790u.toUShort(), 0xE791u.toUShort(), 0xE792u.toUShort(), 0xE793u.toUShort(), 0xE794u.toUShort(), 0xE795u.toUShort(), 0xE796u.toUShort(), 0xE81Eu.toUShort(), 0xE826u.toUShort(), 0xE82Bu.toUShort(), 0xE82Cu.toUShort(), 0xE832u.toUShort(), 0xE843u.toUShort(), 0xE854u.toUShort(), 0xE864u.toUShort())

/**
 * The bytes corresponding to the PUA code points special-cased in the GB18030 encoder.
 */
public var GB18030_2022_OVERRIDE_BYTES: List<UByteArray> = listOf(ubyteArrayOf(0xA6u.toUByte(), 0xD9u.toUByte()), ubyteArrayOf(0xA6u.toUByte(), 0xDAu.toUByte()), ubyteArrayOf(0xA6u.toUByte(), 0xDBu.toUByte()), ubyteArrayOf(0xA6u.toUByte(), 0xDCu.toUByte()), ubyteArrayOf(0xA6u.toUByte(), 0xDDu.toUByte()), ubyteArrayOf(0xA6u.toUByte(), 0xDEu.toUByte()), ubyteArrayOf(0xA6u.toUByte(), 0xDFu.toUByte()), ubyteArrayOf(0xA6u.toUByte(), 0xECu.toUByte()), ubyteArrayOf(0xA6u.toUByte(), 0xEDu.toUByte()), ubyteArrayOf(0xA6u.toUByte(), 0xF3u.toUByte()), ubyteArrayOf(0xFEu.toUByte(), 0x59u.toUByte()), ubyteArrayOf(0xFEu.toUByte(), 0x61u.toUByte()), ubyteArrayOf(0xFEu.toUByte(), 0x66u.toUByte()), ubyteArrayOf(0xFEu.toUByte(), 0x67u.toUByte()), ubyteArrayOf(0xFEu.toUByte(), 0x6Du.toUByte()), ubyteArrayOf(0xFEu.toUByte(), 0x7Eu.toUByte()), ubyteArrayOf(0xFEu.toUByte(), 0x90u.toUByte()), ubyteArrayOf(0xFEu.toUByte(), 0xA0u.toUByte()))
