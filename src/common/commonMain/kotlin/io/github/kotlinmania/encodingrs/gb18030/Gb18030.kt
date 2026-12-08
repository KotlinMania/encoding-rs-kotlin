// port-lint: source gb18030.rs
package io.github.kotlinmania.encodingrs.gb18030

import io.github.kotlinmania.encodingrs.DecoderResult
import io.github.kotlinmania.encodingrs.Encoder
import io.github.kotlinmania.encodingrs.EncoderResult
import io.github.kotlinmania.encodingrs.Encoding
import io.github.kotlinmania.encodingrs.checkedMul
import io.github.kotlinmania.encodingrs.data.GB2312_HANZI
import io.github.kotlinmania.encodingrs.data.GB2312_PINYIN
import io.github.kotlinmania.encodingrs.data.GB2312_SYMBOLS
import io.github.kotlinmania.encodingrs.data.GB2312_SYMBOLS_AFTER_GREEK
import io.github.kotlinmania.encodingrs.data.GBK_BOTTOM
import io.github.kotlinmania.encodingrs.data.gb18030RangeDecode
import io.github.kotlinmania.encodingrs.data.gb18030RangeEncode
import io.github.kotlinmania.encodingrs.data.gb2312Level1HanziEncode
import io.github.kotlinmania.encodingrs.data.gb2312Level2HanziEncode
import io.github.kotlinmania.encodingrs.data.gb2312OtherDecode
import io.github.kotlinmania.encodingrs.data.gb2312OtherEncode
import io.github.kotlinmania.encodingrs.data.gbkLeftIdeographDecode
import io.github.kotlinmania.encodingrs.data.gbkLeftIdeographEncode
import io.github.kotlinmania.encodingrs.data.gbkOtherDecode
import io.github.kotlinmania.encodingrs.data.gbkOtherEncode
import io.github.kotlinmania.encodingrs.data.gbkTopIdeographDecode
import io.github.kotlinmania.encodingrs.data.gbkTopIdeographEncode
import io.github.kotlinmania.encodingrs.data.mul94
import io.github.kotlinmania.encodingrs.data.position
import io.github.kotlinmania.encodingrs.gb180302022.GB18030_2022_OVERRIDE_BYTES
import io.github.kotlinmania.encodingrs.gb180302022.GB18030_2022_OVERRIDE_PUA
import io.github.kotlinmania.encodingrs.gb18030DecoderFunctions
import io.github.kotlinmania.encodingrs.handles.ByteDestination
import io.github.kotlinmania.encodingrs.handles.Utf16Source
import io.github.kotlinmania.encodingrs.handles.Utf8Source
import io.github.kotlinmania.encodingrs.inInclusiveRange16
import io.github.kotlinmania.encodingrs.inRange16
import io.github.kotlinmania.encodingrs.variant.VariantDecoder
import io.github.kotlinmania.encodingrs.variant.VariantEncoder
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.num.checkedMul
import io.github.kotlinmania.rustlang.core.num.wrappingSub

public sealed class Gb18030Pending {
    public data object None : Gb18030Pending()
    public data class One(public var value: UByte) : Gb18030Pending()
    public data class Two(public var field0: UByte, public var field1: UByte) : Gb18030Pending()
    public data class Three(public var field0: UByte, public var field1: UByte, public var field2: UByte) : Gb18030Pending()

    public open fun isNone(): Boolean =
        when (this) {
            Gb18030Pending.None -> true
            else -> false
        }

    public open fun count(): Int =
        when (this) {
            Gb18030Pending.None -> 0
            is Gb18030Pending.One -> 1
            is Gb18030Pending.Two -> 2
            is Gb18030Pending.Three -> 3
        }
}

