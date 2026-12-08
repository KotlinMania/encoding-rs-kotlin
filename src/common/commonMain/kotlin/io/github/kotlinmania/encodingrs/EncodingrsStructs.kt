@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.encodingrs

import io.github.kotlinmania.encodingrs.ascii.MAX_STRIDE_SIZE
import io.github.kotlinmania.encodingrs.ascii.asciiValidUpTo
import io.github.kotlinmania.encodingrs.ascii.iso2022JpAsciiValidUpTo
import io.github.kotlinmania.encodingrs.utf8.utf8ValidUpTo
import io.github.kotlinmania.encodingrs.variant.VariantDecoder
import io.github.kotlinmania.encodingrs.variant.VariantEncoder
import io.github.kotlinmania.encodingrs.variant.VariantEncoding
import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.string.RustAllocString
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.alloc.vec.withCapacity
import io.github.kotlinmania.rustlang.core.cmp.Ordering
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Equal
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Greater
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Less
import io.github.kotlinmania.rustlang.core.cmp.cmp
import io.github.kotlinmania.rustlang.core.cmp.max
import io.github.kotlinmania.rustlang.core.cmp.min
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.TypeLayout
import io.github.kotlinmania.rustlang.core.mem.constPtrFromRustCast
import io.github.kotlinmania.rustlang.core.mem.kmCompareValues
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.num.checkedMul
import io.github.kotlinmania.rustlang.core.num.nextPowerOfTwo
import io.github.kotlinmania.rustlang.core.ptr.constptr.len
import io.github.kotlinmania.rustlang.core.ptr.copyNonoverlapping
import io.github.kotlinmania.rustlang.core.ptr.mutptr.len
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.asMutPtr
import io.github.kotlinmania.rustlang.core.slice.asPtr
import io.github.kotlinmania.rustlang.core.slice.binarySearchBy
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.fromUtf8Unchecked
import io.github.kotlinmania.rustlang.core.str.len
import io.github.kotlinmania.serdecore.de.Deserialize
import io.github.kotlinmania.serdecore.de.Deserializer
import io.github.kotlinmania.serdecore.de.Visitor
import io.github.kotlinmania.serdecore.ser.Serialize
import io.github.kotlinmania.serdecore.ser.Serializer

public typealias Value = Encoding

// END GENERATED CODE

/**
 * An encoding as defined in the [Encoding Standard][1].
 *
 * An _encoding_ defines a mapping from a `UByte` sequence to a `char` sequence
 * and, in most cases, vice versa. Each encoding has a name, an output
 * encoding, and one or more labels.
 *
 * _Labels_ are ASCII-case-insensitive strings that are used to identify an
 * encoding in formats and protocols. The _name_ of the encoding is the
 * preferred label in the case appropriate for returning from the
 * [`characterSet`][2] property of the `Document` DOM interface.
 *
 * The _output encoding_ is the encoding used for form submission and URL
 * parsing on Web pages in the encoding. This is UTF-8 for the replacement,
 * UTF-16LE and UTF-16BE encodings and the encoding itself for other
 * encodings.
 *
 * [1]: https://encoding.spec.whatwg.org/
 * [2]: https://dom.spec.whatwg.org/#dom-document-characterset
 *
 * # Streaming vs. Non-Streaming
 *
 * When you have the entire input in a single buffer, you can use the
 * methods [`decode`][3], [`decodeWithBomRemoval`][3],
 * [`decodeWithoutBomHandling`][5],
 * [`decodeWithoutBomHandlingAndWithoutReplacement`][6] and
 * [`encode`][7]. (These methods are available to Rust callers only and are
 * not available in the C API.) Unlike the rest of the API available to Rust,
 * these methods perform heap allocations. You should the `Decoder` and
 * `Encoder` objects when your input is split into multiple buffers or when
 * you want to control the allocation of the output buffers.
 *
 * [3]: #method.decode
 * [4]: #method.decodeWithBomRemoval
 * [5]: #method.decodeWithoutBomHandling
 * [6]: #method.decodeWithoutBomHandlingAndWithoutReplacement
 * [7]: #method.encode
 *
 * # Instances
 *
 * All instances of `Encoding` are statically allocated and have the `static`
 * scope. There is precisely one unique `Encoding` instance for each
 * encoding defined in the Encoding Standard.
 *
 * To obtain a reference to a particular encoding whose identity you know at
 * compile time, use a `static` that refers to encoding. There is a `static`
 * for each encoding. The `static`s are named in all caps with hyphens
 * replaced with underscores (and in C/C++ have `_ENCODING` appended to the
 * name). For example, if you know at compile time that you will want to
 * decode using the UTF-8 encoding, use the `UTF_8` `static` (`UTF_8_ENCODING`
 * in C/C++).
 *
 * Additionally, there are non-reference-typed forms ending with `_INIT` to
 * work around the problem that `static`s of the type `Encoding`
 * cannot be used to initialize items of an array whose type is
 * `[Encoding; N]`.
 *
 * If you don't know what encoding you need at compile time and need to
 * dynamically get an encoding by label, use
 * <code>Encoding::<a href="#method.forLabel">forLabel</a>(<var>label</var>)</code>.
 *
 * Instances of `Encoding` can be compared with `==` (in both Rust and in
 * C/C++).
 */
