package io.github.kotlinmania.encodingrs

import io.github.kotlinmania.encodingrs.data.SINGLE_BYTE_DATA
import io.github.kotlinmania.encodingrs.variant.VariantEncoding

/**
 * This has to be the max length of an NCR instead of max
 * minus one, because we can't rely on getting the minus
 * one from the space reserved for the current unmappable,
 * because the ISO-2022-JP encoder can fill up that space
 * with a state transition escape.
 */
public val NCR_EXTRA: Int = 10

// &#1114111;
// BEGIN GENERATED CODE. PLEASE DO NOT EDIT.
// Instead, please regenerate using generate-encoding-data.py
public val LONGEST_LABEL_LENGTH: Int = 19

// cseucpkdfmtjapanese

/**
 * The initializer for the [Big5](static.BIG5.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var BIG5_INIT: Encoding = Encoding(name = "Big5", variant = VariantEncoding.Big5)

/**
 * The Big5 encoding.
 *
 * This is Big5 with HKSCS with mappings to more recent Unicode assignments
 * instead of the Private Use Area code points that have been used historically.
 * It is believed to be able to decode existing Web content in a way that makes
 * sense.
 *
 * To avoid form submissions generating data that Web servers don't understand,
 * the encoder doesn't use the HKSCS byte sequences that precede the unextended
 * Big5 in the lexical order.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/big5.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/big5-bmp.html)
 *
 * This encoding is designed to be suited for decoding the Windows code page 950
 * and its HKSCS patched "951" variant such that the text makes sense, given
 * assignments that Unicode has made after those encodings used Private Use
 * Area characters.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var BIG5: Encoding = BIG5_INIT

/**
 * The initializer for the [EUC-JP](static.EUC_JP.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var EUC_JP_INIT: Encoding = Encoding(name = "EUC-JP", variant = VariantEncoding.EucJp)

/**
 * The EUC-JP encoding.
 *
 * This is the legacy Unix encoding for Japanese.
 *
 * For compatibility with Web servers that don't expect three-byte sequences
 * in form submissions, the encoder doesn't generate three-byte sequences.
 * That is, the JIS X 0212 support is decode-only.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/euc-jp.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/euc-jp-bmp.html)
 *
 * This encoding roughly matches the Windows code page 20932. There are error
 * handling differences and a handful of 2-byte sequences that decode differently.
 * Additionall, Windows doesn't support 3-byte sequences.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var EUC_JP: Encoding = EUC_JP_INIT

/**
 * The initializer for the [EUC-KR](static.EUC_KR.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var EUC_KR_INIT: Encoding = Encoding(name = "EUC-KR", variant = VariantEncoding.EucKr)

/**
 * The EUC-KR encoding.
 *
 * This is the Korean encoding for Windows. It extends the Unix legacy encoding
 * for Korean, based on KS X 1001 (which also formed the base of MacKorean on Mac OS
 * Classic), with all the characters from the Hangul Syllables block of Unicode.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/euc-kr.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/euc-kr-bmp.html)
 *
 * This encoding matches the Windows code page 949, except Windows decodes byte 0x80
 * to U+0080 and some byte sequences that are error per the Encoding Standard to
 * the question mark or the Private Use Area.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var EUC_KR: Encoding = EUC_KR_INIT

/**
 * The initializer for the [GBK](static.GBK.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var GBK_INIT: Encoding = Encoding(name = "GBK", variant = VariantEncoding.Gbk)

/**
 * The GBK encoding.
 *
 * The decoder for this encoding is the same as the decoder for gb18030.
 * The encoder side of this encoding is GBK with Windows code page 936 euro
 * sign behavior and with the changes to two-byte sequences made in GB18030-2022.
 * GBK extends GB2312-80 to cover the CJK Unified Ideographs Unicode block as
 * well as a handful of ideographs from the CJK Unified Ideographs Extension A
 * and CJK Compatibility Ideographs blocks.
 *
 * Unlike e.g. in the case of ISO-8859-1 and windows-1252, GBK encoder wasn't
 * unified with the gb18030 encoder in the Encoding Standard out of concern
 * that servers that expect GBK form submissions might not be able to handle
 * the four-byte sequences.
 *
 * [Index visualization for the two-byte sequences](https://encoding.spec.whatwg.org/gb18030.html),
 * [Visualization of BMP coverage of the two-byte index](https://encoding.spec.whatwg.org/gb18030-bmp.html)
 *
 * The encoder of this encoding roughly matches the Windows code page 936.
 * The decoder side is a superset.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var GBK: Encoding = GBK_INIT

/**
 * The initializer for the [IBM866](static.IBM866.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var IBM866_INIT: Encoding = Encoding(name = "IBM866", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.ibm866, 0x0440u.toUShort(), 96u.toUByte(), 16u.toUByte()))

/**
 * The IBM866 encoding.
 *
 * This the most notable one of the DOS Cyrillic code pages. It has the same
 * box drawing characters as code page 437, so it can be used for decoding
 * DOS-era ASCII + box drawing data.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/ibm866.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/ibm866-bmp.html)
 *
 * This encoding matches the Windows code page 866.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var IBM866: Encoding = IBM866_INIT

/**
 * The initializer for the [ISO-2022-JP](static.ISO_2022_JP.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var ISO_2022_JP_INIT: Encoding = Encoding(name = "ISO-2022-JP", variant = VariantEncoding.Iso2022Jp)

/**
 * The ISO-2022-JP encoding.
 *
 * This the primary pre-UTF-8 encoding for Japanese email. It uses the ASCII
 * byte range to encode non-Basic Latin characters. It's the only encoding
 * supported by this crate whose encoder is stateful.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/jis0208.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/jis0208-bmp.html)
 *
 * This encoding roughly matches the Windows code page 50220. Notably, Windows
 * uses U+30FB in place of the REPLACEMENT CHARACTER and otherwise differs in
 * error handling.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var ISO_2022_JP: Encoding = ISO_2022_JP_INIT

/**
 * The initializer for the [ISO-8859-10](static.ISO_8859_10.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var ISO_8859_10_INIT: Encoding = Encoding(name = "ISO-8859-10", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.iso885910, 0x00DAu.toUShort(), 90u.toUByte(), 6u.toUByte()))

/**
 * The ISO-8859-10 encoding.
 *
 * This is the Nordic part of the ISO/IEC 8859 encoding family. This encoding
 * is also known as Latin 6.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/iso-8859-10.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/iso-8859-10-bmp.html)
 *
 * The Windows code page number for this encoding is 28600, but kernel32.dll
 * does not support this encoding.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var ISO_8859_10: Encoding = ISO_8859_10_INIT

/**
 * The initializer for the [ISO-8859-13](static.ISO_8859_13.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var ISO_8859_13_INIT: Encoding = Encoding(name = "ISO-8859-13", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.iso885913, 0x00DFu.toUShort(), 95u.toUByte(), 1u.toUByte()))

/**
 * The ISO-8859-13 encoding.
 *
 * This is the Baltic part of the ISO/IEC 8859 encoding family. This encoding
 * is also known as Latin 7.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/iso-8859-13.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/iso-8859-13-bmp.html)
 *
 * This encoding matches the Windows code page 28603, except Windows decodes
 * unassigned code points to the Private Use Area of Unicode.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var ISO_8859_13: Encoding = ISO_8859_13_INIT

/**
 * The initializer for the [ISO-8859-14](static.ISO_8859_14.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var ISO_8859_14_INIT: Encoding = Encoding(name = "ISO-8859-14", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.iso885914, 0x00DFu.toUShort(), 95u.toUByte(), 17u.toUByte()))

/**
 * The ISO-8859-14 encoding.
 *
 * This is the Celtic part of the ISO/IEC 8859 encoding family. This encoding
 * is also known as Latin 8.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/iso-8859-14.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/iso-8859-14-bmp.html)
 *
 * The Windows code page number for this encoding is 28604, but kernel32.dll
 * does not support this encoding.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var ISO_8859_14: Encoding = ISO_8859_14_INIT

/**
 * The initializer for the [ISO-8859-15](static.ISO_8859_15.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var ISO_8859_15_INIT: Encoding = Encoding(name = "ISO-8859-15", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.iso885915, 0x00BFu.toUShort(), 63u.toUByte(), 65u.toUByte()))

/**
 * The ISO-8859-15 encoding.
 *
 * This is the revised Western European part of the ISO/IEC 8859 encoding
 * family. This encoding is also known as Latin 9.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/iso-8859-15.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/iso-8859-15-bmp.html)
 *
 * This encoding matches the Windows code page 28605.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var ISO_8859_15: Encoding = ISO_8859_15_INIT

/**
 * The initializer for the [ISO-8859-16](static.ISO_8859_16.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var ISO_8859_16_INIT: Encoding = Encoding(name = "ISO-8859-16", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.iso885916, 0x00DFu.toUShort(), 95u.toUByte(), 4u.toUByte()))

/**
 * The ISO-8859-16 encoding.
 *
 * This is the South-Eastern European part of the ISO/IEC 8859 encoding
 * family. This encoding is also known as Latin 10.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/iso-8859-16.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/iso-8859-16-bmp.html)
 *
 * The Windows code page number for this encoding is 28606, but kernel32.dll
 * does not support this encoding.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var ISO_8859_16: Encoding = ISO_8859_16_INIT

/**
 * The initializer for the [ISO-8859-2](static.ISO_8859_2.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var ISO_8859_2_INIT: Encoding = Encoding(name = "ISO-8859-2", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.iso88592, 0x00DFu.toUShort(), 95u.toUByte(), 1u.toUByte()))

/**
 * The ISO-8859-2 encoding.
 *
 * This is the Central European part of the ISO/IEC 8859 encoding family. This encoding is also known as Latin 2.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/iso-8859-2.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/iso-8859-2-bmp.html)
 *
 * This encoding matches the Windows code page 28592.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var ISO_8859_2: Encoding = ISO_8859_2_INIT

/**
 * The initializer for the [ISO-8859-3](static.ISO_8859_3.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var ISO_8859_3_INIT: Encoding = Encoding(name = "ISO-8859-3", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.iso88593, 0x00DFu.toUShort(), 95u.toUByte(), 4u.toUByte()))

/**
 * The ISO-8859-3 encoding.
 *
 * This is the South European part of the ISO/IEC 8859 encoding family. This encoding is also known as Latin 3.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/iso-8859-3.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/iso-8859-3-bmp.html)
 *
 * This encoding matches the Windows code page 28593.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var ISO_8859_3: Encoding = ISO_8859_3_INIT

/**
 * The initializer for the [ISO-8859-4](static.ISO_8859_4.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var ISO_8859_4_INIT: Encoding = Encoding(name = "ISO-8859-4", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.iso88594, 0x00DFu.toUShort(), 95u.toUByte(), 1u.toUByte()))

/**
 * The ISO-8859-4 encoding.
 *
 * This is the North European part of the ISO/IEC 8859 encoding family. This encoding is also known as Latin 4.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/iso-8859-4.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/iso-8859-4-bmp.html)
 *
 * This encoding matches the Windows code page 28594.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var ISO_8859_4: Encoding = ISO_8859_4_INIT

/**
 * The initializer for the [ISO-8859-5](static.ISO_8859_5.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var ISO_8859_5_INIT: Encoding = Encoding(name = "ISO-8859-5", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.iso88595, 0x040Eu.toUShort(), 46u.toUByte(), 66u.toUByte()))

/**
 * The ISO-8859-5 encoding.
 *
 * This is the Cyrillic part of the ISO/IEC 8859 encoding family.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/iso-8859-5.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/iso-8859-5-bmp.html)
 *
 * This encoding matches the Windows code page 28595.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var ISO_8859_5: Encoding = ISO_8859_5_INIT

/**
 * The initializer for the [ISO-8859-6](static.ISO_8859_6.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var ISO_8859_6_INIT: Encoding = Encoding(name = "ISO-8859-6", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.iso88596, 0x0621u.toUShort(), 65u.toUByte(), 26u.toUByte()))

/**
 * The ISO-8859-6 encoding.
 *
 * This is the Arabic part of the ISO/IEC 8859 encoding family.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/iso-8859-6.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/iso-8859-6-bmp.html)
 *
 * This encoding matches the Windows code page 28596, except Windows decodes
 * unassigned code points to the Private Use Area of Unicode.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var ISO_8859_6: Encoding = ISO_8859_6_INIT

/**
 * The initializer for the [ISO-8859-7](static.ISO_8859_7.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var ISO_8859_7_INIT: Encoding = Encoding(name = "ISO-8859-7", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.iso88597, 0x03A3u.toUShort(), 83u.toUByte(), 44u.toUByte()))

/**
 * The ISO-8859-7 encoding.
 *
 * This is the Greek part of the ISO/IEC 8859 encoding family.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/iso-8859-7.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/iso-8859-7-bmp.html)
 *
 * This encoding roughly matches the Windows code page 28597. Windows decodes
 * unassigned code points, the currency signs at 0xA4 and 0xA5 as well as
 * 0xAA, which should be U+037A GREEK YPOGEGRAMMENI, to the Private Use Area
 * of Unicode. Windows decodes 0xA1 to U+02BD MODIFIER LETTER REVERSED COMMA
 * instead of U+2018 LEFT SINGLE QUOTATION MARK and 0xA2 to U+02BC MODIFIER
 * LETTER APOSTROPHE instead of U+2019 RIGHT SINGLE QUOTATION MARK.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var ISO_8859_7: Encoding = ISO_8859_7_INIT

/**
 * The initializer for the [ISO-8859-8](static.ISO_8859_8.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var ISO_8859_8_INIT: Encoding = Encoding(name = "ISO-8859-8", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.iso88598, 0x05D0u.toUShort(), 96u.toUByte(), 27u.toUByte()))

/**
 * The ISO-8859-8 encoding.
 *
 * This is the Hebrew part of the ISO/IEC 8859 encoding family in visual order.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/iso-8859-8.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/iso-8859-8-bmp.html)
 *
 * This encoding roughly matches the Windows code page 28598. Windows decodes
 * 0xAF to OVERLINE instead of MACRON and 0xFE and 0xFD to the Private Use
 * Area instead of LRM and RLM. Windows decodes unassigned code points to
 * the private use area.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var ISO_8859_8: Encoding = ISO_8859_8_INIT

/**
 * The initializer for the [ISO-8859-8-I](static.ISO_8859_8_I.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var ISO_8859_8_I_INIT: Encoding = Encoding(name = "ISO-8859-8-I", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.iso88598, 0x05D0u.toUShort(), 96u.toUByte(), 27u.toUByte()))

/**
 * The ISO-8859-8-I encoding.
 *
 * This is the Hebrew part of the ISO/IEC 8859 encoding family in logical order.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/iso-8859-8.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/iso-8859-8-bmp.html)
 *
 * This encoding roughly matches the Windows code page 38598. Windows decodes
 * 0xAF to OVERLINE instead of MACRON and 0xFE and 0xFD to the Private Use
 * Area instead of LRM and RLM. Windows decodes unassigned code points to
 * the private use area.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var ISO_8859_8_I: Encoding = ISO_8859_8_I_INIT

/**
 * The initializer for the [KOI8-R](static.KOI8_R.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var KOI8_R_INIT: Encoding = Encoding(name = "KOI8-R", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.koi8R, 0x044Eu.toUShort(), 64u.toUByte(), 1u.toUByte()))

/**
 * The KOI8-R encoding.
 *
 * This is an encoding for Russian from [RFC 1489](https://tools.ietf.org/html/rfc1489).
 *
 * [Index visualization](https://encoding.spec.whatwg.org/koi8-r.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/koi8-r-bmp.html)
 *
 * This encoding matches the Windows code page 20866.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var KOI8_R: Encoding = KOI8_R_INIT

/**
 * The initializer for the [KOI8-U](static.KOI8_U.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var KOI8_U_INIT: Encoding = Encoding(name = "KOI8-U", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.koi8U, 0x044Eu.toUShort(), 64u.toUByte(), 1u.toUByte()))

/**
 * The KOI8-U encoding.
 *
 * This is an encoding for Ukrainian adapted from KOI8-R.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/koi8-u.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/koi8-u-bmp.html)
 *
 * This encoding matches the Windows code page 21866.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var KOI8_U: Encoding = KOI8_U_INIT

/**
 * The initializer for the [ShiftJis](static.SHIFT_JIS.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var SHIFT_JIS_INIT: Encoding = Encoding(name = "Shift_JIS", variant = VariantEncoding.ShiftJis)

/**
 * The ShiftJis encoding.
 *
 * This is the Japanese encoding for Windows.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/shiftJis.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/shiftJis-bmp.html)
 *
 * This encoding matches the Windows code page 932, except Windows decodes some byte
 * sequences that are error per the Encoding Standard to the question mark or the
 * Private Use Area and generally uses U+30FB in place of the REPLACEMENT CHARACTER.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var SHIFT_JIS: Encoding = SHIFT_JIS_INIT

/**
 * The initializer for the [UTF-16BE](static.UTF_16BE.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var UTF_16BE_INIT: Encoding = Encoding(name = "UTF-16BE", variant = VariantEncoding.Utf16Be)

/**
 * The UTF-16BE encoding.
 *
 * This decode-only encoding uses 16-bit code units due to Unicode originally
 * having been designed as a 16-bit reportoire. In the absence of a byte order
 * mark the big endian byte order is assumed.
 *
 * There is no corresponding encoder in this crate or in the Encoding
 * Standard. The output encoding of this encoding is UTF-8.
 *
 * This encoding matches the Windows code page 1201.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var UTF_16BE: Encoding = UTF_16BE_INIT

/**
 * The initializer for the [UTF-16LE](static.UTF_16LE.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var UTF_16LE_INIT: Encoding = Encoding(name = "UTF-16LE", variant = VariantEncoding.Utf16Le)

/**
 * The UTF-16LE encoding.
 *
 * This decode-only encoding uses 16-bit code units due to Unicode originally
 * having been designed as a 16-bit reportoire. In the absence of a byte order
 * mark the little endian byte order is assumed.
 *
 * There is no corresponding encoder in this crate or in the Encoding
 * Standard. The output encoding of this encoding is UTF-8.
 *
 * This encoding matches the Windows code page 1200.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var UTF_16LE: Encoding = UTF_16LE_INIT

/**
 * The initializer for the [UTF-8](static.UTF_8.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var UTF_8_INIT: Encoding = Encoding(name = "UTF-8", variant = VariantEncoding.Utf8)

/**
 * The UTF-8 encoding.
 *
 * This is the encoding that should be used for all new development it can
 * represent all of Unicode.
 *
 * This encoding matches the Windows code page 65001, except Windows differs
 * in the number of errors generated for some erroneous byte sequences.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var UTF_8: Encoding = UTF_8_INIT

/**
 * The initializer for the [gb18030](static.GB18030.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var GB18030_INIT: Encoding = Encoding(name = "gb18030", variant = VariantEncoding.Gb18030)

/**
 * The gb18030 encoding.
 *
 * This encoding matches GB18030-2022 except the two-byte sequence 0xA3 0xA0
 * maps to U+3000 for compatibility with existing Web content and the four-byte
 * sequences for the non-PUA characters that got two-byte sequences still decode
 * to the same non-PUA characters as in GB18030-2005. As a result, this encoding
 * can represent all of Unicode except for 19 private-use characters.
 *
 * [Index visualization for the two-byte sequences](https://encoding.spec.whatwg.org/gb18030.html),
 * [Visualization of BMP coverage of the two-byte index](https://encoding.spec.whatwg.org/gb18030-bmp.html)
 *
 * This encoding matches the Windows code page 54936.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var GB18030: Encoding = GB18030_INIT

/**
 * The initializer for the [macintosh](static.MACINTOSH.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var MACINTOSH_INIT: Encoding = Encoding(name = "macintosh", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.macintosh, 0x00CDu.toUShort(), 106u.toUByte(), 3u.toUByte()))

/**
 * The macintosh encoding.
 *
 * This is the MacRoman encoding from Mac OS Classic.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/macintosh.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/macintosh-bmp.html)
 *
 * This encoding matches the Windows code page 10000, except Windows decodes
 * 0xBD to U+2126 OHM SIGN instead of U+03A9 GREEK CAPITAL LETTER OMEGA.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var MACINTOSH: Encoding = MACINTOSH_INIT

/**
 * The initializer for the [replacement](static.REPLACEMENT.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var REPLACEMENT_INIT: Encoding = Encoding(name = "replacement", variant = VariantEncoding.Replacement)

/**
 * The replacement encoding.
 *
 * This decode-only encoding decodes all non-zero-length streams to a single
 * REPLACEMENT CHARACTER. Its purpose is to avoid the use of an
 * ASCII-compatible fallback encoding (typically windows-1252) for some
 * encodings that are no longer supported by the Web Platform and that
 * would be dangerous to treat as ASCII-compatible.
 *
 * There is no corresponding encoder. The output encoding of this encoding
 * is UTF-8.
 *
 * This encoding does not have a Windows code page number.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var REPLACEMENT: Encoding = REPLACEMENT_INIT

/**
 * The initializer for the [windows-1250](static.WINDOWS_1250.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var WINDOWS_1250_INIT: Encoding = Encoding(name = "windows-1250", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.windows1250, 0x00DCu.toUShort(), 92u.toUByte(), 2u.toUByte()))

/**
 * The windows-1250 encoding.
 *
 * This is the Central European encoding for Windows.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/windows-1250.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/windows-1250-bmp.html)
 *
 * This encoding matches the Windows code page 1250.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var WINDOWS_1250: Encoding = WINDOWS_1250_INIT

/**
 * The initializer for the [windows-1251](static.WINDOWS_1251.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var WINDOWS_1251_INIT: Encoding = Encoding(name = "windows-1251", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.windows1251, 0x0410u.toUShort(), 64u.toUByte(), 64u.toUByte()))

/**
 * The windows-1251 encoding.
 *
 * This is the Cyrillic encoding for Windows.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/windows-1251.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/windows-1251-bmp.html)
 *
 * This encoding matches the Windows code page 1251.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var WINDOWS_1251: Encoding = WINDOWS_1251_INIT

/**
 * The initializer for the [windows-1252](static.WINDOWS_1252.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var WINDOWS_1252_INIT: Encoding = Encoding(name = "windows-1252", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.windows1252, 0x00A0u.toUShort(), 32u.toUByte(), 96u.toUByte()))

/**
 * The windows-1252 encoding.
 *
 * This is the Western encoding for Windows. It is an extension of ISO-8859-1,
 * which is known as Latin 1.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/windows-1252.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/windows-1252-bmp.html)
 *
 * This encoding matches the Windows code page 1252.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var WINDOWS_1252: Encoding = WINDOWS_1252_INIT

/**
 * The initializer for the [windows-1253](static.WINDOWS_1253.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var WINDOWS_1253_INIT: Encoding = Encoding(name = "windows-1253", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.windows1253, 0x03A3u.toUShort(), 83u.toUByte(), 44u.toUByte()))

/**
 * The windows-1253 encoding.
 *
 * This is the Greek encoding for Windows. It is mostly an extension of
 * ISO-8859-7, but U+0386 is mapped to a different byte.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/windows-1253.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/windows-1253-bmp.html)
 *
 * This encoding matches the Windows code page 1253, except Windows decodes
 * unassigned code points to the Private Use Area of Unicode.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var WINDOWS_1253: Encoding = WINDOWS_1253_INIT

/**
 * The initializer for the [windows-1254](static.WINDOWS_1254.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var WINDOWS_1254_INIT: Encoding = Encoding(name = "windows-1254", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.windows1254, 0x00DFu.toUShort(), 95u.toUByte(), 17u.toUByte()))

/**
 * The windows-1254 encoding.
 *
 * This is the Turkish encoding for Windows. It is an extension of ISO-8859-9,
 * which is known as Latin 5.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/windows-1254.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/windows-1254-bmp.html)
 *
 * This encoding matches the Windows code page 1254.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var WINDOWS_1254: Encoding = WINDOWS_1254_INIT

/**
 * The initializer for the [windows-1255](static.WINDOWS_1255.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var WINDOWS_1255_INIT: Encoding = Encoding(name = "windows-1255", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.windows1255, 0x05D0u.toUShort(), 96u.toUByte(), 27u.toUByte()))

/**
 * The windows-1255 encoding.
 *
 * This is the Hebrew encoding for Windows. It is an extension of ISO-8859-8-I,
 * except for a currency sign swap.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/windows-1255.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/windows-1255-bmp.html)
 *
 * This encoding matches the Windows code page 1255, except Windows decodes
 * unassigned code points to the Private Use Area of Unicode.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var WINDOWS_1255: Encoding = WINDOWS_1255_INIT

/**
 * The initializer for the [windows-1256](static.WINDOWS_1256.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var WINDOWS_1256_INIT: Encoding = Encoding(name = "windows-1256", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.windows1256, 0x0621u.toUShort(), 65u.toUByte(), 22u.toUByte()))

/**
 * The windows-1256 encoding.
 *
 * This is the Arabic encoding for Windows.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/windows-1256.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/windows-1256-bmp.html)
 *
 * This encoding matches the Windows code page 1256.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var WINDOWS_1256: Encoding = WINDOWS_1256_INIT

/**
 * The initializer for the [windows-1257](static.WINDOWS_1257.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var WINDOWS_1257_INIT: Encoding = Encoding(name = "windows-1257", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.windows1257, 0x00DFu.toUShort(), 95u.toUByte(), 1u.toUByte()))

/**
 * The windows-1257 encoding.
 *
 * This is the Baltic encoding for Windows.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/windows-1257.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/windows-1257-bmp.html)
 *
 * This encoding matches the Windows code page 1257, except Windows decodes
 * unassigned code points to the Private Use Area of Unicode.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var WINDOWS_1257: Encoding = WINDOWS_1257_INIT

/**
 * The initializer for the [windows-1258](static.WINDOWS_1258.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var WINDOWS_1258_INIT: Encoding = Encoding(name = "windows-1258", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.windows1258, 0x00DFu.toUShort(), 95u.toUByte(), 4u.toUByte()))

/**
 * The windows-1258 encoding.
 *
 * This is the Vietnamese encoding for Windows.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/windows-1258.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/windows-1258-bmp.html)
 *
 * This encoding matches the Windows code page 1258 when used in the
 * non-normalizing mode. Unlike with the other single-byte encodings, the
 * result of decoding is not necessarily in Normalization Form C. On the
 * other hand, input in the Normalization Form C is not encoded without
 * replacement. In general, it's a bad idea to encode to encodings other
 * than UTF-8, but this encoding is especially hazardous to encode to.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var WINDOWS_1258: Encoding = WINDOWS_1258_INIT

/**
 * The initializer for the [windows-874](static.WINDOWS_874.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var WINDOWS_874_INIT: Encoding = Encoding(name = "windows-874", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.windows874, 0x0E01u.toUShort(), 33u.toUByte(), 58u.toUByte()))

/**
 * The windows-874 encoding.
 *
 * This is the Thai encoding for Windows. It is an extension of TIS-620 / ISO-8859-11.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/windows-874.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/windows-874-bmp.html)
 *
 * This encoding matches the Windows code page 874, except Windows decodes
 * unassigned code points to the Private Use Area of Unicode.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var WINDOWS_874: Encoding = WINDOWS_874_INIT

/**
 * The initializer for the [x-mac-cyrillic](static.X_MAC_CYRILLIC.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var X_MAC_CYRILLIC_INIT: Encoding = Encoding(name = "x-mac-cyrillic", variant = VariantEncoding.SingleByte(SINGLE_BYTE_DATA.xMacCyrillic, 0x0430u.toUShort(), 96u.toUByte(), 31u.toUByte()))

/**
 * The x-mac-cyrillic encoding.
 *
 * This is the MacUkrainian encoding from Mac OS Classic.
 *
 * [Index visualization](https://encoding.spec.whatwg.org/x-mac-cyrillic.html),
 * [Visualization of BMP coverage](https://encoding.spec.whatwg.org/x-mac-cyrillic-bmp.html)
 *
 * This encoding matches the Windows code page 10017.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var X_MAC_CYRILLIC: Encoding = X_MAC_CYRILLIC_INIT

/**
 * The initializer for the [x-user-defined](static.X_USER_DEFINED.html) encoding.
 *
 * For use only for taking the address of this form when
 * Rust prohibits the use of the non-`_INIT` form directly,
 * such as in initializers of other `static`s. If in doubt,
 * use the corresponding non-`_INIT` reference-typed `static`.
 *
 * This part of the public API will go away if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate or if Rust starts allowing static arrays
 * to be initialized with `public static FOO: Encoding`
 * items.
 */