public open class Gb18030Decoder(
    public var first: UByte?,
    public var second: UByte?,
    public var third: UByte?,
    public var pending: Gb18030Pending,
    public var pendingAscii: UByte?,
) {
    public open fun inNeutralState(): Boolean = this.first == null && this.second == null && this.third == null && this.pending.isNone() && this.pendingAscii == null

    public open fun extraFromState(byteLength: Int): Int? =
        byteLength.checkedAdd(this.pending.count() +
            when (this.first) {
                null -> 0
                else -> 1
            } +
            when (this.second) {
                null -> 0
                else -> 1
            } +
            when (this.third) {
                null -> 0
                else -> 1
            } +
            when (this.pendingAscii) {
                null -> 0
                else -> 1
            })

    public open fun maxUtf16BufferLength(byteLength: Int): Int? {
        // ASCII: 1 to 1 (worst case)
        // gbk: 2 to 1
        // ranges: 4 to 1 or 4 to 2
        return checkedAdd(1, this.extraFromState(byteLength))
    }

    public open fun maxUtf8BufferLengthWithoutReplacement(byteLength: Int): Int? {
        // ASCII: 1 to 1
        // gbk: 2 to 2 or 2 to 3
        // ranges: 4 to 2, 4 to 3 or 4 to 4
        // 0x80: 1 to 3 (worst case)
        return this.maxUtf8BufferLength(byteLength)
    }

    public open fun maxUtf8BufferLength(byteLength: Int): Int? = checkedAdd(1, checkedMul(3, this.extraFromState(byteLength)))

    init {
        gb18030DecoderFunctions(run {
            // If first is between 0x81 and 0xFE, inclusive,
            // subtract offset 0x81.
            val nonAsciiMinusOffset = nonAscii.wrappingSub(0x81)
            if (nonAsciiMinusOffset > (0xFE - 0x81)) {
                if (nonAscii == 0x80) {
                    handle.writeUpperBmp(0x20ACu.toUShort())
                    continue
                }
                return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), source.consumed(), handle.written())
            }
            nonAsciiMinusOffset
        }, if (firstMinusOffset >= 0x20) {
            // Not the gbk ideograph range above GB2312
            var trailMinusOffset = second.wrappingSub(0xA1)
            if (trailMinusOffset <= (0xFE - 0xA1)) {
                // GB2312
                val hanziLead = firstMinusOffset.wrappingSub(0x2F)
                if (hanziLead < (0x77 - 0x2F)) {
                    // Level 1 Hanzi, Level 2 Hanzi
                    // or one of the 5 PUA code
                    // points in between.
                    val hanziPointer = mul94(hanziLead) + trailMinusOffset.toInt()
                    val upperBmp = GB2312_HANZI[hanziPointer]
                    handle.writeUpperBmp(upperBmp)
                } else if (firstMinusOffset == 0x20) {
                    // Symbols (starting with ideographic space)
                    val bmp = GB2312_SYMBOLS[trailMinusOffset.toInt()]
                    handle.writeBmpExclAscii(bmp)
                } else if (firstMinusOffset == 0x25 && ((trailMinusOffset.wrappingSub(63).toInt()) < GB2312_SYMBOLS_AFTER_GREEK.size)) {
                    handle.writeBmpExclAscii(GB2312_SYMBOLS_AFTER_GREEK[trailMinusOffset.wrappingSub(63).toInt()])
                } else if (firstMinusOffset == 0x27 && (trailMinusOffset.toInt()) < GB2312_PINYIN.size) {
                    handle.writeBmpExclAscii(GB2312_PINYIN[trailMinusOffset.toInt()])
                } else if (firstMinusOffset > 0x76) {
                    // Bottom PUA
                    val pua = (0xE234 + mul94((firstMinusOffset - 0x77u.toUByte()).toUByte()) + trailMinusOffset.toInt()).toUShort()
                    handle.writeUpperBmp(pua)
                } else {
                    gb2312OtherDecode((mul94((firstMinusOffset - 0x21u.toUByte()).toUByte()) + (trailMinusOffset.toInt())).toUShort())
                    handle.writeBmpExclAscii(bmp)
                }
            } else {
                // gbk range on the left
                second.wrappingSub(0x40)
                if (trailMinusOffset > (0x7E - 0x40)) {
                    val trailMinusRangeStart = second.wrappingSub(0x80)
                    if (trailMinusRangeStart > (0xA0 - 0x80)) {
                        if (second < 0x80) {
                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleSecond.unread(), handle.written())
                        }
                        return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleSecond.consumed(), handle.written())
                    }
                    trailMinusOffset = second - 0x41
                }
                // Zero-base lead
                val leftLead = firstMinusOffset - 0x20
                val leftPointer = leftLead.toInt() * (190 - 94) + trailMinusOffset.toInt()
                val gbkLeftIdeographPointer = leftPointer.wrappingSub(((0x29 - 0x20) * (190 - 94)).toInt())
                if (gbkLeftIdeographPointer < (((0x7D - 0x29) * (190 - 94)) - 5)) {
                    gbkLeftIdeographDecode(gbkLeftIdeographPointer.toUShort())
                    handle.writeUpperBmp(upperBmp)
                } else if (leftPointer < ((0x29 - 0x20) * (190 - 94))) {
                    gbkOtherDecode(leftPointer.toUShort())
                    handle.writeBmpExclAscii(bmp)
                } else {
                    handle.writeUpperBmp(upperBmp)
                }
            }
        } else {
            // gbk ideograph range above GB2312
            second.wrappingSub(0x40)
            if (trailMinusOffset > (0x7E - 0x40)) {
                second.wrappingSub(0x80)
                if (trailMinusRangeStart > (0xFE - 0x80)) {
                    if (second < 0x80) {
                        return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleSecond.unread(), handle.written())
                    }
                    return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleSecond.consumed(), handle.written())
                }
                trailMinusOffset = second - 0x41
            }
            val pointer = firstMinusOffset.toInt() * 190 + trailMinusOffset.toInt()
            gbkTopIdeographDecode(pointer.toUShort())
            handle.writeUpperBmp(upperBmp)
        }, run {
            // If third is between 0x81 and 0xFE, inclusive,
            // subtract offset 0x81.
            val thirdMinusOffset = third.wrappingSub(0x81)
            if (thirdMinusOffset > (0xFE - 0x81)) {
                // We have an error. Let's inline what's going
                // to happen when `second` is
                // reprocessed. (`third` gets unread.)
                // `second` is guaranteed ASCII, so let's
                // put it in `pendingAscii`. Recompute
                // `second` from `secondMinusOffset`.
                this.pendingAscii = secondMinusOffset + 0x30
                // Now unread `third` and designate the previous
                // `first` as being in error.
                return Triple(DecoderResult.Malformed(1u.toUByte(), 1u.toUByte()), unreadHandleThird.unread(), handle.written())
            }
            thirdMinusOffset
        }, run {
            // If fourth is between 0x30 and 0x39, inclusive,
            // subtract offset 0x30.
            //
            // If we have an error, we'll inline what's going
            // to happen when `second` and `third` are
            // reprocessed. (`fourth` gets unread.)
            // `second` is guaranteed ASCII, so let's
            // put it in `pendingAscii`. Recompute
            // `second` from `secondMinusOffset` to
            // make this block reusable when `second`
            // is not in scope.
            //
            // `third` is guaranteed to be in the range
            // that makes it become the new `self.first`.
            //
            // `fourth` gets unread and the previous
            // `first` gets designates as being in error.
            val fourthMinusOffset = fourth.wrappingSub(0x30)
            if (fourthMinusOffset > (0x39 - 0x30)) {
                this.pendingAscii = secondMinusOffset + 0x30
                this.pending = Gb18030Pending.One(thirdMinusOffset)
                return Triple(DecoderResult.Malformed(1u.toUByte(), 2u.toUByte()), unreadHandleFourth.unread(), handle.written())
            }
            if (pointer <= 39419) {
                // BMP
                if (pointer == 7457) {
                    handle.writeUpperBmp(0xE7C7)
                } else {
                    handle.writeBmpExclAscii(gb18030RangeDecode(pointer.toUShort()))
                }
            } else if (pointer >= 189000 && pointer <= 1237575) {
                // Astral
                handle.writeAstral((pointer - (189000 - 0x10000)).toUInt())
            } else {
                return Triple(DecoderResult.Malformed(4u.toUByte(), 0u.toUByte()), unreadHandleFourth.consumed(), handle.written())
            }
        }, this, nonAscii, firstMinusOffset, second, secondMinusOffset, unreadHandleSecond, third, thirdMinusOffset, unreadHandleThird, fourth, fourthMinusOffset, unreadHandleFourth, source, handle, outermost)
    }

    public companion object {
        public fun new(): VariantDecoder = VariantDecoder.Gb18030(Gb18030Decoder(first = null, second = null, third = null, pending = Gb18030Pending.None, pendingAscii = null))
    }
}