public open class Encoding(
    internal var name: String,
    public var variant: VariantEncoding,
) : Serialize, Deserialize {
    /**
     * Returns the name of this encoding.
     *
     * This name is appropriate to return as-is from the DOM
     * `document.characterSet` property.
     *
     * Available via the C wrapper.
     */
    public open fun name(): String = this.name

    /**
     * Checks whether the _output encoding_ of this encoding can encode every
     * `char`. (Only true if the output encoding is UTF-8.)
     *
     * Available via the C wrapper.
     */
    public open fun canEncodeEverything(): Boolean = this.outputEncoding() == UTF_8

    /**
     * Checks whether the bytes 0x00...0x7F map exclusively to the characters
     * U+0000...U+007F and vice versa.
     *
     * Available via the C wrapper.
     */
    public open fun isAsciiCompatible(): Boolean = !(this == REPLACEMENT || this == UTF_16BE || this == UTF_16LE || this == ISO_2022_JP)

    /**
     * Checks whether this encoding maps one byte to one Basic Multilingual
     * Plane code point (i.e. byte length equals decoded UTF-16 length) and
     * vice versa (for mappable characters).
     *
     * `true` iff this encoding is on the list of [Legacy single-byte
     * encodings](https://encoding.spec.whatwg.org/#legacy-single-byte-encodings)
     * in the spec or x-user-defined.
     *
     * Available via the C wrapper.
     */
    public open fun isSingleByte(): Boolean = this.variant.isSingleByte()

    /**
     * Checks whether the bytes 0x00...0x7F map mostly to the characters
     * U+0000...U+007F and vice versa.
     */
    public open fun isPotentiallyBorrowable(): Boolean = !(this == REPLACEMENT || this == UTF_16BE || this == UTF_16LE)

    /**
     * Returns the _output encoding_ of this encoding. This is UTF-8 for
     * UTF-16BE, UTF-16LE, and replacement and the encoding itself otherwise.
     *
     * _Note:_ The _output encoding_ concept is needed for form submission and
     * error handling in the query strings of URLs in the Web Platform.
     *
     * Available via the C wrapper.
     */
    public open fun outputEncoding(): Encoding =
        if (this == REPLACEMENT || this == UTF_16BE || this == UTF_16LE) {
            UTF_8
        } else {}

    /**
     * Decode complete input to `Cow<String>` _with BOM sniffing_ and with
     * malformed sequences replaced with the REPLACEMENT CHARACTER when the
     * entire input is available as a single buffer (i.e. the end of the
     * buffer marks the end of the stream).
     *
     * The BOM, if any, does not appear in the output.
     *
     * This method implements the (non-streaming version of) the
     * [_decode_](https://encoding.spec.whatwg.org/#decode) spec concept.
     *
     * The second item in the returned tuple is the encoding that was actually
     * used (which may differ from this encoding thanks to BOM sniffing).
     *
     * The third item in the returned tuple indicates whether there were
     * malformed sequences (that were replaced with the REPLACEMENT CHARACTER).
     *
     * _Note:_ It is wrong to use this when the input buffer represents only
     * a segment of the input instead of the whole input. Use `newDecoder()`
     * when decoding segmented input.
     *
     * This method performs a one or two heap allocations for the backing
     * buffer of the `String` when unable to borrow. (One allocation if not
     * errors and potentially another one in the presence of errors.) The
     * first allocation assumes jemalloc and may not be optimal with
     * allocators that do not use power-of-two buckets. A borrow is performed
     * if decoding UTF-8 and the input is valid UTF-8, if decoding an
     * ASCII-compatible encoding and the input is ASCII-only, or when decoding
     * ISO-2022-JP and the input is entirely in the ASCII state without state
     * transitions.
     *
     * # Panics
     *
     * If the size calculation for a heap-allocated backing buffer overflows
     * `Int`.
     *
     * Available to Rust only and only with the `alloc` feature enabled (enabled
     * by default).
     */
    public open fun decode(bytes: List<UByte>): Triple<String, Encoding, Boolean> {
        val (encoding1, withoutBom) =
            when (val matchVal = Encoding.forBom(bytes)) {
                null -> Pair(this, bytes)
                else -> {
                    val encoding = matchVal.first
                    val bomLength = matchVal.second
                    Pair(encoding, ((bytes).subList(bomLength, (bytes).size)))
                }
            }
        val (cow, hadErrors) = encoding1.decodeWithoutBomHandling(withoutBom)
        return Triple(cow, encoding1, hadErrors)
    }

    /**
     * Decode complete input to `Cow<String>` _with BOM removal_ and with
     * malformed sequences replaced with the REPLACEMENT CHARACTER when the
     * entire input is available as a single buffer (i.e. the end of the
     * buffer marks the end of the stream).
     *
     * Only an initial byte sequence that is a BOM for this encoding is removed.
     *
     * When invoked on `UTF_8`, this method implements the (non-streaming
     * version of) the
     * [_UTF-8 decode_](https://encoding.spec.whatwg.org/#utf-8-decode) spec
     * concept.
     *
     * The second item in the returned pair indicates whether there were
     * malformed sequences (that were replaced with the REPLACEMENT CHARACTER).
     *
     * _Note:_ It is wrong to use this when the input buffer represents only
     * a segment of the input instead of the whole input. Use
     * `newDecoderWithBomRemoval()` when decoding segmented input.
     *
     * This method performs a one or two heap allocations for the backing
     * buffer of the `String` when unable to borrow. (One allocation if not
     * errors and potentially another one in the presence of errors.) The
     * first allocation assumes jemalloc and may not be optimal with
     * allocators that do not use power-of-two buckets. A borrow is performed
     * if decoding UTF-8 and the input is valid UTF-8, if decoding an
     * ASCII-compatible encoding and the input is ASCII-only, or when decoding
     * ISO-2022-JP and the input is entirely in the ASCII state without state
     * transitions.
     *
     * # Panics
     *
     * If the size calculation for a heap-allocated backing buffer overflows
     * `Int`.
     *
     * Available to Rust only and only with the `alloc` feature enabled (enabled
     * by default).
     */
    public open fun decodeWithBomRemoval(bytes: List<UByte>): Pair<String, Boolean> {
        val withoutBom =
            if (this == UTF_8 && bytes.startsWith("ï»¿".encodeToByteArray())) {
                ((bytes).subList(3, (bytes).size))
            } else if ((this == UTF_16LE && bytes.startsWith("ÿþ".encodeToByteArray())) || (this == UTF_16BE && bytes.startsWith("þÿ".encodeToByteArray()))) {
                ((bytes).subList(2, (bytes).size))
            } else {
                bytes
            }
        return this.decodeWithoutBomHandling(withoutBom)
    }

    /**
     * Decode complete input to `Cow<String>` _without BOM handling_ and
     * with malformed sequences replaced with the REPLACEMENT CHARACTER when
     * the entire input is available as a single buffer (i.e. the end of the
     * buffer marks the end of the stream).
     *
     * When invoked on `UTF_8`, this method implements the (non-streaming
     * version of) the
     * [_UTF-8 decode without BOM_](https://encoding.spec.whatwg.org/#utf-8-decode-without-bom)
     * spec concept.
     *
     * The second item in the returned pair indicates whether there were
     * malformed sequences (that were replaced with the REPLACEMENT CHARACTER).
     *
     * _Note:_ It is wrong to use this when the input buffer represents only
     * a segment of the input instead of the whole input. Use
     * `newDecoderWithoutBomHandling()` when decoding segmented input.
     *
     * This method performs a one or two heap allocations for the backing
     * buffer of the `String` when unable to borrow. (One allocation if not
     * errors and potentially another one in the presence of errors.) The
     * first allocation assumes jemalloc and may not be optimal with
     * allocators that do not use power-of-two buckets. A borrow is performed
     * if decoding UTF-8 and the input is valid UTF-8, if decoding an
     * ASCII-compatible encoding and the input is ASCII-only, or when decoding
     * ISO-2022-JP and the input is entirely in the ASCII state without state
     * transitions.
     *
     * # Panics
     *
     * If the size calculation for a heap-allocated backing buffer overflows
     * `Int`.
     *
     * Available to Rust only and only with the `alloc` feature enabled (enabled
     * by default).
     */
    public open fun decodeWithoutBomHandling(bytes: List<UByte>): Pair<String, Boolean> {
        var (decoder2, string2, totalRead) =
            if (this.isPotentiallyBorrowable()) {
                val validUpTo =
                    if (this == UTF_8) {
                        utf8ValidUpTo(bytes)
                    } else if (this == ISO_2022_JP) {
                        iso2022JpAsciiValidUpTo(bytes)
                    } else {
                        asciiValidUpTo(bytes)
                    }
                if (validUpTo == bytes.size) {
                    val str: String = fromUtf8Unchecked(bytes)
                    return Pair(str, false)
                }
                val decoder = this.newDecoderWithoutBomHandling()
                val roundedWithoutReplacement = checkedNextPowerOfTwo(checkedAdd(validUpTo, decoder.maxUtf8BufferLengthWithoutReplacement(bytes.size - validUpTo)))
                val withReplacement = checkedAdd(validUpTo, decoder.maxUtf8BufferLength(bytes.size - validUpTo))
                val string = RustAllocString.withCapacity(checkedMin(roundedWithoutReplacement, withReplacement)!!)
                run {
                    val vec = string.asMutVec()
                    vec.setLen(validUpTo)
                    copyNonoverlapping<UByte>(bytes.asPtr(), vec.asMutPtr(), validUpTo, typeLayoutT = PrimitiveLayouts.U8)
                }
                Triple(decoder, string, validUpTo)
            } else {
                val decoder1 = this.newDecoderWithoutBomHandling()
                val roundedWithoutReplacement1 = checkedNextPowerOfTwo(decoder1.maxUtf8BufferLengthWithoutReplacement(bytes.size))
                val withReplacement1 = decoder1.maxUtf8BufferLength(bytes.size)
                val string1 = RustAllocString.withCapacity(checkedMin(roundedWithoutReplacement1, withReplacement1)!!)
                Triple(decoder1, string1, 0)
            }
        var totalHadErrors = false
        while (true) {
            val (result, read, hadErrors) = decoder2.decodeToString(((bytes).subList(totalRead, (bytes).size)), string2, true)
            totalRead += read
            totalHadErrors = totalHadErrors or hadErrors
            when (result) {
                CoderResult.InputEmpty -> {
                    check(totalRead == bytes.size)
                    return Pair(string2, totalHadErrors)
                }
                CoderResult.OutputFull -> {
                    // Allocate for the worst case. That is, we should come
                    // here at most once per invocation of this method.
                    val needed = decoder2.maxUtf8BufferLength(bytes.size - totalRead)
                    string2.reserve(needed!!)
                }
            }
        }
    }

    /**
     * Decode complete input to `Cow<String>` _without BOM handling_ and
     * _with malformed sequences treated as fatal_ when the entire input is
     * available as a single buffer (i.e. the end of the buffer marks the end
     * of the stream).
     *
     * When invoked on `UTF_8`, this method implements the (non-streaming
     * version of) the
     * [_UTF-8 decode without BOM or fail_](https://encoding.spec.whatwg.org/#utf-8-decode-without-bom-or-fail)
     * spec concept.
     *
     * Returns `None` if a malformed sequence was encountered and the result
     * of the decode as `Some(String)` otherwise.
     *
     * _Note:_ It is wrong to use this when the input buffer represents only
     * a segment of the input instead of the whole input. Use
     * `newDecoderWithoutBomHandling()` when decoding segmented input.
     *
     * This method performs a single heap allocation for the backing
     * buffer of the `String` when unable to borrow. A borrow is performed if
     * decoding UTF-8 and the input is valid UTF-8, if decoding an
     * ASCII-compatible encoding and the input is ASCII-only, or when decoding
     * ISO-2022-JP and the input is entirely in the ASCII state without state
     * transitions.
     *
     * # Panics
     *
     * If the size calculation for a heap-allocated backing buffer overflows
     * `Int`.
     *
     * Available to Rust only and only with the `alloc` feature enabled (enabled
     * by default).
     */
    public open fun decodeWithoutBomHandlingAndWithoutReplacement(bytes: List<UByte>): String? {
        if (this == UTF_8) {
            val validUpTo = utf8ValidUpTo(bytes)
            if (validUpTo == bytes.size) {
                val str: String = fromUtf8Unchecked(bytes)
                return str
            }
            return null
        }
        var (decoder2, string2, input) =
            if (this.isPotentiallyBorrowable()) {
                val validUpTo1 =
                    if (this == ISO_2022_JP) {
                        iso2022JpAsciiValidUpTo(bytes)
                    } else {
                        asciiValidUpTo(bytes)
                    }
                if (validUpTo1 == bytes.size) {
                    val str1: String = fromUtf8Unchecked(bytes)
                    return str1
                }
                val decoder = this.newDecoderWithoutBomHandling()
                val string = RustAllocString.withCapacity(checkedAdd(validUpTo1, decoder.maxUtf8BufferLengthWithoutReplacement(bytes.size - validUpTo1))!!)
                run {
                    val vec = string.asMutVec()
                    vec.setLen(validUpTo1)
                    copyNonoverlapping<UByte>(bytes.asPtr(), vec.asMutPtr(), validUpTo1, typeLayoutT = PrimitiveLayouts.U8)
                }
                Triple(decoder, string, ((bytes).subList(validUpTo1, (bytes).size)))
            } else {
                val decoder1 = this.newDecoderWithoutBomHandling()
                val string1 = RustAllocString.withCapacity(decoder1.maxUtf8BufferLengthWithoutReplacement(bytes.size)!!)
                Triple(decoder1, string1, bytes)
            }
        val (result, read) = decoder2.decodeToStringWithoutReplacement(input, string2, true)
        return when (result) {
            DecoderResult.InputEmpty -> {
                check(read == input.size)
                string2
            }
            is DecoderResult.Malformed -> null
            DecoderResult.OutputFull -> error("unreachable")
        }
    }

    /**
     * Encode complete input to `Cow<[UByte]>` using the
     * [_output encoding_](Encoding.outputEncoding) of this encoding with
     * unmappable characters replaced with decimal numeric character references
     * when the entire input is available as a single buffer (i.e. the end of
     * the buffer marks the end of the stream).
     *
     * This method implements the (non-streaming version of) the
     * [_encode_](https://encoding.spec.whatwg.org/#encode) spec concept. For
     * the [_UTF-8 encode_](https://encoding.spec.whatwg.org/#utf-8-encode)
     * spec concept, it is slightly more efficient to use
     * <code><var>string</var>.asBytes()</code> instead of invoking this
     * method on `UTF_8`.
     *
     * The second item in the returned tuple is the encoding that was actually
     * used (*which may differ from this encoding thanks to some encodings
     * having UTF-8 as their output encoding*).
     *
     * The third item in the returned tuple indicates whether there were
     * unmappable characters (that were replaced with HTML numeric character
     * references).
     *
     * _Note:_ It is wrong to use this when the input buffer represents only
     * a segment of the input instead of the whole input. Use `newEncoder()`
     * when encoding segmented output.
     *
     * When encoding to UTF-8 or when encoding an ASCII-only input to a
     * ASCII-compatible encoding, this method returns a borrow of the input
     * without a heap allocation. Otherwise, this method performs a single
     * heap allocation for the backing buffer of the `Vec<UByte>` if there are no
     * unmappable characters and potentially multiple heap allocations if
     * there are. These allocations are tuned for jemalloc and may not be
     * optimal when using a different allocator that doesn't use power-of-two
     * buckets.
     *
     * # Panics
     *
     * If the size calculation for a heap-allocated backing buffer overflows
     * `Int`.
     *
     * Available to Rust only and only with the `alloc` feature enabled (enabled
     * by default).
     */
    public open fun encode(string: String): Triple<List<UByte>, Encoding, Boolean> {
        val outputEncoding = this.outputEncoding()
        if (outputEncoding == UTF_8) {
            return Triple(string.encodeToByteArray().map { it.toUByte() }, outputEncoding, false)
        }
        check(outputEncoding.isPotentiallyBorrowable())
        val bytes = string.encodeToByteArray().map { it.toUByte() }
        val validUpTo =
            if (outputEncoding == ISO_2022_JP) {
                iso2022JpAsciiValidUpTo(bytes)
            } else {
                asciiValidUpTo(bytes)
            }
        if (validUpTo == bytes.size) {
            return Triple(bytes, outputEncoding, false)
        }
        val encoder = outputEncoding.newEncoder()
        val vec: Vec<UByte, Global> = Vec.withCapacity((checkedAdd(validUpTo, encoder.maxBufferLengthFromUtf8IfNoUnmappables(string.length - validUpTo)))!!.nextPowerOfTwo())
        run {
            vec.setLen(validUpTo)
            copyNonoverlapping<UByte>(bytes.asPtr(), vec.asMutPtr(), validUpTo, typeLayoutT = PrimitiveLayouts.U8)
        }
        var totalRead = validUpTo
        var totalHadErrors = false
        while (true) {
            val (result, read, hadErrors) = encoder.encodeFromUtf8ToVec(string.substring(totalRead), vec, true)
            totalRead += read
            totalHadErrors = totalHadErrors or hadErrors
            when (result) {
                CoderResult.InputEmpty -> {
                    check(totalRead == string.length)
                    return Triple(vec, outputEncoding, totalHadErrors)
                }
                CoderResult.OutputFull -> {
                    // reserveExact wants to know how much more on top of current
                    // length--not current capacity.
                    val needed = encoder.maxBufferLengthFromUtf8IfNoUnmappables(string.length - totalRead)
                    val rounded = (checkedAdd(vec.capacity(), needed))!!.nextPowerOfTwo()
                    val additional = rounded - vec.len()
                    vec.reserveExact(additional)
                }
            }
        }
    }

    public open fun newVariantDecoder(): VariantDecoder = this.variant.newVariantDecoder()

    /**
     * Instantiates a new decoder for this encoding with BOM sniffing enabled.
     *
     * BOM sniffing may cause the returned decoder to morph into a decoder
     * for UTF-8, UTF-16LE or UTF-16BE instead of this encoding. The BOM
     * does not appear in the output.
     *
     * Available via the C wrapper.
     */
    public open fun newDecoder(): Decoder = Decoder.new(this, this.newVariantDecoder(), BomHandling.Sniff)

    /**
     * Instantiates a new decoder for this encoding with BOM removal.
     *
     * If the input starts with bytes that are the BOM for this encoding,
     * those bytes are removed. However, the decoder never morphs into a
     * decoder for another encoding: A BOM for another encoding is treated as
     * (potentially malformed) input to the decoding algorithm for this
     * encoding.
     *
     * Available via the C wrapper.
     */
    public open fun newDecoderWithBomRemoval(): Decoder = Decoder.new(this, this.newVariantDecoder(), BomHandling.Remove)

    /**
     * Instantiates a new decoder for this encoding with BOM handling disabled.
     *
     * If the input starts with bytes that look like a BOM, those bytes are
     * not treated as a BOM. (Hence, the decoder never morphs into a decoder
     * for another encoding.)
     *
     * _Note:_ If the caller has performed BOM sniffing on its own but has not
     * removed the BOM, the caller should use `newDecoderWithBomRemoval()`
     * instead of this method to cause the BOM to be removed.
     *
     * Available via the C wrapper.
     */
    public open fun newDecoderWithoutBomHandling(): Decoder = Decoder.new(this, this.newVariantDecoder(), BomHandling.Off)

    /**
     * Instantiates a new encoder for the [_output encoding_](Encoding.outputEncoding)
     * of this encoding.
     *
     * _Note:_ The output encoding of UTF-16BE, UTF-16LE, and replacement is UTF-8. There
     * is no encoder for UTF-16BE, UTF-16LE, and replacement themselves.
     *
     * Available via the C wrapper.
     */
    public open fun newEncoder(): Encoder {
        val enc = this.outputEncoding()
        return enc.variant.newEncoder(enc)
    }

    public open fun eq(other: Encoding): Boolean = (((constPtrFromRustCast(this))).rawAddress.toULong() == ((constPtrFromRustCast(other))).rawAddress.toULong())

    public override fun hashCode(): Int {
        var state = 0
        state = 31 * state + ((constPtrFromRustCast(this))).hashCode()
        return state
    }

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { f.append("Encoding { ${this.name} }"); Result.Ok<Unit, Error>(Unit) }

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = serializer.serializeStr(this.name)

    public companion object {
        /**
         * Implements the
         * [_get an encoding_](https://encoding.spec.whatwg.org/#concept-encoding-get)
         * algorithm.
         *
         * If, after ASCII-lowercasing and removing leading and trailing
         * whitespace, the argument matches a label defined in the Encoding
         * Standard, `Some(Encoding)` representing the corresponding
         * encoding is returned. If there is no match, `None` is returned.
         *
         * This is the right method to use if the action upon the method returning
         * `None` is to use a fallback encoding (e.g. `WINDOWS_1252`) instead.
         * When the action upon the method returning `None` is not to proceed with
         * a fallback but to refuse processing, `forLabelNoReplacement()` is more
         * appropriate.
         *
         * The argument is of type `[UByte]` instead of `String` to save callers
         * that are extracting the label from a non-UTF-8 protocol the trouble
         * of conversion to UTF-8. (If you have a `String`, just call `.asBytes()`
         * on it.)
         *
         * Available via the C wrapper.
         *
         * # Example
         * ```kotlin
         * import encodingrs.ISO_8859_2
         * import encodingrs.UTF_16BE
         * import encodingrs.UTF_8
         * import variant.*
         *
         * check(UTF_8 == Encoding.forLabel("utf-8".encodeToByteArray().map { it.toUByte() }))
         * check(UTF_8 == Encoding.forLabel("unicode11utf8".encodeToByteArray().map { it.toUByte() }))
         * check(ISO_8859_2 == Encoding.forLabel("latin2".encodeToByteArray().map { it.toUByte() }))
         * check(UTF_16BE == Encoding.forLabel("utf-16be".encodeToByteArray().map { it.toUByte() }))
         * check(null == Encoding.forLabel("unrecognized label".encodeToByteArray().map { it.toUByte() }))
         * ```
         */
        public fun forLabel(label: List<UByte>): Encoding? {
            val trimmed = UByteArray(LONGEST_LABEL_LENGTH) { 0u.toUByte() }
            var trimmedPos = 0
            val iter = ArrayDeque(label)
            // before
            while (true) {
                when (val matchVal = iter.removeFirstOrNull()) {
                    null -> {
                        return null
                    }
                    else -> {
                        val byte = matchVal
                        // The characters used in labels are:
                        // a-z (except q, but excluding it below seems excessive)
                        // 0-9
                        // . _ - :
                        when (byte) {
                            0x09u.toUByte(), 0x0Au.toUByte(), 0x0Cu.toUByte(), 0x0Du.toUByte(), 0x20u.toUByte() -> {
                                continue
                            }
                            in 65u.toUByte()..90u.toUByte() -> {
                                trimmed[trimmedPos] = (byte + 0x20u.toUByte()).toUByte()
                                trimmedPos = 1
                                break
                            }
                            in 97u.toUByte()..122u.toUByte(), in 48u.toUByte()..57u.toUByte(), 45u.toUByte(), 95u.toUByte(), 58u.toUByte(), 46u.toUByte() -> {
                                trimmed[trimmedPos] = byte
                                trimmedPos = 1
                                break
                            }
                            else -> {
                                return null
                            }
                        }
                    }
                }
            }
            // inside
            while (true) {
                when (val matchVal1 = iter.removeFirstOrNull()) {
                    null -> {
                        break
                    }
                    else -> {
                        val byte1 = matchVal1
                        when (byte1) {
                            0x09u.toUByte(), 0x0Au.toUByte(), 0x0Cu.toUByte(), 0x0Du.toUByte(), 0x20u.toUByte() -> {
                                break
                            }
                            in 65u.toUByte()..90u.toUByte() -> {
                                if (trimmedPos == LONGEST_LABEL_LENGTH) {
                                    // There's no encoding with a label this long
                                    return null
                                }
                                trimmed[trimmedPos] = (byte1 + 0x20u.toUByte()).toUByte()
                                trimmedPos += 1
                                continue
                            }
                            in 97u.toUByte()..122u.toUByte(), in 48u.toUByte()..57u.toUByte(), 45u.toUByte(), 95u.toUByte(), 58u.toUByte(), 46u.toUByte() -> {
                                if (trimmedPos == LONGEST_LABEL_LENGTH) {
                                    // There's no encoding with a label this long
                                    return null
                                }
                                trimmed[trimmedPos] = byte1
                                trimmedPos += 1
                                continue
                            }
                            else -> {
                                return null
                            }
                        }
                    }
                }
            }
            // after
            while (true) {
                when (val matchVal2 = iter.removeFirstOrNull()) {
                    null -> {
                        break
                    }
                    else -> {
                        val byte2 = matchVal2
                        when (byte2) {
                            0x09u.toUByte(), 0x0Au.toUByte(), 0x0Cu.toUByte(), 0x0Du.toUByte(), 0x20u.toUByte() -> {
                                continue
                            }
                            else -> {
                                // There's no label with space in the middle
                                return null
                            }
                        }
                    }
                }
            }
            val candidate = ((trimmed).sliceArray(0 until trimmedPos))
            return run {
                val matchVal3 = LABELS_SORTED.binarySearchBy(closure@{ probe ->
                val bytes = probe.encodeToByteArray().map { it.toUByte() }
                val c = kmCompareValues(bytes.size, candidate.size).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } }
                if (c != Ordering.Equal) {
                    return@closure c
                }
                val probeIter = ArrayDeque(bytes).asReversed()
                val candidateIter = candidate.iter().asReversed()
                probeIter.cmp(candidateIter)
            })
                when (matchVal3) { is Result.Ok -> {
                    val i = matchVal3.okValue()
                    ENCODINGS_IN_LABEL_SORT[i]
                }; is Result.Err -> {
                    null
                } }
            }
        }

        /**
         * This method behaves the same as `forLabel()`, except when `forLabel()`
         * would return `Some(REPLACEMENT)`, this method returns `None` instead.
         *
         * This method is useful in scenarios where a fatal error is required
         * upon invalid label, because in those cases the caller typically wishes
         * to treat the labels that map to the replacement encoding as fatal
         * errors, too.
         *
         * It is not OK to use this method when the action upon the method returning
         * `None` is to use a fallback encoding (e.g. `WINDOWS_1252`). In such a
         * case, the `forLabel()` method should be used instead in order to avoid
         * unchecked fallback for labels that `forLabel()` maps to `Some(REPLACEMENT)`.
         *
         * Available via the C wrapper.
         */
        public fun forLabelNoReplacement(label: List<UByte>): Encoding? =
            when (val matchVal = Encoding.forLabel(label)) {
                null -> null
                else -> {
                    val encoding = matchVal
                    if (encoding == REPLACEMENT) {
                        null
                    } else {
                        encoding
                    }
                }
            }

        /**
         * Performs non-incremental BOM sniffing.
         *
         * The argument must either be a buffer representing the entire input
         * stream (non-streaming case) or a buffer representing at least the first
         * three bytes of the input stream (streaming case).
         *
         * Returns `Some((UTF_8, 3))`, `Some((UTF_16LE, 2))` or
         * `Some((UTF_16BE, 2))` if the argument starts with the UTF-8, UTF-16LE
         * or UTF-16BE BOM or `None` otherwise.
         *
         * Available via the C wrapper.
         */
        public fun forBom(buffer: List<UByte>): Pair<Encoding, Int>? =
            if (buffer.startsWith("ï»¿".encodeToByteArray())) {
                Pair(UTF_8, 3)
            } else if (buffer.startsWith("ÿþ".encodeToByteArray())) {
                Pair(UTF_16LE, 2)
            } else if (buffer.startsWith("þÿ".encodeToByteArray())) {
                Pair(UTF_16BE, 2)
            } else {
                null
            }

        /**
         * Validates UTF-8.
         *
         * Returns the index of the first byte that makes the input malformed as
         * UTF-8 or the length of the slice if the slice is entirely valid.
         *
         * This is currently faster than the corresponding standard library
         * functionality. If this implementation gets upstreamed to the standard
         * library, this method may be removed in the future.
         *
         * Available via the C wrapper.
         */
        public fun utf8ValidUpTo(bytes: List<UByte>): Int = utf8ValidUpTo(bytes)

        /**
         * Validates ASCII.
         *
         * Returns the index of the first byte that makes the input malformed as
         * ASCII or the length of the slice if the slice is entirely valid.
         *
         * Available via the C wrapper.
         */
        public fun asciiValidUpTo(bytes: List<UByte>): Int = asciiValidUpTo(bytes)

        /**
         * Validates ISO-2022-JP ASCII-state data.
         *
         * Returns the index of the first byte that makes the input not
         * representable in the ASCII state of ISO-2022-JP or the length of the
         * slice if the slice is entirely representable in the ASCII state of
         * ISO-2022-JP.
         *
         * Available via the C wrapper.
         */
        public fun iso2022JpAsciiValidUpTo(bytes: List<UByte>): Int = iso2022JpAsciiValidUpTo(bytes)

        public fun <D> deserialize(deserializer: D): Result<Encoding, Error> where D : Deserializer = deserializer.deserializeStr(EncodingVisitor())
    }
}