public var X_USER_DEFINED_INIT: Encoding = Encoding(name = "x-user-defined", variant = VariantEncoding.UserDefined)

/**
 * The x-user-defined encoding.
 *
 * This encoding offsets the non-ASCII bytes by `0xF700` thereby decoding
 * them to the Private Use Area of Unicode. It was used for loading binary
 * data into a JavaScript string using `XMLHttpRequest` before XHR supported
 * the `"arraybuffer"` response type.
 *
 * This encoding does not have a Windows code page number.
 *
 * This will change from `static` to `const` if Rust changes
 * to make the referent of `public const FOO: Encoding`
 * unique cross-crate, so don't take the address of this
 * `static`.
 */
public var X_USER_DEFINED: Encoding = X_USER_DEFINED_INIT

public var LABELS_SORTED: List<String> = listOf("l1", "l2", "l3", "l4", "l5", "l6", "l9", "866", "mac", "koi", "gbk", "big5", "utf8", "koi8", "sjis", "ucs-2", "ms932", "cp866", "utf-8", "cp819", "ascii", "x-gbk", "greek", "cp1250", "cp1251", "latin1", "gb2312", "cp1252", "latin2", "cp1253", "latin3", "cp1254", "latin4", "cp1255", "csbig5", "latin5", "utf-16", "cp1256", "ibm866", "latin6", "cp1257", "cp1258", "greek8", "ibm819", "arabic", "visual", "korean", "euc-jp", "koi8-r", "koi8_r", "euc-kr", "x-sjis", "koi8-u", "hebrew", "tis-620", "gb18030", "ksc5601", "gb_2312", "dos-874", "cn-big5", "unicode", "chinese", "logical", "cskoi8r", "cseuckr", "koi8-ru", "x-cp1250", "ksc_5601", "x-cp1251", "iso88591", "csgb2312", "x-cp1252", "iso88592", "x-cp1253", "iso88593", "ecma-114", "x-cp1254", "iso88594", "x-cp1255", "iso88595", "x-x-big5", "x-cp1256", "csibm866", "iso88596", "x-cp1257", "iso88597", "asmo-708", "ecma-118", "elot_928", "x-cp1258", "iso88598", "iso88599", "cyrillic", "utf-16be", "utf-16le", "us-ascii", "ms_kanji", "x-euc-jp", "iso885910", "iso8859-1", "iso885911", "iso8859-2", "iso8859-3", "iso885913", "iso8859-4", "iso885914", "iso8859-5", "iso885915", "iso8859-6", "iso8859-7", "iso8859-8", "iso-ir-58", "iso8859-9", "csunicode", "macintosh", "shift-jis", "shift_jis", "iso-ir-100", "iso8859-10", "iso-ir-110", "gb_2312-80", "iso-8859-1", "iso_8859-1", "iso-ir-101", "iso8859-11", "iso-8859-2", "iso_8859-2", "hz-gb-2312", "iso-8859-3", "iso_8859-3", "iso8859-13", "iso-8859-4", "iso_8859-4", "iso8859-14", "iso-ir-144", "iso-8859-5", "iso_8859-5", "iso8859-15", "iso-8859-6", "iso_8859-6", "iso-ir-126", "iso-8859-7", "iso_8859-7", "iso-ir-127", "iso-ir-157", "iso-8859-8", "iso_8859-8", "iso-ir-138", "iso-ir-148", "iso-8859-9", "iso_8859-9", "iso-ir-109", "iso-ir-149", "big5-hkscs", "csshiftjis", "iso-8859-10", "iso-8859-11", "csisolatin1", "csisolatin2", "iso-8859-13", "csisolatin3", "iso-8859-14", "windows-874", "csisolatin4", "iso-8859-15", "iso_8859-15", "csisolatin5", "iso-8859-16", "csisolatin6", "windows-949", "csisolatin9", "csiso88596e", "csiso88598e", "unicodefffe", "unicodefeff", "csmacintosh", "csiso88596i", "csiso88598i", "windows-31j", "x-mac-roman", "iso-2022-cn", "iso-2022-jp", "csiso2022jp", "iso-2022-kr", "csiso2022kr", "replacement", "windows-1250", "windows-1251", "windows-1252", "windows-1253", "windows-1254", "windows-1255", "windows-1256", "windows-1257", "windows-1258", "iso-8859-6-e", "iso-8859-8-e", "iso-8859-6-i", "iso-8859-8-i", "sun_eu_greek", "csksc56011987", "unicode20utf8", "unicode11utf8", "ks_c_5601-1987", "ansi_x3.4-1968", "ks_c_5601-1989", "x-mac-cyrillic", "x-user-defined", "csiso58gb231280", "iso-10646-ucs-2", "iso_8859-1:1987", "iso_8859-2:1987", "iso_8859-6:1987", "iso_8859-7:1987", "iso_8859-3:1988", "iso_8859-4:1988", "iso_8859-5:1988", "iso_8859-8:1988", "x-unicode20utf8", "iso_8859-9:1989", "csisolatingreek", "x-mac-ukrainian", "iso-2022-cn-ext", "csisolatinarabic", "csisolatinhebrew", "unicode-1-1-utf-8", "csisolatincyrillic", "cseucpkdfmtjapanese")

