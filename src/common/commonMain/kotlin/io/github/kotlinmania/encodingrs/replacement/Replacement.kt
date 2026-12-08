// port-lint: source replacement.rs
package io.github.kotlinmania.encodingrs.replacement

import io.github.kotlinmania.encodingrs.DecoderResult
import io.github.kotlinmania.encodingrs.variant.VariantDecoder

public open class ReplacementDecoder(
    public var emitted: Boolean,
) {
    public open fun maxUtf16BufferLength(u16Length: Int): Int? = 1

    public open fun maxUtf8BufferLengthWithoutReplacement(byteLength: Int): Int? = 3

    public open fun maxUtf8BufferLength(byteLength: Int): Int? = 3

    public open fun decodeToUtf16Raw(src: List<UByte>, dst: MutableList<UShort>, last: Boolean): Triple<DecoderResult, Int, Int> {
        // Don't err if the input stream is empty. See
        // https://github.com/whatwg/encoding/issues/33
        return if (this.emitted || src.isEmpty()) {
            Triple(DecoderResult.InputEmpty, src.size, 0)
        } else if (dst.isEmpty()) {
            // Make sure there's room for the replacement character.
            Triple(DecoderResult.OutputFull, 0, 0)
        } else {
            this.emitted = true
            Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), 1, 0)
        }
    }

    public open fun decodeToUtf8Raw(src: List<UByte>, dst: MutableList<UByte>, last: Boolean): Triple<DecoderResult, Int, Int> {
        // Don't err if the input stream is empty. See
        // https://github.com/whatwg/encoding/issues/33
        return if (this.emitted || src.isEmpty()) {
            Triple(DecoderResult.InputEmpty, src.size, 0)
        } else if (dst.size < 3) {
            // Make sure there's room for the replacement character.
            Triple(DecoderResult.OutputFull, 0, 0)
        } else {
            this.emitted = true
            Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), 1, 0)
        }
    }

    public companion object {
        public fun new(): VariantDecoder = VariantDecoder.Replacement(ReplacementDecoder(emitted = false))
    }
}