// Note Experiment with inline directives
internal fun gbkEncodeNonUnified(bmp: UShort): Pair<Int, Int>? {
    // Try ideographic punctuation first as it's the most likely case.
    // Throwing in the check for full-width currencies and tilde is probably
    // more size-efficient here than elsewhere.
    if (inInclusiveRange16(bmp, 0x2014u.toUShort(), 0x3017u.toUShort()) || inInclusiveRange16(bmp, 0xFF04u.toUShort(), 0xFFE1u.toUShort())) {
        when (val matchVal = position(GB2312_SYMBOLS.asList(), bmp)) {
            null -> {}
            else -> {
                val pos = matchVal
                return Pair(0xA1, pos + 0xA1)
            }
        }
    }
    // Ext A
    if (inRange16(bmp, 0x3400u.toUShort(), 0x4E00u.toUShort())) {
        return position(((GBK_BOTTOM).sliceArray(21 until 100)).asList(), bmp)?.let({ pos1 ->
            Pair(0xFE, pos1 +
                if (pos1 < (0x3F - 16)) {
                    0x40 + 16
                } else {
                    0x41 + 16
                })
        })
    }
    // Compatibility ideographs
    if (inRange16(bmp, 0xF900u.toUShort(), 0xFB00u.toUShort())) {
        return position(((GBK_BOTTOM).sliceArray(0 until 21)).asList(), bmp)?.let({ pos1 ->
            if (pos1 < 5) {
                // end of second to last row
                Pair(0xFD, pos1 + (190 - 94 - 5 + 0x41))
            } else {
                // last row
                Pair(0xFE, pos1 + (0x40 - 5))
            }
        })
    }
    // Handle everything below U+02CA, which is in GBK_OTHER.
    if (bmp < 0x02CAu.toUShort()) {
        if (inRange16(bmp, 0x00E0u.toUShort(), 0x0262u.toUShort()) && bmp != 0x00F7u.toUShort()) {
            // Pinyin except U+1E3F
            when (val matchVal1 = position(GB2312_PINYIN.asList(), bmp)) {
                null -> {}
                else -> {
                    val pos1 = matchVal1
                    return Pair(0xA8, pos1 + 0xA1)
                }
            }
        } else if (inInclusiveRange16(bmp, 0x00A4u.toUShort(), 0x00F7u.toUShort()) || inInclusiveRange16(bmp, 0x02C7u.toUShort(), 0x02C9u.toUShort())) {
            // Diacritics and Latin 1 symbols
            when (val matchVal2 = position(((GB2312_SYMBOLS).sliceArray(3 until (0xAC - 0x60))).asList(), bmp)) {
                null -> {}
                else -> {
                    val pos2 = matchVal2
                    return Pair(0xA1, pos2 + 0xA1 + 3)
                }
            }
        }
        return null
    }
    if (inInclusiveRange16(bmp, 0xE78Du.toUShort(), 0xE864u.toUShort())) {
        // The array is sorted but short, so let's do linear search.
        when (val matchVal3 = position(GB18030_2022_OVERRIDE_PUA, bmp)) {
            null -> {}
            else -> {
                val pos3 = matchVal3
                val pair = GB18030_2022_OVERRIDE_BYTES[pos3]
                return Pair(pair[0].into(), pair[1].into())
            }
        }
    } else if (bmp >= 0xFE17u.toUShort()) {
        // Various brackets, all in full-width regions
        when (val matchVal4 = position(GB2312_SYMBOLS_AFTER_GREEK.asList(), bmp)) {
            null -> {}
            else -> {
                val pos4 = matchVal4
                return Pair(0xA6, pos4 + (0x9F - 0x60 + 0xA1))
            }
        }
    } else if (bmp == 0x1E3Fu.toUShort()) {
        // The one Pinyin placed elsewhere on the BMP
        return Pair(0xA8, 0x7B - 0x60 + 0xA1)
    } else if (inRange16(bmp, 0xA000u.toUShort(), 0xD800u.toUShort())) {
        // Since Korean has usage in China, let's spend a branch to fast-track
        // Hangul.
        return null
    }
    // GB2312 other (except bottom PUA and PUA between Hanzi levels).
    when (val matchVal5 = gb2312OtherEncode(bmp)) {
        null -> {}
        else -> {
            val otherPointer = matchVal5
            val otherLead = otherPointer.toInt() / 94
            val otherTrail = otherPointer.toInt() % 94
            return Pair(0xA2 + otherLead, 0xA1 + otherTrail)
        }
    }
    // At this point, we've handled all mappable characters above U+02D9 but
    // below U+2010. Let's check for that range in order to let lower BMP
    // characters used for minority languages in China avoid the subsequent
    // search that deals mainly with various symbols.
    if (inRange16(bmp, 0x02DAu.toUShort(), 0x2010u.toUShort())) {
        return null
    }
    // GBK other (except radicals and PUA in GBK_BOTTOM).
    when (val matchVal6 = gbkOtherEncode(bmp)) {
        null -> {}
        else -> {
            val otherPointer1 = matchVal6
            val otherLead1 = otherPointer1.toInt() / (190 - 94)
            val otherTrail1 = otherPointer1.toInt() % (190 - 94)
            val offset: Int =
                if (otherTrail1 < 0x3F) {
                    0x40
                } else {
                    0x41
                }
            return Pair(otherLead1 + (0x81 + 0x20), otherTrail1 + offset)
        }
    }
    // CJK Radicals Supplement, PUA, and U+9FBx ideographs in GBK_BOTTOM
    if (inInclusiveRange16(bmp, 0x2E81u.toUShort(), 0x2ECAu.toUShort()) || inInclusiveRange16(bmp, 0x9FB4u.toUShort(), 0x9FBBu.toUShort()) || inInclusiveRange16(bmp, 0xE816u.toUShort(), 0xE855u.toUShort())) {
        when (val matchVal7 = position(((GBK_BOTTOM).sliceArray(21 until GBK_BOTTOM.size)).asList(), bmp)) {
            null -> {}
            else -> {
                val pos5 = matchVal7
                val trail = pos5 + 16
                val offset1: Int =
                    if (trail < 0x3F) {
                        0x40
                    } else {
                        0x41
                    }
                return Pair(0xFE, trail + offset1)
            }
        }
    }
    // GB2312 bottom PUA
    val bmpMinusGb2312BottomPua = bmp.wrappingSub(0xE234u.toUShort())
    if (bmpMinusGb2312BottomPua <= (0xE4C5u.toUShort() - 0xE234u.toUShort())) {
        val puaLead = bmpMinusGb2312BottomPua.toInt() / 94
        val puaTrail = bmpMinusGb2312BottomPua.toInt() % 94
        return Pair(0x81 + 0x77 + puaLead, 0xA1 + puaTrail)
    }
    // PUA between Hanzi Levels
    val bmpMinusPuaBetweenHanzi = bmp.wrappingSub(0xE810u.toUShort())
    if (bmpMinusPuaBetweenHanzi < 5u.toUShort()) {
        return Pair(0x81 + 0x56, 0xFF - 5 + bmpMinusPuaBetweenHanzi.toInt())
    }
    return null
}