public open class EncodingVisitor : Visitor {
    public open fun expecting(formatter: StringBuilder): Result<Unit, Error> = run { formatter.append("a valid encoding label"); Result.Ok<Unit, Error>(Unit) }

    public open fun <E> visitStr(value: String, customEFn: (RustAllocString) -> Any?): Result<Encoding, E> where E : io.github.kotlinmania.serde.de.Error =
        when (val matchVal = Encoding.forLabel(value.encodeToByteArray().map { it.toUByte() })) {
            null -> {
                Result.Err<Encoding, E>(customEFn(RustAllocString.from("invalid encoding label: $value")))
            }
            else -> {
                val enc = matchVal
                Result.Ok<Encoding, E>(enc)
            }
        }

    public companion object {
        public fun typeLayout(): TypeLayout<EncodingVisitor> =
            object : TypeLayout<EncodingVisitor> {
                override val alignBytes: Long = 1L
                override val sizeBytes: Long = 0L
                override fun readNative(addr: Long): EncodingVisitor =
                    EncodingVisitor()
                override fun writeNative(addr: Long, value: EncodingVisitor) {
                }
                override fun readBytes(buf: ByteArray, offset: Int): EncodingVisitor =
                    EncodingVisitor()
                override fun writeBytes(buf: ByteArray, offset: Int, value: EncodingVisitor) {
                }
            }
    }
}

/**
 * A converter that decodes a byte stream into Unicode according to a
 * character encoding in a streaming (incremental) manner.
 *
 * The various `decode_ *` methods take an input buffer (`src`) and an output
 * buffer `dst` both of which are caller-allocated. There are variants for
 * both UTF-8 and UTF-16 output buffers.
 *
 * A `decode_ *` method decodes bytes from `src` into Unicode characters stored
 * into `dst` until one of the following three things happens:
 *
 * 1. A malformed byte sequence is encountered (`* _without_replacement`
 *    variants only).
 *
 * 2. The output buffer has been filled so near capacity that the decoder
 *    cannot be sure that processing an additional byte of input wouldn't
 *    cause so much output that the output buffer would overflow.
 *
 * 3. All the input bytes have been processed.
 *
 * The `decode_ *` method then returns tuple of a status indicating which one
 * of the three reasons to return happened, how many input bytes were read,
 * how many output code units (`UByte` when decoding into UTF-8 and `UShort`
 * when decoding to UTF-16) were written (except when decoding into `String`,
 * whose length change indicates this), and in the case of the
 * variants performing replacement, a boolean indicating whether an error was
 * replaced with the REPLACEMENT CHARACTER during the call.
 *
 * The number of bytes "written" is what's logically written. Garbage may be
 * written in the output buffer beyond the point logically written to.
 * Therefore, if you wish to decode into an `String`, you should use the
 * methods that take an `String` argument instead of the ones that take an
 * `[UByte]` argument. The former take care of overwriting the trailing
 * garbage to ensure the UTF-8 validity of the `String` as a whole, but the
 * latter don't.
 *
 * In the case of the `* _without_replacement` variants, the status is a
 * [`DecoderResult`][1] enumeration (possibilities `Malformed`, `OutputFull` and
 * `InputEmpty` corresponding to the three cases listed above).
 *
 * In the case of methods whose name does not end with
 * `* _without_replacement`, malformed sequences are automatically replaced
 * with the REPLACEMENT CHARACTER and errors do not cause the methods to
 * return early.
 *
 * When decoding to UTF-8, the output buffer must have at least 4 bytes of
 * space. When decoding to UTF-16, the output buffer must have at least two
 * UTF-16 code units (`UShort`) of space.
 *
 * When decoding to UTF-8 without replacement, the methods are guaranteed
 * not to return indicating that more output space is needed if the length
 * of the output buffer is at least the length returned by
 * [`maxUtf8BufferLengthWithoutReplacement`][2]. When decoding to UTF-8
 * with replacement, the length of the output buffer that guarantees the
 * methods not to return indicating that more output space is needed is given
 * by [`maxUtf8BufferLength`][3]. When decoding to UTF-16 with
 * or without replacement, the length of the output buffer that guarantees
 * the methods not to return indicating that more output space is needed is
 * given by [`maxUtf16BufferLength`][4].
 *
 * The output written into `dst` is guaranteed to be valid UTF-8 or UTF-16,
 * and the output after each `decode_ *` call is guaranteed to consist of
 * complete characters. (I.e. the code unit sequence for the last character is
 * guaranteed not to be split across output buffers.)
 *
 * The boolean argument `last` indicates that the end of the stream is reached
 * when all the bytes in `src` have been consumed.
 *
 * A `Decoder` object can be used to incrementally decode a byte stream.
 *
 * During the processing of a single stream, the caller must call `decode_ *`
 * zero or more times with `last` set to `false` and then call `decode_ *` at
 * least once with `last` set to `true`. If `decode_ *` returns `InputEmpty`,
 * the processing of the stream has ended. Otherwise, the caller must call
 * `decode_ *` again with `last` set to `true` (or treat a `Malformed` result as
 *  a fatal error).
 *
 * Once the stream has ended, the `Decoder` object must not be used anymore.
 * That is, you need to create another one to process another stream.
 *
 * When the decoder returns `OutputFull` or the decoder returns `Malformed` and
 * the caller does not wish to treat it as a fatal error, the input buffer
 * `src` may not have been completely consumed. In that case, the caller must
 * pass the unconsumed contents of `src` to `decode_ *` again upon the next
 * call.
 *
 * [1]: enum.DecoderResult.html
 * [2]: #method.maxUtf8BufferLengthWithoutReplacement
 * [3]: #method.maxUtf8BufferLength
 * [4]: #method.maxUtf16BufferLength
 *
 * # Infinite loops
 *
 * When converting with a fixed-size output buffer whose size is too small to
 * accommodate one character or (when applicable) one numeric character
 * reference of output, an infinite loop ensues. When converting with a
 * fixed-size output buffer, it generally makes sense to make the buffer
 * fairly large (e.g. couple of kilobytes).
 */