public var ENCODINGS_IN_LABEL_SORT: List<Encoding> = listOf(WINDOWS_1252_INIT, ISO_8859_2_INIT, ISO_8859_3_INIT, ISO_8859_4_INIT, WINDOWS_1254_INIT, ISO_8859_10_INIT, ISO_8859_15_INIT, IBM866_INIT, MACINTOSH_INIT, KOI8_R_INIT, GBK_INIT, BIG5_INIT, UTF_8_INIT, KOI8_R_INIT, SHIFT_JIS_INIT, UTF_16LE_INIT, SHIFT_JIS_INIT, IBM866_INIT, UTF_8_INIT, WINDOWS_1252_INIT, WINDOWS_1252_INIT, GBK_INIT, ISO_8859_7_INIT, WINDOWS_1250_INIT, WINDOWS_1251_INIT, WINDOWS_1252_INIT, GBK_INIT, WINDOWS_1252_INIT, ISO_8859_2_INIT, WINDOWS_1253_INIT, ISO_8859_3_INIT, WINDOWS_1254_INIT, ISO_8859_4_INIT, WINDOWS_1255_INIT, BIG5_INIT, WINDOWS_1254_INIT, UTF_16LE_INIT, WINDOWS_1256_INIT, IBM866_INIT, ISO_8859_10_INIT, WINDOWS_1257_INIT, WINDOWS_1258_INIT, ISO_8859_7_INIT, WINDOWS_1252_INIT, ISO_8859_6_INIT, ISO_8859_8_INIT, EUC_KR_INIT, EUC_JP_INIT, KOI8_R_INIT, KOI8_R_INIT, EUC_KR_INIT, SHIFT_JIS_INIT, KOI8_U_INIT, ISO_8859_8_INIT, WINDOWS_874_INIT, GB18030_INIT, EUC_KR_INIT, GBK_INIT, WINDOWS_874_INIT, BIG5_INIT, UTF_16LE_INIT, GBK_INIT, ISO_8859_8_I_INIT, KOI8_R_INIT, EUC_KR_INIT, KOI8_U_INIT, WINDOWS_1250_INIT, EUC_KR_INIT, WINDOWS_1251_INIT, WINDOWS_1252_INIT, GBK_INIT, WINDOWS_1252_INIT, ISO_8859_2_INIT, WINDOWS_1253_INIT, ISO_8859_3_INIT, ISO_8859_6_INIT, WINDOWS_1254_INIT, ISO_8859_4_INIT, WINDOWS_1255_INIT, ISO_8859_5_INIT, BIG5_INIT, WINDOWS_1256_INIT, IBM866_INIT, ISO_8859_6_INIT, WINDOWS_1257_INIT, ISO_8859_7_INIT, ISO_8859_6_INIT, ISO_8859_7_INIT, ISO_8859_7_INIT, WINDOWS_1258_INIT, ISO_8859_8_INIT, WINDOWS_1254_INIT, ISO_8859_5_INIT, UTF_16BE_INIT, UTF_16LE_INIT, WINDOWS_1252_INIT, SHIFT_JIS_INIT, EUC_JP_INIT, ISO_8859_10_INIT, WINDOWS_1252_INIT, WINDOWS_874_INIT, ISO_8859_2_INIT, ISO_8859_3_INIT, ISO_8859_13_INIT, ISO_8859_4_INIT, ISO_8859_14_INIT, ISO_8859_5_INIT, ISO_8859_15_INIT, ISO_8859_6_INIT, ISO_8859_7_INIT, ISO_8859_8_INIT, GBK_INIT, WINDOWS_1254_INIT, UTF_16LE_INIT, MACINTOSH_INIT, SHIFT_JIS_INIT, SHIFT_JIS_INIT, WINDOWS_1252_INIT, ISO_8859_10_INIT, ISO_8859_4_INIT, GBK_INIT, WINDOWS_1252_INIT, WINDOWS_1252_INIT, ISO_8859_2_INIT, WINDOWS_874_INIT, ISO_8859_2_INIT, ISO_8859_2_INIT, REPLACEMENT_INIT, ISO_8859_3_INIT, ISO_8859_3_INIT, ISO_8859_13_INIT, ISO_8859_4_INIT, ISO_8859_4_INIT, ISO_8859_14_INIT, ISO_8859_5_INIT, ISO_8859_5_INIT, ISO_8859_5_INIT, ISO_8859_15_INIT, ISO_8859_6_INIT, ISO_8859_6_INIT, ISO_8859_7_INIT, ISO_8859_7_INIT, ISO_8859_7_INIT, ISO_8859_6_INIT, ISO_8859_10_INIT, ISO_8859_8_INIT, ISO_8859_8_INIT, ISO_8859_8_INIT, WINDOWS_1254_INIT, WINDOWS_1254_INIT, WINDOWS_1254_INIT, ISO_8859_3_INIT, EUC_KR_INIT, BIG5_INIT, SHIFT_JIS_INIT, ISO_8859_10_INIT, WINDOWS_874_INIT, WINDOWS_1252_INIT, ISO_8859_2_INIT, ISO_8859_13_INIT, ISO_8859_3_INIT, ISO_8859_14_INIT, WINDOWS_874_INIT, ISO_8859_4_INIT, ISO_8859_15_INIT, ISO_8859_15_INIT, WINDOWS_1254_INIT, ISO_8859_16_INIT, ISO_8859_10_INIT, EUC_KR_INIT, ISO_8859_15_INIT, ISO_8859_6_INIT, ISO_8859_8_INIT, UTF_16BE_INIT, UTF_16LE_INIT, MACINTOSH_INIT, ISO_8859_6_INIT, ISO_8859_8_I_INIT, SHIFT_JIS_INIT, MACINTOSH_INIT, REPLACEMENT_INIT, ISO_2022_JP_INIT, ISO_2022_JP_INIT, REPLACEMENT_INIT, REPLACEMENT_INIT, REPLACEMENT_INIT, WINDOWS_1250_INIT, WINDOWS_1251_INIT, WINDOWS_1252_INIT, WINDOWS_1253_INIT, WINDOWS_1254_INIT, WINDOWS_1255_INIT, WINDOWS_1256_INIT, WINDOWS_1257_INIT, WINDOWS_1258_INIT, ISO_8859_6_INIT, ISO_8859_8_INIT, ISO_8859_6_INIT, ISO_8859_8_I_INIT, ISO_8859_7_INIT, EUC_KR_INIT, UTF_8_INIT, UTF_8_INIT, EUC_KR_INIT, WINDOWS_1252_INIT, EUC_KR_INIT, X_MAC_CYRILLIC_INIT, X_USER_DEFINED_INIT, GBK_INIT, UTF_16LE_INIT, WINDOWS_1252_INIT, ISO_8859_2_INIT, ISO_8859_6_INIT, ISO_8859_7_INIT, ISO_8859_3_INIT, ISO_8859_4_INIT, ISO_8859_5_INIT, ISO_8859_8_INIT, UTF_8_INIT, WINDOWS_1254_INIT, ISO_8859_7_INIT, X_MAC_CYRILLIC_INIT, REPLACEMENT_INIT, ISO_8859_6_INIT, ISO_8859_8_INIT, UTF_8_INIT, ISO_8859_5_INIT, EUC_JP_INIT)