internal fun encodeHanzi(bmp: UShort, arg1: UShort): Pair<UByte, UByte> =
    when (val matchVal1 = gb2312Level1HanziEncode(bmp)) {
        null -> {
            when (val matchVal = gb2312Level2HanziEncode(bmp)) {
                null -> {
                    val (lead2, gbkTrail2) =
                        if (bmp < 0x72DCu.toUShort()) {
                            // Above GB2312
                            val pointer = gbkTopIdeographEncode(bmp).toInt()
                            val lead = (pointer / 190) + 0x81
                            val gbkTrail = pointer % 190
                            Pair(lead, gbkTrail)
                        } else {
                            // To the left of GB2312
                            val gbkLeftIdeographPointer = gbkLeftIdeographEncode(bmp).toInt()
                            val lead1 = (gbkLeftIdeographPointer / (190 - 94)) + (0x81 + 0x29)
                            val gbkTrail1 = gbkLeftIdeographPointer % (190 - 94)
                            Pair(lead1, gbkTrail1)
                        }
                    val offset =
                        if (gbkTrail2 < 0x3F) {
                            0x40
                        } else {
                            0x41
                        }
                    Pair(lead2.toUByte(), (gbkTrail2 + offset).toUByte())
                }
                else -> {
                    val hanziPointer = matchVal
                    val hanziLead = (hanziPointer / 94) + (0xD8)
                    val hanziTrail = (hanziPointer % 94) + 0xA1
                    Pair(hanziLead.toUByte(), hanziTrail.toUByte())
                }
            }
        }
        else -> {
            val lead3 = matchVal1.first
            val trail = matchVal1.second
            Pair(lead3, trail)
        }
    }