public open class Decoder(
    internal var encoding: Encoding,
    public var variant: VariantDecoder,
    public var lifeCycle: DecoderLifeCycle,
) {
    /**
     * The `Encoding` this `Decoder` is for.
     *
     * BOM sniffing can change the return value of this method during the life
     * of the decoder.
     *
     * Available via the C wrapper.
     */
    public open fun encoding(): Encoding = this.encoding

    /**
     * Query the worst-case UTF-8 output size _with replacement_.
     *
     * Returns the size of the output buffer in UTF-8 code units (`UByte`)
     * that will not overflow given the current state of the decoder and
     * `byteLength` number of additional input bytes when decoding with
     * errors handled by outputting a REPLACEMENT CHARACTER for each malformed
     * sequence or `None` if `Int` would overflow.
     *
     * Available via the C wrapper.
     */
    public open fun maxUtf8BufferLength(byteLength: Int): Int? {
        // Need to consider a) the decoder morphing due to the BOM and b) a partial
        // BOM getting pushed to the underlying decoder.
        when (this.lifeCycle) {
            DecoderLifeCycle.Converting, DecoderLifeCycle.AtUtf8Start, DecoderLifeCycle.AtUtf16LeStart, DecoderLifeCycle.AtUtf16BeStart -> {
                return this.variant.maxUtf8BufferLength(byteLength)
            }
            DecoderLifeCycle.AtStart -> {
                when (val matchVal = checkedAdd(3, byteLength.checkedMul(3))) {
                    null -> {}
                    else -> {
                        val utf8Bom = matchVal
                        when (val matchVal1 = checkedAdd(1, checkedMul(3, checkedDiv(byteLength.checkedAdd(1), 2)))) {
                            null -> {}
                            else -> {
                                val utf16Bom = matchVal1
                                val utfBom = max(utf8Bom, utf16Bom)
                                val encoding = this.encoding()
                                if (encoding == UTF_8 || encoding == UTF_16LE || encoding == UTF_16BE) {
                                    // No need to consider the internal state of the underlying decoder,
                                    // because it is at start, because no data has reached it yet.
                                    return utfBom
                                } else when (val matchVal2 = this.variant.maxUtf8BufferLength(byteLength)) {
                                    null -> {}
                                    else -> {
                                        val nonBom = matchVal2
                                        return max(utfBom, nonBom)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            DecoderLifeCycle.SeenUtf8First, DecoderLifeCycle.SeenUtf8Second -> {
                // Add two bytes even when only one byte has been seen,
                // because the one byte can become a lead byte in multibyte
                // decoders, but only after the decoder has been queried
                // for max length, so the decoder's own logic for adding
                // one for a pending lead cannot work.
                when (val matchVal3 = byteLength.checkedAdd(2)) {
                    null -> {}
                    else -> {
                        val sum = matchVal3
                        when (val matchVal4 = checkedAdd(3, sum.checkedMul(3))) {
                            null -> {}
                            else -> {
                                val utf8Bom1 = matchVal4
                                if (this.encoding() == UTF_8) {
                                    // No need to consider the internal state of the underlying decoder,
                                    // because it is at start, because no data has reached it yet.
                                    return utf8Bom1
                                } else when (val matchVal5 = this.variant.maxUtf8BufferLength(sum)) {
                                    null -> {}
                                    else -> {
                                        val nonBom1 = matchVal5
                                        return max(utf8Bom1, nonBom1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            DecoderLifeCycle.ConvertingWithPendingBB -> {
                when (val matchVal6 = byteLength.checkedAdd(2)) {
                    null -> {}
                    else -> {
                        val sum1 = matchVal6
                        return this.variant.maxUtf8BufferLength(sum1)
                    }
                }
            }
            DecoderLifeCycle.SeenUtf16LeFirst, DecoderLifeCycle.SeenUtf16BeFirst -> {
                // Add two bytes even when only one byte has been seen,
                // because the one byte can become a lead byte in multibyte
                // decoders, but only after the decoder has been queried
                // for max length, so the decoder's own logic for adding
                // one for a pending lead cannot work.
                when (val matchVal7 = byteLength.checkedAdd(2)) {
                    null -> {}
                    else -> {
                        val sum2 = matchVal7
                        when (val matchVal8 = checkedAdd(1, checkedMul(3, checkedDiv(sum2.checkedAdd(1), 2)))) {
                            null -> {}
                            else -> {
                                val utf16Bom1 = matchVal8
                                val encoding1 = this.encoding()
                                if (encoding1 == UTF_16LE || encoding1 == UTF_16BE) {
                                    // No need to consider the internal state of the underlying decoder,
                                    // because it is at start, because no data has reached it yet.
                                    return utf16Bom1
                                } else when (val matchVal9 = this.variant.maxUtf8BufferLength(sum2)) {
                                    null -> {}
                                    else -> {
                                        val nonBom2 = matchVal9
                                        return max(utf16Bom1, nonBom2)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            DecoderLifeCycle.Finished -> error("Must not use a decoder that has finished.")
        }
        return null
    }

    /**
     * Query the worst-case UTF-8 output size _without replacement_.
     *
     * Returns the size of the output buffer in UTF-8 code units (`UByte`)
     * that will not overflow given the current state of the decoder and
     * `byteLength` number of additional input bytes when decoding without
     * replacement error handling or `None` if `Int` would overflow.
     *
     * Note that this value may be too small for the `_with_replacement` case.
     * Use `maxUtf8BufferLength()` for that case.
     *
     * Available via the C wrapper.
     */
    public open fun maxUtf8BufferLengthWithoutReplacement(byteLength: Int): Int? {
        // Need to consider a) the decoder morphing due to the BOM and b) a partial
        // BOM getting pushed to the underlying decoder.
        when (this.lifeCycle) {
            DecoderLifeCycle.Converting, DecoderLifeCycle.AtUtf8Start, DecoderLifeCycle.AtUtf16LeStart, DecoderLifeCycle.AtUtf16BeStart -> {
                return this.variant.maxUtf8BufferLengthWithoutReplacement(byteLength)
            }
            DecoderLifeCycle.AtStart -> {
                when (val matchVal = byteLength.checkedAdd(3)) {
                    null -> {}
                    else -> {
                        val utf8Bom = matchVal
                        when (val matchVal1 = checkedAdd(1, checkedMul(3, checkedDiv(byteLength.checkedAdd(1), 2)))) {
                            null -> {}
                            else -> {
                                val utf16Bom = matchVal1
                                val utfBom = max(utf8Bom, utf16Bom)
                                val encoding = this.encoding()
                                if (encoding == UTF_8 || encoding == UTF_16LE || encoding == UTF_16BE) {
                                    // No need to consider the internal state of the underlying decoder,
                                    // because it is at start, because no data has reached it yet.
                                    return utfBom
                                } else when (val matchVal2 = this.variant.maxUtf8BufferLengthWithoutReplacement(byteLength)) {
                                    null -> {}
                                    else -> {
                                        val nonBom = matchVal2
                                        return max(utfBom, nonBom)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            DecoderLifeCycle.SeenUtf8First, DecoderLifeCycle.SeenUtf8Second -> {
                // Add two bytes even when only one byte has been seen,
                // because the one byte can become a lead byte in multibyte
                // decoders, but only after the decoder has been queried
                // for max length, so the decoder's own logic for adding
                // one for a pending lead cannot work.
                when (val matchVal3 = byteLength.checkedAdd(2)) {
                    null -> {}
                    else -> {
                        val sum = matchVal3
                        when (val matchVal4 = sum.checkedAdd(3)) {
                            null -> {}
                            else -> {
                                val utf8Bom1 = matchVal4
                                if (this.encoding() == UTF_8) {
                                    // No need to consider the internal state of the underlying decoder,
                                    // because it is at start, because no data has reached it yet.
                                    return utf8Bom1
                                } else when (val matchVal5 = this.variant.maxUtf8BufferLengthWithoutReplacement(sum)) {
                                    null -> {}
                                    else -> {
                                        val nonBom1 = matchVal5
                                        return max(utf8Bom1, nonBom1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            DecoderLifeCycle.ConvertingWithPendingBB -> {
                when (val matchVal6 = byteLength.checkedAdd(2)) {
                    null -> {}
                    else -> {
                        val sum1 = matchVal6
                        return this.variant.maxUtf8BufferLengthWithoutReplacement(sum1)
                    }
                }
            }
            DecoderLifeCycle.SeenUtf16LeFirst, DecoderLifeCycle.SeenUtf16BeFirst -> {
                // Add two bytes even when only one byte has been seen,
                // because the one byte can become a lead byte in multibyte
                // decoders, but only after the decoder has been queried
                // for max length, so the decoder's own logic for adding
                // one for a pending lead cannot work.
                when (val matchVal7 = byteLength.checkedAdd(2)) {
                    null -> {}
                    else -> {
                        val sum2 = matchVal7
                        when (val matchVal8 = checkedAdd(1, checkedMul(3, checkedDiv(sum2.checkedAdd(1), 2)))) {
                            null -> {}
                            else -> {
                                val utf16Bom1 = matchVal8
                                val encoding1 = this.encoding()
                                if (encoding1 == UTF_16LE || encoding1 == UTF_16BE) {
                                    // No need to consider the internal state of the underlying decoder,
                                    // because it is at start, because no data has reached it yet.
                                    return utf16Bom1
                                } else when (val matchVal9 = this.variant.maxUtf8BufferLengthWithoutReplacement(sum2)) {
                                    null -> {}
                                    else -> {
                                        val nonBom2 = matchVal9
                                        return max(utf16Bom1, nonBom2)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            DecoderLifeCycle.Finished -> error("Must not use a decoder that has finished.")
        }
        return null
    }

    /**
     * Incrementally decode a byte stream into UTF-8 with malformed sequences
     * replaced with the REPLACEMENT CHARACTER.
     *
     * See the documentation of the struct for documentation for `decode_ *`
     * methods collectively.
     *
     * Available via the C wrapper.
     */
    public open fun decodeToUtf8(src: List<UByte>, dst: MutableList<UByte>, last: Boolean): List<Any?> {
        var hadErrors = false
        var totalRead = 0
        var totalWritten = 0
        while (true) {
            val (result, read, written) = this.decodeToUtf8WithoutReplacement(((src).subList(totalRead, (src).size)), dst.subList(totalWritten, dst.size), last)
            totalRead += read
            totalWritten += written
            when (result) {
                DecoderResult.InputEmpty -> {
                    return listOf(CoderResult.InputEmpty, totalRead, totalWritten, hadErrors)
                }
                DecoderResult.OutputFull -> {
                    return listOf(CoderResult.OutputFull, totalRead, totalWritten, hadErrors)
                }
                is DecoderResult.Malformed -> {
                    hadErrors = true
                    // There should always be space for the U+FFFD, because
                    // otherwise we'd have gotten OutputFull already.
                    // Note: is the above comment actually true for UTF-8 itself?
                    // Note: Consider having fewer bound checks here.
                    dst[totalWritten] = 0xEFu.toUByte()
                    totalWritten += 1
                    dst[totalWritten] = 0xBFu.toUByte()
                    totalWritten += 1
                    dst[totalWritten] = 0xBDu.toUByte()
                    totalWritten += 1
                }
            }
        }
    }

    /**
     * Incrementally decode a byte stream into UTF-8 with malformed sequences
     * replaced with the REPLACEMENT CHARACTER with type system signaling
     * of UTF-8 validity.
     *
     * This methods calls `decodeToUtf8` and then zeroes
     * out up to three bytes that aren't logically part of the write in order
     * to retain the UTF-8 validity even for the unwritten part of the buffer.
     *
     * See the documentation of the struct for documentation for `decode_ *`
     * methods collectively.
     *
     * Available to Rust only.
     */
    public open fun decodeToStr(src: List<UByte>, dst: String, last: Boolean): List<Any?> {
        val bytes: MutableList<UByte> = dst.asBytesMut()
        val tupleVal = this.decodeToUtf8(src, bytes, last)
        val result = tupleVal[0] as CoderResult
        val read = tupleVal[1] as Int
        val written = tupleVal[2] as Int
        val replaced = tupleVal[3] as Boolean
        val len = bytes.size
        var trail = written
        // Non-UTF-8 ASCII-compatible decoders may write up to `MAX_STRIDE_SIZE`
        // bytes of trailing garbage. No need to optimize non-ASCII-compatible
        // encodings to avoid overwriting here.
        if (this.encoding != UTF_8) {
            val max = min(len, trail + MAX_STRIDE_SIZE)
            while (trail < max) {
                bytes[trail] = 0u.toUByte()
                trail += 1
            }
        }
        while (trail < len && ((bytes[trail] and 0xC0u.toUByte()) == 0x80u.toUByte())) {
            bytes[trail] = 0u.toUByte()
            trail += 1
        }
        return listOf(result, read, written, replaced)
    }

    /**
     * Incrementally decode a byte stream into UTF-8 with malformed sequences
     * replaced with the REPLACEMENT CHARACTER using a `String` receiver.
     *
     * Like the others, this method follows the logic that the output buffer is
     * caller-allocated. This method treats the capacity of the `String` as
     * the output limit. That is, this method guarantees not to cause a
     * reallocation of the backing buffer of `String`.
     *
     * The return value is a tuple that contains the `DecoderResult`, the
     * number of bytes read and a boolean indicating whether replacements
     * were done. The number of bytes written is signaled via the length of
     * the `String` changing.
     *
     * See the documentation of the struct for documentation for `decode_ *`
     * methods collectively.
     *
     * Available to Rust only and only with the `alloc` feature enabled (enabled
     * by default).
     */
    public open fun decodeToString(src: List<UByte>, dst: RustAllocString, last: Boolean): Triple<CoderResult, Int, Boolean> =
        run {
            val vec = dst.asMutVec()
            val oldLen = vec.len()
            val capacity = vec.capacity()
            vec.setLen(capacity)
            val tupleVal = run { val subSlice1 = vec.asSlice().subList(oldLen, vec.len()).toMutableList(); try { this.decodeToUtf8(src, subSlice1, last) } finally { for (subIdx1 in subSlice1.indices) vec.set((oldLen) + subIdx1, subSlice1[subIdx1]) } }
            val result = tupleVal[0] as CoderResult
            val read = tupleVal[1] as Int
            val written = tupleVal[2] as Int
            val replaced = tupleVal[3] as Boolean
            vec.setLen(oldLen + written)
            Triple(result, read, replaced)
        }

    /**
     * Incrementally decode a byte stream into UTF-8
     * _without replacement_.
     *
     * See the documentation of the struct for
     * documentation for `decode_ *` methods
     * collectively.
     *
     * Available via the C wrapper.
     */
    public open fun decodeToUtf8WithoutReplacement(src: List<UByte>, dst: MutableList<UByte>, last: Boolean): Triple<DecoderResult, Int, Int> {
        var offset = 0
        while (true) {
            when (this.lifeCycle) {
                DecoderLifeCycle.Converting -> {
                    return this.decodeToUtf8CheckingEnd(src, dst, last)
                }
                DecoderLifeCycle.AtStart -> {
                    check(offset == 0)
                    if (src.isEmpty()) {
                        return Triple(DecoderResult.InputEmpty, 0, 0)
                    }
                    when (src[0]) {
                        0xEFu.toUByte() -> {
                            this.lifeCycle = DecoderLifeCycle.SeenUtf8First
                            offset += 1
                            continue
                        }
                        0xFEu.toUByte() -> {
                            this.lifeCycle = DecoderLifeCycle.SeenUtf16BeFirst
                            offset += 1
                            continue
                        }
                        0xFFu.toUByte() -> {
                            this.lifeCycle = DecoderLifeCycle.SeenUtf16LeFirst
                            offset += 1
                            continue
                        }
                        else -> {
                            this.lifeCycle = DecoderLifeCycle.Converting
                            continue
                        }
                    }
                }
                DecoderLifeCycle.AtUtf8Start -> {
                    check(offset == 0)
                    if (src.isEmpty()) {
                        return Triple(DecoderResult.InputEmpty, 0, 0)
                    }
                    when (src[0]) {
                        0xEFu.toUByte() -> {
                            this.lifeCycle = DecoderLifeCycle.SeenUtf8First
                            offset += 1
                            continue
                        }
                        else -> {
                            this.lifeCycle = DecoderLifeCycle.Converting
                            continue
                        }
                    }
                }
                DecoderLifeCycle.AtUtf16BeStart -> {
                    check(offset == 0)
                    if (src.isEmpty()) {
                        return Triple(DecoderResult.InputEmpty, 0, 0)
                    }
                    when (src[0]) {
                        0xFEu.toUByte() -> {
                            this.lifeCycle = DecoderLifeCycle.SeenUtf16BeFirst
                            offset += 1
                            continue
                        }
                        else -> {
                            this.lifeCycle = DecoderLifeCycle.Converting
                            continue
                        }
                    }
                }
                DecoderLifeCycle.AtUtf16LeStart -> {
                    check(offset == 0)
                    if (src.isEmpty()) {
                        return Triple(DecoderResult.InputEmpty, 0, 0)
                    }
                    when (src[0]) {
                        0xFFu.toUByte() -> {
                            this.lifeCycle = DecoderLifeCycle.SeenUtf16LeFirst
                            offset += 1
                            continue
                        }
                        else -> {
                            this.lifeCycle = DecoderLifeCycle.Converting
                            continue
                        }
                    }
                }
                DecoderLifeCycle.SeenUtf8First -> {
                    if (offset >= src.size) {
                        if (last) {
                            return this.decodeToUtf8AfterOnePotentialBomByte(src, dst, last, offset, 0xEFu.toUByte())
                        }
                        return Triple(DecoderResult.InputEmpty, offset, 0)
                    }
                    if (src[offset] == 0xBBu.toUByte()) {
                        this.lifeCycle = DecoderLifeCycle.SeenUtf8Second
                        offset += 1
                        continue
                    }
                    return this.decodeToUtf8AfterOnePotentialBomByte(src, dst, last, offset, 0xEFu.toUByte())
                }
                DecoderLifeCycle.SeenUtf8Second -> {
                    if (offset >= src.size) {
                        if (last) {
                            return this.decodeToUtf8AfterTwoPotentialBomBytes(src, dst, last, offset)
                        }
                        return Triple(DecoderResult.InputEmpty, offset, 0)
                    }
                    if (src[offset] == 0xBFu.toUByte()) {
                        this.lifeCycle = DecoderLifeCycle.Converting
                        offset += 1
                        if (this.encoding != UTF_8) {
                            this.encoding = UTF_8
                            this.variant = UTF_8.newVariantDecoder()
                        }
                        return this.decodeToUtf8CheckingEndWithOffset(src, dst, last, offset)
                    }
                    return this.decodeToUtf8AfterTwoPotentialBomBytes(src, dst, last, offset)
                }
                DecoderLifeCycle.SeenUtf16BeFirst -> {
                    if (offset >= src.size) {
                        if (last) {
                            return this.decodeToUtf8AfterOnePotentialBomByte(src, dst, last, offset, 0xFEu.toUByte())
                        }
                        return Triple(DecoderResult.InputEmpty, offset, 0)
                    }
                    if (src[offset] == 0xFFu.toUByte()) {
                        this.lifeCycle = DecoderLifeCycle.Converting
                        offset += 1
                        if (this.encoding != UTF_16BE) {
                            this.encoding = UTF_16BE
                            this.variant = UTF_16BE.newVariantDecoder()
                        }
                        return this.decodeToUtf8CheckingEndWithOffset(src, dst, last, offset)
                    }
                    return this.decodeToUtf8AfterOnePotentialBomByte(src, dst, last, offset, 0xFEu.toUByte())
                }
                DecoderLifeCycle.SeenUtf16LeFirst -> {
                    if (offset >= src.size) {
                        if (last) {
                            return this.decodeToUtf8AfterOnePotentialBomByte(src, dst, last, offset, 0xFFu.toUByte())
                        }
                        return Triple(DecoderResult.InputEmpty, offset, 0)
                    }
                    if (src[offset] == 0xFEu.toUByte()) {
                        this.lifeCycle = DecoderLifeCycle.Converting
                        offset += 1
                        if (this.encoding != UTF_16LE) {
                            this.encoding = UTF_16LE
                            this.variant = UTF_16LE.newVariantDecoder()
                        }
                        return this.decodeToUtf8CheckingEndWithOffset(src, dst, last, offset)
                    }
                    return this.decodeToUtf8AfterOnePotentialBomByte(src, dst, last, offset, 0xFFu.toUByte())
                }
                DecoderLifeCycle.ConvertingWithPendingBB -> {
                    check(offset == 0)
                    return this.decodeToUtf8AfterOnePotentialBomByte(src, dst, last, 0, 0xBBu.toUByte())
                }
                DecoderLifeCycle.Finished -> error("Must not use a decoder that has finished.")
            }
        }
    }

    public open fun decodeToUtf8AfterOnePotentialBomByte(src: List<UByte>, dst: MutableList<UByte>, last: Boolean, offset: Int, firstByte: UByte): Triple<DecoderResult, Int, Int> {
        this.lifeCycle = DecoderLifeCycle.Converting
        if (offset == 0) {
            val first = ubyteArrayOf(firstByte)
            var outRead = 0
            var (firstResult, _, firstWritten) = this.variant.decodeToUtf8Raw(first.asList(), dst, false)
            when (firstResult) {
                DecoderResult.InputEmpty -> {
                    val (result, read, written) = this.decodeToUtf8CheckingEnd(src, dst.subList(firstWritten, dst.size), last)
                    firstResult = result
                    outRead = read
                    firstWritten += written
                }
                is DecoderResult.Malformed -> {}
                DecoderResult.OutputFull -> {
                    error("Output buffer must have been too small.")
                }
            }
            return Triple(firstResult, outRead, firstWritten)
        }
        check(offset == 1)
        return this.decodeToUtf8CheckingEnd(src, dst, last)
    }

    public open fun decodeToUtf8AfterTwoPotentialBomBytes(src: List<UByte>, dst: MutableList<UByte>, last: Boolean, offset: Int): Triple<DecoderResult, Int, Int> {
        this.lifeCycle = DecoderLifeCycle.Converting
        if (offset == 0) {
            val efBb = ubyteArrayOf(0xEFu.toUByte(), 0xBBu.toUByte())
            var (firstResult, firstRead, firstWritten) = this.variant.decodeToUtf8Raw(efBb.asList(), dst, false)
            when (firstResult) {
                DecoderResult.InputEmpty -> {
                    val (result, read, written) = this.decodeToUtf8CheckingEnd(src, dst.subList(firstWritten, dst.size), last)
                    firstResult = result
                    firstRead = read
                    firstWritten += written
                }
                is DecoderResult.Malformed -> {
                    if (firstRead == 1) {
                        this.lifeCycle = DecoderLifeCycle.ConvertingWithPendingBB
                    }
                    firstRead = 0
                }
                DecoderResult.OutputFull -> {
                    error("Output buffer must have been too small.")
                }
            }
            return Triple(firstResult, firstRead, firstWritten)
        }
        if (offset == 1) {
            return this.decodeToUtf8AfterOnePotentialBomByte(src, dst, last, 0, 0xEFu.toUByte())
        }
        check(offset == 2)
        return this.decodeToUtf8CheckingEnd(src, dst, last)
    }

    /**
     * Calls `$ decodeToUtfCheckingEnd` with `offset` bytes omitted from
     * the start of `src` but adjusting the return values to show those bytes
     * as having been consumed.
     */
    public open fun decodeToUtf8CheckingEndWithOffset(src: List<UByte>, dst: MutableList<UByte>, last: Boolean, offset: Int): Triple<DecoderResult, Int, Int> {
        check(this.lifeCycle == DecoderLifeCycle.Converting)
        val (result, read, written) = this.decodeToUtf8CheckingEnd(((src).subList(offset, (src).size)), dst, last)
        return Triple(result, read + offset, written)
    }

    /**
     * Calls through to the delegate and adjusts life cycle iff `last` is
     * `true` and result is `DecoderResult.InputEmpty`.
     */
    public open fun decodeToUtf8CheckingEnd(src: List<UByte>, dst: MutableList<UByte>, last: Boolean): Triple<DecoderResult, Int, Int> {
        check(this.lifeCycle == DecoderLifeCycle.Converting)
        val (result, read, written) = this.variant.decodeToUtf8Raw(src, dst, last)
        if (last) {
            if (result == DecoderResult.InputEmpty) {
                this.lifeCycle = DecoderLifeCycle.Finished
            }
        }
        return Triple(result, read, written)
    }

    /**
     * Incrementally decode a byte stream into UTF-8 with type system signaling
     * of UTF-8 validity.
     *
     * This methods calls `decodeToUtf8` and then zeroes out up to three
     * bytes that aren't logically part of the write in order to retain the
     * UTF-8 validity even for the unwritten part of the buffer.
     *
     * See the documentation of the struct for documentation for `decode_ *`
     * methods collectively.
     *
     * Available to Rust only.
     */
    public open fun decodeToStrWithoutReplacement(src: List<UByte>, dst: String, last: Boolean): Triple<DecoderResult, Int, Int> {
        val bytes: MutableList<UByte> = dst.asBytesMut()
        val (result, read, written) = this.decodeToUtf8WithoutReplacement(src, bytes, last)
        val len = bytes.size
        var trail = written
        // Non-UTF-8 ASCII-compatible decoders may write up to `MAX_STRIDE_SIZE`
        // bytes of trailing garbage. No need to optimize non-ASCII-compatible
        // encodings to avoid overwriting here.
        if (this.encoding != UTF_8) {
            val max = min(len, trail + MAX_STRIDE_SIZE)
            while (trail < max) {
                bytes[trail] = 0u.toUByte()
                trail += 1
            }
        }
        while (trail < len && ((bytes[trail] and 0xC0u.toUByte()) == 0x80u.toUByte())) {
            bytes[trail] = 0u.toUByte()
            trail += 1
        }
        return Triple(result, read, written)
    }

    /**
     * Incrementally decode a byte stream into UTF-8 using a `String` receiver.
     *
     * Like the others, this method follows the logic that the output buffer is
     * caller-allocated. This method treats the capacity of the `String` as
     * the output limit. That is, this method guarantees not to cause a
     * reallocation of the backing buffer of `String`.
     *
     * The return value is a pair that contains the `DecoderResult` and the
     * number of bytes read. The number of bytes written is signaled via
     * the length of the `String` changing.
     *
     * See the documentation of the struct for documentation for `decode_ *`
     * methods collectively.
     *
     * Available to Rust only and only with the `alloc` feature enabled (enabled
     * by default).
     */
    public open fun decodeToStringWithoutReplacement(src: List<UByte>, dst: RustAllocString, last: Boolean): Pair<DecoderResult, Int> =
        run {
            val vec = dst.asMutVec()
            val oldLen = vec.len()
            val capacity = vec.capacity()
            vec.setLen(capacity)
            val (result, read, written) = run { val subSlice1 = vec.asSlice().subList(oldLen, vec.len()).toMutableList(); try { this.decodeToUtf8WithoutReplacement(src, subSlice1, last) } finally { for (subIdx1 in subSlice1.indices) vec.set((oldLen) + subIdx1, subSlice1[subIdx1]) } }
            vec.setLen(oldLen + written)
            Pair(result, read)
        }

    /**
     * Query the worst-case UTF-16 output size (with or without replacement).
     *
     * Returns the size of the output buffer in UTF-16 code units (`UShort`)
     * that will not overflow given the current state of the decoder and
     * `byteLength` number of additional input bytes or `None` if `Int`
     * would overflow.
     *
     * Since the REPLACEMENT CHARACTER fits into one UTF-16 code unit, the
     * return value of this method applies also in the
     * `_without_replacement` case.
     *
     * Available via the C wrapper.
     */
    public open fun maxUtf16BufferLength(byteLength: Int): Int? {
        // Need to consider a) the decoder morphing due to the BOM and b) a partial
        // BOM getting pushed to the underlying decoder.
        when (this.lifeCycle) {
            DecoderLifeCycle.Converting, DecoderLifeCycle.AtUtf8Start, DecoderLifeCycle.AtUtf16LeStart, DecoderLifeCycle.AtUtf16BeStart -> {
                return this.variant.maxUtf16BufferLength(byteLength)
            }
            DecoderLifeCycle.AtStart -> {
                when (val matchVal = byteLength.checkedAdd(1)) {
                    null -> {}
                    else -> {
                        val utf8Bom = matchVal
                        when (val matchVal1 = checkedAdd(1, checkedDiv(byteLength.checkedAdd(1), 2))) {
                            null -> {}
                            else -> {
                                val utf16Bom = matchVal1
                                val utfBom = max(utf8Bom, utf16Bom)
                                val encoding = this.encoding()
                                if (encoding == UTF_8 || encoding == UTF_16LE || encoding == UTF_16BE) {
                                    // No need to consider the internal state of the underlying decoder,
                                    // because it is at start, because no data has reached it yet.
                                    return utfBom
                                } else when (val matchVal2 = this.variant.maxUtf16BufferLength(byteLength)) {
                                    null -> {}
                                    else -> {
                                        val nonBom = matchVal2
                                        return max(utfBom, nonBom)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            DecoderLifeCycle.SeenUtf8First, DecoderLifeCycle.SeenUtf8Second -> {
                // Add two bytes even when only one byte has been seen,
                // because the one byte can become a lead byte in multibyte
                // decoders, but only after the decoder has been queried
                // for max length, so the decoder's own logic for adding
                // one for a pending lead cannot work.
                when (val matchVal3 = byteLength.checkedAdd(2)) {
                    null -> {}
                    else -> {
                        val sum = matchVal3
                        when (val matchVal4 = sum.checkedAdd(1)) {
                            null -> {}
                            else -> {
                                val utf8Bom1 = matchVal4
                                if (this.encoding() == UTF_8) {
                                    // No need to consider the internal state of the underlying decoder,
                                    // because it is at start, because no data has reached it yet.
                                    return utf8Bom1
                                } else when (val matchVal5 = this.variant.maxUtf16BufferLength(sum)) {
                                    null -> {}
                                    else -> {
                                        val nonBom1 = matchVal5
                                        return max(utf8Bom1, nonBom1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            DecoderLifeCycle.ConvertingWithPendingBB -> {
                when (val matchVal6 = byteLength.checkedAdd(2)) {
                    null -> {}
                    else -> {
                        val sum1 = matchVal6
                        return this.variant.maxUtf16BufferLength(sum1)
                    }
                }
            }
            DecoderLifeCycle.SeenUtf16LeFirst, DecoderLifeCycle.SeenUtf16BeFirst -> {
                // Add two bytes even when only one byte has been seen,
                // because the one byte can become a lead byte in multibyte
                // decoders, but only after the decoder has been queried
                // for max length, so the decoder's own logic for adding
                // one for a pending lead cannot work.
                when (val matchVal7 = byteLength.checkedAdd(2)) {
                    null -> {}
                    else -> {
                        val sum2 = matchVal7
                        when (val matchVal8 = checkedAdd(1, checkedDiv(sum2.checkedAdd(1), 2))) {
                            null -> {}
                            else -> {
                                val utf16Bom1 = matchVal8
                                val encoding1 = this.encoding()
                                if (encoding1 == UTF_16LE || encoding1 == UTF_16BE) {
                                    // No need to consider the internal state of the underlying decoder,
                                    // because it is at start, because no data has reached it yet.
                                    return utf16Bom1
                                } else when (val matchVal9 = this.variant.maxUtf16BufferLength(sum2)) {
                                    null -> {}
                                    else -> {
                                        val nonBom2 = matchVal9
                                        return max(utf16Bom1, nonBom2)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            DecoderLifeCycle.Finished -> error("Must not use a decoder that has finished.")
        }
        return null
    }

    /**
     * Incrementally decode a byte stream into UTF-16 with malformed sequences
     * replaced with the REPLACEMENT CHARACTER.
     *
     * See the documentation of the struct for documentation for `decode_ *`
     * methods collectively.
     *
     * Available via the C wrapper.
     */
    public open fun decodeToUtf16(src: List<UByte>, dst: MutableList<UShort>, last: Boolean): List<Any?> {
        var hadErrors = false
        var totalRead = 0
        var totalWritten = 0
        while (true) {
            val (result, read, written) = this.decodeToUtf16WithoutReplacement(((src).subList(totalRead, (src).size)), dst.subList(totalWritten, dst.size), last)
            totalRead += read
            totalWritten += written
            when (result) {
                DecoderResult.InputEmpty -> {
                    return listOf(CoderResult.InputEmpty, totalRead, totalWritten, hadErrors)
                }
                DecoderResult.OutputFull -> {
                    return listOf(CoderResult.OutputFull, totalRead, totalWritten, hadErrors)
                }
                is DecoderResult.Malformed -> {
                    hadErrors = true
                    // There should always be space for the U+FFFD, because
                    // otherwise we'd have gotten OutputFull already.
                    dst[totalWritten] = 0xFFFDu.toUShort()
                    totalWritten += 1
                }
            }
        }
    }

    /**
     * Incrementally decode a byte stream into UTF-16
     * _without replacement_.
     *
     * See the documentation of the struct for
     * documentation for `decode_ *` methods
     * collectively.
     *
     * Available via the C wrapper.
     */
    public open fun decodeToUtf16WithoutReplacement(src: List<UByte>, dst: MutableList<UShort>, last: Boolean): Triple<DecoderResult, Int, Int> {
        var offset = 0
        while (true) {
            when (this.lifeCycle) {
                DecoderLifeCycle.Converting -> {
                    return this.decodeToUtf16CheckingEnd(src, dst, last)
                }
                DecoderLifeCycle.AtStart -> {
                    check(offset == 0)
                    if (src.isEmpty()) {
                        return Triple(DecoderResult.InputEmpty, 0, 0)
                    }
                    when (src[0]) {
                        0xEFu.toUByte() -> {
                            this.lifeCycle = DecoderLifeCycle.SeenUtf8First
                            offset += 1
                            continue
                        }
                        0xFEu.toUByte() -> {
                            this.lifeCycle = DecoderLifeCycle.SeenUtf16BeFirst
                            offset += 1
                            continue
                        }
                        0xFFu.toUByte() -> {
                            this.lifeCycle = DecoderLifeCycle.SeenUtf16LeFirst
                            offset += 1
                            continue
                        }
                        else -> {
                            this.lifeCycle = DecoderLifeCycle.Converting
                            continue
                        }
                    }
                }
                DecoderLifeCycle.AtUtf8Start -> {
                    check(offset == 0)
                    if (src.isEmpty()) {
                        return Triple(DecoderResult.InputEmpty, 0, 0)
                    }
                    when (src[0]) {
                        0xEFu.toUByte() -> {
                            this.lifeCycle = DecoderLifeCycle.SeenUtf8First
                            offset += 1
                            continue
                        }
                        else -> {
                            this.lifeCycle = DecoderLifeCycle.Converting
                            continue
                        }
                    }
                }
                DecoderLifeCycle.AtUtf16BeStart -> {
                    check(offset == 0)
                    if (src.isEmpty()) {
                        return Triple(DecoderResult.InputEmpty, 0, 0)
                    }
                    when (src[0]) {
                        0xFEu.toUByte() -> {
                            this.lifeCycle = DecoderLifeCycle.SeenUtf16BeFirst
                            offset += 1
                            continue
                        }
                        else -> {
                            this.lifeCycle = DecoderLifeCycle.Converting
                            continue
                        }
                    }
                }
                DecoderLifeCycle.AtUtf16LeStart -> {
                    check(offset == 0)
                    if (src.isEmpty()) {
                        return Triple(DecoderResult.InputEmpty, 0, 0)
                    }
                    when (src[0]) {
                        0xFFu.toUByte() -> {
                            this.lifeCycle = DecoderLifeCycle.SeenUtf16LeFirst
                            offset += 1
                            continue
                        }
                        else -> {
                            this.lifeCycle = DecoderLifeCycle.Converting
                            continue
                        }
                    }
                }
                DecoderLifeCycle.SeenUtf8First -> {
                    if (offset >= src.size) {
                        if (last) {
                            return this.decodeToUtf16AfterOnePotentialBomByte(src, dst, last, offset, 0xEFu.toUByte())
                        }
                        return Triple(DecoderResult.InputEmpty, offset, 0)
                    }
                    if (src[offset] == 0xBBu.toUByte()) {
                        this.lifeCycle = DecoderLifeCycle.SeenUtf8Second
                        offset += 1
                        continue
                    }
                    return this.decodeToUtf16AfterOnePotentialBomByte(src, dst, last, offset, 0xEFu.toUByte())
                }
                DecoderLifeCycle.SeenUtf8Second -> {
                    if (offset >= src.size) {
                        if (last) {
                            return this.decodeToUtf16AfterTwoPotentialBomBytes(src, dst, last, offset)
                        }
                        return Triple(DecoderResult.InputEmpty, offset, 0)
                    }
                    if (src[offset] == 0xBFu.toUByte()) {
                        this.lifeCycle = DecoderLifeCycle.Converting
                        offset += 1
                        if (this.encoding != UTF_8) {
                            this.encoding = UTF_8
                            this.variant = UTF_8.newVariantDecoder()
                        }
                        return this.decodeToUtf16CheckingEndWithOffset(src, dst, last, offset)
                    }
                    return this.decodeToUtf16AfterTwoPotentialBomBytes(src, dst, last, offset)
                }
                DecoderLifeCycle.SeenUtf16BeFirst -> {
                    if (offset >= src.size) {
                        if (last) {
                            return this.decodeToUtf16AfterOnePotentialBomByte(src, dst, last, offset, 0xFEu.toUByte())
                        }
                        return Triple(DecoderResult.InputEmpty, offset, 0)
                    }
                    if (src[offset] == 0xFFu.toUByte()) {
                        this.lifeCycle = DecoderLifeCycle.Converting
                        offset += 1
                        if (this.encoding != UTF_16BE) {
                            this.encoding = UTF_16BE
                            this.variant = UTF_16BE.newVariantDecoder()
                        }
                        return this.decodeToUtf16CheckingEndWithOffset(src, dst, last, offset)
                    }
                    return this.decodeToUtf16AfterOnePotentialBomByte(src, dst, last, offset, 0xFEu.toUByte())
                }
                DecoderLifeCycle.SeenUtf16LeFirst -> {
                    if (offset >= src.size) {
                        if (last) {
                            return this.decodeToUtf16AfterOnePotentialBomByte(src, dst, last, offset, 0xFFu.toUByte())
                        }
                        return Triple(DecoderResult.InputEmpty, offset, 0)
                    }
                    if (src[offset] == 0xFEu.toUByte()) {
                        this.lifeCycle = DecoderLifeCycle.Converting
                        offset += 1
                        if (this.encoding != UTF_16LE) {
                            this.encoding = UTF_16LE
                            this.variant = UTF_16LE.newVariantDecoder()
                        }
                        return this.decodeToUtf16CheckingEndWithOffset(src, dst, last, offset)
                    }
                    return this.decodeToUtf16AfterOnePotentialBomByte(src, dst, last, offset, 0xFFu.toUByte())
                }
                DecoderLifeCycle.ConvertingWithPendingBB -> {
                    check(offset == 0)
                    return this.decodeToUtf16AfterOnePotentialBomByte(src, dst, last, 0, 0xBBu.toUByte())
                }
                DecoderLifeCycle.Finished -> error("Must not use a decoder that has finished.")
            }
        }
    }

    public open fun decodeToUtf16AfterOnePotentialBomByte(src: List<UByte>, dst: MutableList<UShort>, last: Boolean, offset: Int, firstByte: UByte): Triple<DecoderResult, Int, Int> {
        this.lifeCycle = DecoderLifeCycle.Converting
        if (offset == 0) {
            val first = ubyteArrayOf(firstByte)
            var outRead = 0
            var (firstResult, _, firstWritten) = this.variant.decodeToUtf16Raw(first.asList(), dst, false)
            when (firstResult) {
                DecoderResult.InputEmpty -> {
                    val (result, read, written) = this.decodeToUtf16CheckingEnd(src, dst.subList(firstWritten, dst.size), last)
                    firstResult = result
                    outRead = read
                    firstWritten += written
                }
                is DecoderResult.Malformed -> {}
                DecoderResult.OutputFull -> {
                    error("Output buffer must have been too small.")
                }
            }
            return Triple(firstResult, outRead, firstWritten)
        }
        check(offset == 1)
        return this.decodeToUtf16CheckingEnd(src, dst, last)
    }

    public open fun decodeToUtf16AfterTwoPotentialBomBytes(src: List<UByte>, dst: MutableList<UShort>, last: Boolean, offset: Int): Triple<DecoderResult, Int, Int> {
        this.lifeCycle = DecoderLifeCycle.Converting
        if (offset == 0) {
            val efBb = ubyteArrayOf(0xEFu.toUByte(), 0xBBu.toUByte())
            var (firstResult, firstRead, firstWritten) = this.variant.decodeToUtf16Raw(efBb.asList(), dst, false)
            when (firstResult) {
                DecoderResult.InputEmpty -> {
                    val (result, read, written) = this.decodeToUtf16CheckingEnd(src, dst.subList(firstWritten, dst.size), last)
                    firstResult = result
                    firstRead = read
                    firstWritten += written
                }
                is DecoderResult.Malformed -> {
                    if (firstRead == 1) {
                        this.lifeCycle = DecoderLifeCycle.ConvertingWithPendingBB
                    }
                    firstRead = 0
                }
                DecoderResult.OutputFull -> {
                    error("Output buffer must have been too small.")
                }
            }
            return Triple(firstResult, firstRead, firstWritten)
        }
        if (offset == 1) {
            return this.decodeToUtf16AfterOnePotentialBomByte(src, dst, last, 0, 0xEFu.toUByte())
        }
        check(offset == 2)
        return this.decodeToUtf16CheckingEnd(src, dst, last)
    }

    /**
     * Calls `$ decodeToUtfCheckingEnd` with `offset` bytes omitted from
     * the start of `src` but adjusting the return values to show those bytes
     * as having been consumed.
     */
    public open fun decodeToUtf16CheckingEndWithOffset(src: List<UByte>, dst: MutableList<UShort>, last: Boolean, offset: Int): Triple<DecoderResult, Int, Int> {
        check(this.lifeCycle == DecoderLifeCycle.Converting)
        val (result, read, written) = this.decodeToUtf16CheckingEnd(((src).subList(offset, (src).size)), dst, last)
        return Triple(result, read + offset, written)
    }

    /**
     * Calls through to the delegate and adjusts life cycle iff `last` is
     * `true` and result is `DecoderResult.InputEmpty`.
     */
    public open fun decodeToUtf16CheckingEnd(src: List<UByte>, dst: MutableList<UShort>, last: Boolean): Triple<DecoderResult, Int, Int> {
        check(this.lifeCycle == DecoderLifeCycle.Converting)
        val (result, read, written) = this.variant.decodeToUtf16Raw(src, dst, last)
        if (last) {
            if (result == DecoderResult.InputEmpty) {
                this.lifeCycle = DecoderLifeCycle.Finished
            }
        }
        return Triple(result, read, written)
    }

    /**
     * Checks for compatibility with storing Unicode scalar values as unsigned
     * bytes taking into account the state of the decoder.
     *
     * Returns `None` if the decoder is not in a neutral state, including waiting
     * for the BOM, or if the encoding is never Latin1-byte-compatible.
     *
     * Otherwise returns the index of the first byte whose unsigned value doesn't
     * directly correspond to the decoded Unicode scalar value, or the length
     * of the input if all bytes in the input decode directly to scalar values
     * corresponding to the unsigned byte values.
     *
     * Does not change the state of the decoder.
     *
     * Do not use this unless you are supporting SpiderMonkey/V8-style string
     * storage optimizations.
     *
     * Available via the C wrapper.
     */
    public open fun latin1ByteCompatibleUpTo(bytes: List<UByte>): Int? {
        return when (this.lifeCycle) {
            DecoderLifeCycle.Converting -> {
                return this.variant.latin1ByteCompatibleUpTo(bytes)
            }
            DecoderLifeCycle.Finished -> error("Must not use a decoder that has finished.")
            else -> null
        }
    }

    public companion object {
        public fun new(enc: Encoding, decoder: VariantDecoder, sniffing: BomHandling): Decoder =
            Decoder(encoding = enc, variant = decoder, lifeCycle = when (sniffing) {
                BomHandling.Off -> DecoderLifeCycle.Converting
                BomHandling.Sniff -> DecoderLifeCycle.AtStart
                BomHandling.Remove -> {
                    if (enc == UTF_8) {
                        DecoderLifeCycle.AtUtf8Start
                    } else if (enc == UTF_16BE) {
                        DecoderLifeCycle.AtUtf16BeStart
                    } else if (enc == UTF_16LE) {
                        DecoderLifeCycle.AtUtf16LeStart
                    } else {
                        DecoderLifeCycle.Converting
                    }
                }
            })
    }
}

/**
 * A converter that encodes a Unicode stream into bytes according to a
 * character encoding in a streaming (incremental) manner.
 *
 * The various `encode_ *` methods take an input buffer (`src`) and an output
 * buffer `dst` both of which are caller-allocated. There are variants for
 * both UTF-8 and UTF-16 input buffers.
 *
 * An `encode_ *` method encode characters from `src` into bytes characters
 * stored into `dst` until one of the following three things happens:
 *
 * 1. An unmappable character is encountered (`* _without_replacement` variants
 *    only).
 *
 * 2. The output buffer has been filled so near capacity that the decoder
 *    cannot be sure that processing an additional character of input wouldn't
 *    cause so much output that the output buffer would overflow.
 *
 * 3. All the input characters have been processed.
 *
 * The `encode_ *` method then returns tuple of a status indicating which one
 * of the three reasons to return happened, how many input code units (`UByte`
 * when encoding from UTF-8 and `UShort` when encoding from UTF-16) were read,
 * how many output bytes were written (except when encoding into `Vec<UByte>`,
 * whose length change indicates this), and in the case of the variants that
 * perform replacement, a boolean indicating whether an unmappable
 * character was replaced with a numeric character reference during the call.
 *
 * The number of bytes "written" is what's logically written. Garbage may be
 * written in the output buffer beyond the point logically written to.
 *
 * In the case of the methods whose name ends with
 * `* _without_replacement`, the status is an [`EncoderResult`][1] enumeration
 * (possibilities `Unmappable`, `OutputFull` and `InputEmpty` corresponding to
 * the three cases listed above).
 *
 * In the case of methods whose name does not end with
 * `* _without_replacement`, unmappable characters are automatically replaced
 * with the corresponding numeric character references and unmappable
 * characters do not cause the methods to return early.
 *
 * When encoding from UTF-8 without replacement, the methods are guaranteed
 * not to return indicating that more output space is needed if the length
 * of the output buffer is at least the length returned by
 * [`maxBufferLengthFromUtf8WithoutReplacement`][2]. When encoding from
 * UTF-8 with replacement, the length of the output buffer that guarantees the
 * methods not to return indicating that more output space is needed in the
 * absence of unmappable characters is given by
 * [`maxBufferLengthFromUtf8IfNoUnmappables`][3]. When encoding from
 * UTF-16 without replacement, the methods are guaranteed not to return
 * indicating that more output space is needed if the length of the output
 * buffer is at least the length returned by
 * [`maxBufferLengthFromUtf16WithoutReplacement`][4]. When encoding
 * from UTF-16 with replacement, the the length of the output buffer that
 * guarantees the methods not to return indicating that more output space is
 * needed in the absence of unmappable characters is given by
 * [`maxBufferLengthFromUtf16IfNoUnmappables`][5].
 * When encoding with replacement, applications are not expected to size the
 * buffer for the worst case ahead of time but to resize the buffer if there
 * are unmappable characters. This is why max length queries are only available
 * for the case where there are no unmappable characters.
 *
 * When encoding from UTF-8, each `src` buffer _must_ be valid UTF-8. (When
 * calling from Rust, the type system takes care of this.) When encoding from
 * UTF-16, unpaired surrogates in the input are treated as U+FFFD REPLACEMENT
 * CHARACTERS. Therefore, in order for astral characters not to turn into a
 * pair of REPLACEMENT CHARACTERS, the caller must ensure that surrogate pairs
 * are not split across input buffer boundaries.
 *
 * After an `encode_ *` call returns, the output produced so far, taken as a
 * whole from the start of the stream, is guaranteed to consist of a valid
 * byte sequence in the target encoding. (I.e. the code unit sequence for a
 * character is guaranteed not to be split across output buffers. However, due
 * to the stateful nature of ISO-2022-JP, the stream needs to be considered
 * from the start for it to be valid. For other encodings, the validity holds
 * on a per-output buffer basis.)
 *
 * The boolean argument `last` indicates that the end of the stream is reached
 * when all the characters in `src` have been consumed. This argument is needed
 * for ISO-2022-JP and is ignored for other encodings.
 *
 * An `Encoder` object can be used to incrementally encode a byte stream.
 *
 * During the processing of a single stream, the caller must call `encode_ *`
 * zero or more times with `last` set to `false` and then call `encode_ *` at
 * least once with `last` set to `true`. If `encode_ *` returns `InputEmpty`,
 * the processing of the stream has ended. Otherwise, the caller must call
 * `encode_ *` again with `last` set to `true` (or treat an `Unmappable` result
 * as a fatal error).
 *
 * Once the stream has ended, the `Encoder` object must not be used anymore.
 * That is, you need to create another one to process another stream.
 *
 * When the encoder returns `OutputFull` or the encoder returns `Unmappable`
 * and the caller does not wish to treat it as a fatal error, the input buffer
 * `src` may not have been completely consumed. In that case, the caller must
 * pass the unconsumed contents of `src` to `encode_ *` again upon the next
 * call.
 *
 * [1]: enum.EncoderResult.html
 * [2]: #method.maxBufferLengthFromUtf8WithoutReplacement
 * [3]: #method.maxBufferLengthFromUtf8IfNoUnmappables
 * [4]: #method.maxBufferLengthFromUtf16WithoutReplacement
 * [5]: #method.maxBufferLengthFromUtf16IfNoUnmappables
 *
 * # Infinite loops
 *
 * When converting with a fixed-size output buffer whose size is too small to
 * accommodate one character of output, an infinite loop ensues. When
 * converting with a fixed-size output buffer, it generally makes sense to
 * make the buffer fairly large (e.g. couple of kilobytes).
 */
public open class Encoder(
    internal var encoding: Encoding,
    public var variant: VariantEncoder,
) {
    /**
     * The `Encoding` this `Encoder` is for.
     */
    public open fun encoding(): Encoding = this.encoding

    /**
     * Returns `true` if this is an ISO-2022-JP encoder that's not in the
     * ASCII state and `false` otherwise.
     */
    public open fun hasPendingState(): Boolean = this.variant.hasPendingState()

    /**
     * Query the worst-case output size when encoding from UTF-8 with
     * replacement.
     *
     * Returns the size of the output buffer in bytes that will not overflow
     * given the current state of the encoder and `byteLength` number of
     * additional input code units if there are no unmappable characters in
     * the input or `None` if `Int` would overflow.
     *
     * Available via the C wrapper.
     */
    public open fun maxBufferLengthFromUtf8IfNoUnmappables(byteLength: Int): Int? =
        checkedAdd(if (this.encoding().canEncodeEverything()) {
            0
        } else {
            NCR_EXTRA
        }, this.maxBufferLengthFromUtf8WithoutReplacement(byteLength))

    /**
     * Query the worst-case output size when encoding from UTF-8 without
     * replacement.
     *
     * Returns the size of the output buffer in bytes that will not overflow
     * given the current state of the encoder and `byteLength` number of
     * additional input code units or `None` if `Int` would overflow.
     *
     * Available via the C wrapper.
     */
    public open fun maxBufferLengthFromUtf8WithoutReplacement(byteLength: Int): Int? = this.variant.maxBufferLengthFromUtf8WithoutReplacement(byteLength)

    /**
     * Incrementally encode into byte stream from UTF-8 with unmappable
     * characters replaced with HTML (decimal) numeric character references.
     *
     * See the documentation of the struct for documentation for `encode_ *`
     * methods collectively.
     *
     * Available via the C wrapper.
     */
    public open fun encodeFromUtf8(src: String, dst: MutableList<UByte>, last: Boolean): List<Any?> {
        val dstLen = dst.size
        val effectiveDstLen =
            if (this.encoding().canEncodeEverything()) {
                dstLen
            } else {
                if (dstLen < NCR_EXTRA) {
                    if (src.isEmpty() && !(last && this.hasPendingState())) {
                        return listOf(CoderResult.InputEmpty, 0, 0, false)
                    }
                    return listOf(CoderResult.OutputFull, 0, 0, false)
                }
                dstLen - NCR_EXTRA
            }
        var hadUnmappables = false
        var totalRead = 0
        var totalWritten = 0
        while (true) {
            val (result, read, written) = this.encodeFromUtf8WithoutReplacement(src.substring(totalRead), dst.subList(totalWritten, effectiveDstLen), last)
            totalRead += read
            totalWritten += written
            when (result) {
                EncoderResult.InputEmpty -> {
                    return listOf(CoderResult.InputEmpty, totalRead, totalWritten, hadUnmappables)
                }
                EncoderResult.OutputFull -> {
                    return listOf(CoderResult.OutputFull, totalRead, totalWritten, hadUnmappables)
                }
                is EncoderResult.Unmappable -> {
                    val (unmappable) = result
                    hadUnmappables = true
                    check(dst.size - totalWritten >= NCR_EXTRA)
                    check(this.encoding() != UTF_16BE)
                    check(this.encoding() != UTF_16LE)
                    // Additionally, Iso2022JpEncoder is responsible for
                    // transitioning to ASCII when returning with Unmappable.
                    totalWritten += writeNcr(unmappable, dst.subList(totalWritten, dst.size))
                    if (totalWritten >= effectiveDstLen) {
                        if (totalRead == src.length && !(last && this.hasPendingState())) {
                            return listOf(CoderResult.InputEmpty, totalRead, totalWritten, hadUnmappables)
                        }
                        return listOf(CoderResult.OutputFull, totalRead, totalWritten, hadUnmappables)
                    }
                }
            }
        }
    }

    /**
     * Incrementally encode into byte stream from UTF-8 with unmappable
     * characters replaced with HTML (decimal) numeric character references.
     *
     * See the documentation of the struct for documentation for `encode_ *`
     * methods collectively.
     *
     * Available to Rust only and only with the `alloc` feature enabled (enabled
     * by default).
     */
    public open fun encodeFromUtf8ToVec(src: String, dst: Vec<UByte, Global>, last: Boolean): Triple<CoderResult, Int, Boolean> =
        run {
            val oldLen = dst.len()
            val capacity = dst.capacity()
            dst.setLen(capacity)
            val tupleVal = run { val subSlice1 = dst.asSlice().subList(oldLen, dst.len()).toMutableList(); try { this.encodeFromUtf8(src, subSlice1, last) } finally { for (subIdx1 in subSlice1.indices) dst.set((oldLen) + subIdx1, subSlice1[subIdx1]) } }
            val result = tupleVal[0] as CoderResult
            val read = tupleVal[1] as Int
            val written = tupleVal[2] as Int
            val replaced = tupleVal[3] as Boolean
            dst.setLen(oldLen + written)
            Triple(result, read, replaced)
        }

    /**
     * Incrementally encode into byte stream from UTF-8 _without replacement_.
     *
     * See the documentation of the struct for documentation for `encode_ *`
     * methods collectively.
     *
     * Available via the C wrapper.
     */
    public open fun encodeFromUtf8WithoutReplacement(src: String, dst: MutableList<UByte>, last: Boolean): Triple<EncoderResult, Int, Int> = this.variant.encodeFromUtf8Raw(src, dst, last)

    /**
     * Incrementally encode into byte stream from UTF-8 _without replacement_.
     *
     * See the documentation of the struct for documentation for `encode_ *`
     * methods collectively.
     *
     * Available to Rust only and only with the `alloc` feature enabled (enabled
     * by default).
     */
    public open fun encodeFromUtf8ToVecWithoutReplacement(src: String, dst: Vec<UByte, Global>, last: Boolean): Pair<EncoderResult, Int> =
        run {
            val oldLen = dst.len()
            val capacity = dst.capacity()
            dst.setLen(capacity)
            val (result, read, written) = run { val subSlice1 = dst.asSlice().subList(oldLen, dst.len()).toMutableList(); try { this.encodeFromUtf8WithoutReplacement(src, subSlice1, last) } finally { for (subIdx1 in subSlice1.indices) dst.set((oldLen) + subIdx1, subSlice1[subIdx1]) } }
            dst.setLen(oldLen + written)
            Pair(result, read)
        }

    /**
     * Query the worst-case output size when encoding from UTF-16 with
     * replacement.
     *
     * Returns the size of the output buffer in bytes that will not overflow
     * given the current state of the encoder and `u16Length` number of
     * additional input code units if there are no unmappable characters in
     * the input or `None` if `Int` would overflow.
     *
     * Available via the C wrapper.
     */
    public open fun maxBufferLengthFromUtf16IfNoUnmappables(u16Length: Int): Int? =
        checkedAdd(if (this.encoding().canEncodeEverything()) {
            0
        } else {
            NCR_EXTRA
        }, this.maxBufferLengthFromUtf16WithoutReplacement(u16Length))

    /**
     * Query the worst-case output size when encoding from UTF-16 without
     * replacement.
     *
     * Returns the size of the output buffer in bytes that will not overflow
     * given the current state of the encoder and `u16Length` number of
     * additional input code units or `None` if `Int` would overflow.
     *
     * Available via the C wrapper.
     */
    public open fun maxBufferLengthFromUtf16WithoutReplacement(u16Length: Int): Int? = this.variant.maxBufferLengthFromUtf16WithoutReplacement(u16Length)

    /**
     * Incrementally encode into byte stream from UTF-16 with unmappable
     * characters replaced with HTML (decimal) numeric character references.
     *
     * See the documentation of the struct for documentation for `encode_ *`
     * methods collectively.
     *
     * Available via the C wrapper.
     */
    public open fun encodeFromUtf16(src: List<UShort>, dst: MutableList<UByte>, last: Boolean): List<Any?> {
        val dstLen = dst.size
        val effectiveDstLen =
            if (this.encoding().canEncodeEverything()) {
                dstLen
            } else {
                if (dstLen < NCR_EXTRA) {
                    if (src.isEmpty() && !(last && this.hasPendingState())) {
                        return listOf(CoderResult.InputEmpty, 0, 0, false)
                    }
                    return listOf(CoderResult.OutputFull, 0, 0, false)
                }
                dstLen - NCR_EXTRA
            }
        var hadUnmappables = false
        var totalRead = 0
        var totalWritten = 0
        while (true) {
            val (result, read, written) = this.encodeFromUtf16WithoutReplacement(((src).subList(totalRead, (src).size)), dst.subList(totalWritten, effectiveDstLen), last)
            totalRead += read
            totalWritten += written
            when (result) {
                EncoderResult.InputEmpty -> {
                    return listOf(CoderResult.InputEmpty, totalRead, totalWritten, hadUnmappables)
                }
                EncoderResult.OutputFull -> {
                    return listOf(CoderResult.OutputFull, totalRead, totalWritten, hadUnmappables)
                }
                is EncoderResult.Unmappable -> {
                    val (unmappable) = result
                    hadUnmappables = true
                    check(dst.size - totalWritten >= NCR_EXTRA)
                    // There are no UTF-16 encoders and even if there were,
                    // they'd never have unmappables.
                    check(this.encoding() != UTF_16BE)
                    check(this.encoding() != UTF_16LE)
                    // Additionally, Iso2022JpEncoder is responsible for
                    // transitioning to ASCII when returning with Unmappable
                    // from the jis0208 state. That is, when we encode
                    // ISO-2022-JP and come here, the encoder is in either the
                    // ASCII or the Roman state. We are allowed to generate any
                    // printable ASCII excluding \ and ~.
                    totalWritten += writeNcr(unmappable, dst.subList(totalWritten, dst.size))
                    if (totalWritten >= effectiveDstLen) {
                        if (totalRead == src.size && !(last && this.hasPendingState())) {
                            return listOf(CoderResult.InputEmpty, totalRead, totalWritten, hadUnmappables)
                        }
                        return listOf(CoderResult.OutputFull, totalRead, totalWritten, hadUnmappables)
                    }
                }
            }
        }
    }

    /**
     * Incrementally encode into byte stream from UTF-16 _without replacement_.
     *
     * See the documentation of the struct for documentation for `encode_ *`
     * methods collectively.
     *
     * Available via the C wrapper.
     */
    public open fun encodeFromUtf16WithoutReplacement(src: List<UShort>, dst: MutableList<UByte>, last: Boolean): Triple<EncoderResult, Int, Int> = this.variant.encodeFromUtf16Raw(src, dst, last)

    public companion object {
        public fun new(enc: Encoding, encoder: VariantEncoder): Encoder = Encoder(encoding = enc, variant = encoder)
    }
}