public open class Gb18030Encoder(
    public var extended: Boolean,
) {
    public open fun maxBufferLengthFromUtf16WithoutReplacement(u16Length: Int): Int? =
        if (this.extended) {
            u16Length.checkedMul(4)
        } else {
            // Need to add, because space check is done with the four-byte
            // assumption.
            checkedAdd(2, u16Length.checkedMul(2))
        }

    public open fun maxBufferLengthFromUtf8WithoutReplacement(byteLength: Int): Int? =
        if (this.extended) {
            // 1 to 1
            // 2 to 2
            // 3 to 2
            // 2 to 4 (worst)
            // 3 to 4
            // 4 to 4
            checkedAdd(2, byteLength.checkedMul(2))
        } else {
            // 1 to 1
            // 2 to 2
            // 3 to 2
            // Need to add, because space check is done with the four-byte
            // assumption.
            byteLength.checkedAdd(3)
        }

    public open fun encodeFromUtf8Raw(src: String, dst: MutableList<UByte>, last: Boolean): Triple<EncoderResult, Int, Int> {
        val source = Utf8Source.new(src)
        val dest = ByteDestination.new(dst)
        while (true) {
            when (val matchVal = source.copyAsciiToCheckSpaceFour(dest)) {
                is CopyAsciiResult.Stop -> {
                    val (ret) = matchVal
                    return ret
                }
                is CopyAsciiResult.GoOn -> {
                    var nonAscii = matchVal.value.first
                    var handle = matchVal.value.second
                    while (true) {
                        val destAgain =
                            when (nonAscii) {
                                is NonAscii.BmpExclAscii -> {
                                    val (bmp) = nonAscii
                                    run {
                                        val bmpMinusUnifiedStart = bmp.wrappingSub(0x4E00u.toUShort())
                                        if (bmpMinusUnifiedStart < (0x9FA6u.toUShort() - 0x4E00u.toUShort())) {
                                            // CJK Unified Ideographs
                                            // Can't fail now, since all are
                                            // mapped.
                                            val (lead, trail) = encodeHanzi(bmp, bmpMinusUnifiedStart)
                                            handle.writeTwo(lead, trail)
                                        } else if (bmp == 0xE5E5u.toUShort()) {
                                            // It's not optimal to check for the unmappable
                                            // and for euro at this stage, but getting
                                            // the out of the way makes the rest of the
                                            // code less messy.
                                            return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                        } else if (bmp == 0x20ACu.toUShort() && !this.extended) {
                                            handle.writeOne(0x80u.toUByte())
                                        } else {
                                            when (val matchVal1 = gbkEncodeNonUnified(bmp)) {
                                                null -> {
                                                    if (!this.extended) {
                                                        return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                                    }
                                                    val rangePointer = gb18030RangeEncode(bmp)
                                                    val first = rangePointer / (10 * 126 * 10)
                                                    val remFirst = rangePointer % (10 * 126 * 10)
                                                    val second = remFirst / (10 * 126)
                                                    val remSecond = remFirst % (10 * 126)
                                                    val third = remSecond / 10
                                                    val fourth = remSecond % 10
                                                    handle.writeFour((first + 0x81).toUByte(), (second + 0x30).toUByte(), (third + 0x81).toUByte(), (fourth + 0x30).toUByte())
                                                }
                                                else -> {
                                                    val lead1 = matchVal1.first
                                                    val trail1 = matchVal1.second
                                                    handle.writeTwo(lead1.toUByte(), trail1.toUByte())
                                                }
                                            }
                                        }
                                    }
                                }
                                is NonAscii.Astral -> {
                                    val (astral) = nonAscii
                                    run {
                                        if (!this.extended) {
                                            return Triple(EncoderResult.Unmappable(astral), source.consumed(), handle.written())
                                        }
                                        val rangePointer1 = astral.code + (189000 - 0x10000)
                                        val first1 = rangePointer1 / (10 * 126 * 10)
                                        val remFirst1 = rangePointer1 % (10 * 126 * 10)
                                        val second1 = remFirst1 / (10 * 126)
                                        val remSecond1 = remFirst1 % (10 * 126)
                                        val third1 = remSecond1 / 10
                                        val fourth1 = remSecond1 % 10
                                        handle.writeFour((first1 + 0x81).toUByte(), (second1 + 0x30).toUByte(), (third1 + 0x81).toUByte(), (fourth1 + 0x30).toUByte())
                                    }
                                }
                            }
                        when (val matchVal2 = source.checkAvailable()) {
                            is Space.Full -> {
                                val (srcConsumed) = matchVal2
                                return Triple(EncoderResult.InputEmpty, srcConsumed, destAgain.written())
                            }
                            is Space.Available -> {
                                val (sourceHandle) = matchVal2
                                when (val matchVal3 = destAgain.checkSpaceFour()) {
                                    is Space.Full -> {
                                        val (dstWritten) = matchVal3
                                        return Triple(EncoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                                    }
                                    is Space.Available -> {
                                        var (destinationHandle) = matchVal3
                                        try {
                                            var (c, unreadHandle) = sourceHandle.readEnum()
                                            val sourceAgain = unreadHandle.commit()
                                            while (true) {
                                                val ascii =
                                                    when (c) {
                                                        is Unicode.NonAscii -> {
                                                            val (nonAsciiAgain) = c
                                                            nonAscii = nonAsciiAgain
                                                            handle = destinationHandle
                                                            continue
                                                        }
                                                        is Unicode.Ascii -> {
                                                            val (a) = c
                                                            a
                                                        }
                                                    }
                                                val destAgainAgain = destinationHandle.writeOne(ascii)
                                                if (false && ascii < 60) {
                                                    when (val matchVal4 = sourceAgain.checkAvailable()) {
                                                        is Space.Full -> {
                                                            val (srcConsumedAgain) = matchVal4
                                                            return Triple(EncoderResult.InputEmpty, srcConsumedAgain, destAgainAgain.written())
                                                        }
                                                        is Space.Available -> {
                                                            val (sourceHandleAgain) = matchVal4
                                                            when (val matchVal5 = destAgainAgain.checkSpaceFour()) {
                                                                is Space.Full -> {
                                                                    val (dstWrittenAgain) = matchVal5
                                                                    return Triple(EncoderResult.OutputFull, sourceHandleAgain.consumed(), dstWrittenAgain)
                                                                }
                                                                is Space.Available -> {
                                                                    val (destinationHandleAgain) = matchVal5
                                                                    run {
                                                                        val (cAgain, unreadHandleAgain) = sourceHandleAgain.readEnum()
                                                                        c = cAgain
                                                                        destinationHandle = destinationHandleAgain
                                                                        continue
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                continue
                                            }
                                        } finally {
                                                                                    matchVal3.value = destinationHandle
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public open fun encodeFromUtf16Raw(src: List<UShort>, dst: MutableList<UByte>, last: Boolean): Triple<EncoderResult, Int, Int> {
        val source = Utf16Source.new(src)
        val dest = ByteDestination.new(dst)
        while (true) {
            when (val matchVal = source.copyAsciiToCheckSpaceFour(dest)) {
                is CopyAsciiResult.Stop -> {
                    val (ret) = matchVal
                    return ret
                }
                is CopyAsciiResult.GoOn -> {
                    var nonAscii = matchVal.value.first
                    var handle = matchVal.value.second
                    while (true) {
                        val destAgain =
                            when (nonAscii) {
                                is NonAscii.BmpExclAscii -> {
                                    val (bmp) = nonAscii
                                    run {
                                        val bmpMinusUnifiedStart = bmp.wrappingSub(0x4E00u.toUShort())
                                        if (bmpMinusUnifiedStart < (0x9FA6u.toUShort() - 0x4E00u.toUShort())) {
                                            val (lead, trail) = encodeHanzi(bmp, bmpMinusUnifiedStart)
                                            handle.writeTwo(lead, trail)
                                        } else if (bmp == 0xE5E5u.toUShort()) {
                                            return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                        } else if (bmp == 0x20ACu.toUShort() && !this.extended) {
                                            handle.writeOne(0x80u.toUByte())
                                        } else {
                                            when (val matchVal1 = gbkEncodeNonUnified(bmp)) {
                                                null -> {
                                                    if (!this.extended) {
                                                        return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                                    }
                                                    val rangePointer = gb18030RangeEncode(bmp)
                                                    val first = rangePointer / (10 * 126 * 10)
                                                    val remFirst = rangePointer % (10 * 126 * 10)
                                                    val second = remFirst / (10 * 126)
                                                    val remSecond = remFirst % (10 * 126)
                                                    val third = remSecond / 10
                                                    val fourth = remSecond % 10
                                                    handle.writeFour((first + 0x81).toUByte(), (second + 0x30).toUByte(), (third + 0x81).toUByte(), (fourth + 0x30).toUByte())
                                                }
                                                else -> {
                                                    val lead1 = matchVal1.first
                                                    val trail1 = matchVal1.second
                                                    handle.writeTwo(lead1.toUByte(), trail1.toUByte())
                                                }
                                            }
                                        }
                                    }
                                }
                                is NonAscii.Astral -> {
                                    val (astral) = nonAscii
                                    run {
                                        if (!this.extended) {
                                            return Triple(EncoderResult.Unmappable(astral), source.consumed(), handle.written())
                                        }
                                        val rangePointer1 = astral.code + (189000 - 0x10000)
                                        val first1 = rangePointer1 / (10 * 126 * 10)
                                        val remFirst1 = rangePointer1 % (10 * 126 * 10)
                                        val second1 = remFirst1 / (10 * 126)
                                        val remSecond1 = remFirst1 % (10 * 126)
                                        val third1 = remSecond1 / 10
                                        val fourth1 = remSecond1 % 10
                                        handle.writeFour((first1 + 0x81).toUByte(), (second1 + 0x30).toUByte(), (third1 + 0x81).toUByte(), (fourth1 + 0x30).toUByte())
                                    }
                                }
                            }
                        when (val matchVal2 = source.checkAvailable()) {
                            is Space.Full -> {
                                val (srcConsumed) = matchVal2
                                return Triple(EncoderResult.InputEmpty, srcConsumed, destAgain.written())
                            }
                            is Space.Available -> {
                                val (sourceHandle) = matchVal2
                                when (val matchVal3 = destAgain.checkSpaceFour()) {
                                    is Space.Full -> {
                                        val (dstWritten) = matchVal3
                                        return Triple(EncoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                                    }
                                    is Space.Available -> {
                                        var (destinationHandle) = matchVal3
                                        try {
                                            var (c, unreadHandle) = sourceHandle.readEnum()
                                            val sourceAgain = unreadHandle.commit()
                                            while (true) {
                                                val ascii =
                                                    when (c) {
                                                        is Unicode.NonAscii -> {
                                                            val (nonAsciiAgain) = c
                                                            nonAscii = nonAsciiAgain
                                                            handle = destinationHandle
                                                            continue
                                                        }
                                                        is Unicode.Ascii -> {
                                                            val (a) = c
                                                            a
                                                        }
                                                    }
                                                val destAgainAgain = destinationHandle.writeOne(ascii)
                                                if (false && ascii < 60) {
                                                    when (val matchVal4 = sourceAgain.checkAvailable()) {
                                                        is Space.Full -> {
                                                            val (srcConsumedAgain) = matchVal4
                                                            return Triple(EncoderResult.InputEmpty, srcConsumedAgain, destAgainAgain.written())
                                                        }
                                                        is Space.Available -> {
                                                            val (sourceHandleAgain) = matchVal4
                                                            when (val matchVal5 = destAgainAgain.checkSpaceFour()) {
                                                                is Space.Full -> {
                                                                    val (dstWrittenAgain) = matchVal5
                                                                    return Triple(EncoderResult.OutputFull, sourceHandleAgain.consumed(), dstWrittenAgain)
                                                                }
                                                                is Space.Available -> {
                                                                    val (destinationHandleAgain) = matchVal5
                                                                    run {
                                                                        val (cAgain, unreadHandleAgain) = sourceHandleAgain.readEnum()
                                                                        c = cAgain
                                                                        destinationHandle = destinationHandleAgain
                                                                        continue
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                continue
                                            }
                                        } finally {
                                                                                    matchVal3.value = destinationHandle
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public companion object {
        public fun new(encoding: Encoding, extendedRange: Boolean): Encoder = Encoder.new(encoding, VariantEncoder.Gb18030(Gb18030Encoder(extended = extendedRange)))
    }
}
