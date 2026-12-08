// port-lint: source testing.rs
package io.github.kotlinmania.encodingrs

internal object Testing {
    private fun assertEq(expected: Any?, actual: Any?, message: String? = null) {
        check(expected == actual) { message ?: "Expected <$expected>, got <$actual>" }
    }

    fun decode(encoding: Encoding, bytes: ByteArray, expect: String) {
        val range = 0 until 32
        for (i in range) {
            val vec = ByteArray(i + bytes.size)
            val sb = StringBuilder()
            for (j in 0 until i) {
                val c = (0x40 + j).toByte()
                vec[j] = c
                sb.append(c.toInt().toChar())
            }
            bytes.copyInto(vec, destinationOffset = i)
            sb.append(expect)
            decodeWithoutPaddingImpl(encoding, vec, sb.toString(), i)
        }
    }

    fun decodeWithoutPadding(encoding: Encoding, bytes: ByteArray, expect: String) {
        decodeWithoutPaddingImpl(encoding, bytes, expect, 0)
    }

    fun decodeWithoutPaddingImpl(
        encoding: Encoding,
        bytes: ByteArray,
        expect: String,
        padding: Int,
    ) {
        decodeToUtf16Impl(encoding, bytes, expect.toCharArray(), padding)
        decodeToUtf8Impl(encoding, bytes, expect, padding)
        decodeToString(encoding, bytes, expect)
    }

    fun encode(encoding: Encoding, string: String, expect: ByteArray) {
        val range = 0 until 32
        for (i in range) {
            val vec = ByteArray(i + expect.size)
            for (j in 0 until i) {
                vec[j] = (0x40 + j).toByte()
            }
            expect.copyInto(vec, destinationOffset = i)
            val s =
                buildString {
                    for (j in 0 until i) {
                        append((0x40 + j).toChar())
                    }
                    append(string)
                }
            encodeWithoutPadding(encoding, s, vec)
        }
    }

    fun encodeWithoutPadding(encoding: Encoding, string: String, expect: ByteArray) {
        encodeFromUtf8(encoding, string, expect)
        encodeFromUtf16(encoding, utf16FromUtf8(string), expect)
        encodeToVec(encoding, string, expect)
    }

    fun decodeToUtf16(encoding: Encoding, bytes: ByteArray, expect: CharArray) {
        decodeToUtf16Impl(encoding, bytes, expect, 0)
    }

    fun decodeToUtf16Impl(
        encoding: Encoding,
        bytes: ByteArray,
        expect: CharArray,
        padding: Int,
    ) {
        for (i in padding..bytes.size) {
            val head = bytes.copyOfRange(0, i)
            val tail = bytes.copyOfRange(i, bytes.size)
            decodeToUtf16WithBoundary(encoding, head, tail, expect)
        }
    }

    fun decodeToUtf16WithBoundary(
        encoding: Encoding,
        head: ByteArray,
        tail: ByteArray,
        expect: CharArray,
    ) {
        val decoder = encoding.newDecoder()
        val dest = CharArray(decoder.maxUtf16BufferLength(head.size + tail.size)!!)
        var totalRead = 0
        var totalWritten = 0

        val res1 = decoder.decodeToUtf16(head, dest, last = false)
        assertEq(CoderResult.InputEmpty, res1.result)
        totalRead += res1.read
        totalWritten += res1.written

        val tailDest = CharArray(dest.size - totalWritten)
        val res2 = decoder.decodeToUtf16(tail, tailDest, last = true)
        assertEq(CoderResult.InputEmpty, res2.result)
        tailDest.copyInto(dest, destinationOffset = totalWritten, startIndex = 0, endIndex = res2.written)
        totalRead += res2.read
        totalWritten += res2.written

        assertEq(head.size + tail.size, totalRead)
        assertEq(expect.size, totalWritten)
        assertEq(expect.concatToString(), dest.concatToString(0, totalWritten))
    }

    fun decodeToUtf8(encoding: Encoding, bytes: ByteArray, expect: String) {
        decodeToUtf8Impl(encoding, bytes, expect, 0)
    }

    fun decodeToUtf8Impl(
        encoding: Encoding,
        bytes: ByteArray,
        expect: String,
        padding: Int,
    ) {
        for (i in padding..bytes.size) {
            val head = bytes.copyOfRange(0, i)
            val tail = bytes.copyOfRange(i, bytes.size)
            decodeToUtf8WithBoundary(encoding, head, tail, expect)
        }
    }

    fun decodeToUtf8WithBoundary(
        encoding: Encoding,
        head: ByteArray,
        tail: ByteArray,
        expect: String,
    ) {
        val decoder = encoding.newDecoder()
        val dest = ByteArray(decoder.maxUtf8BufferLength(head.size + tail.size)!!)
        var totalRead = 0
        var totalWritten = 0

        val res1 = decoder.decodeToUtf8(head, dest, last = false)
        assertEq(CoderResult.InputEmpty, res1.result)
        totalRead += res1.read
        totalWritten += res1.written

        val tailDest = ByteArray(dest.size - totalWritten)
        val res2 = decoder.decodeToUtf8(tail, tailDest, last = true)
        assertEq(CoderResult.InputEmpty, res2.result)
        tailDest.copyInto(dest, destinationOffset = totalWritten, startIndex = 0, endIndex = res2.written)
        totalRead += res2.read
        totalWritten += res2.written

        val expectedBytes = expect.encodeToByteArray()
        assertEq(head.size + tail.size, totalRead)
        assertEq(expectedBytes.size, totalWritten)
        assertEq(expect, dest.decodeToString(0, totalWritten))
    }

    fun decodeToString(encoding: Encoding, bytes: ByteArray, expect: String) {
        val (str, _, _) = encoding.decode(bytes)
        assertEq(expect, str)
    }

    fun encodeFromUtf8(encoding: Encoding, string: String, expect: ByteArray) {
        val encoder = encoding.newEncoder()
        val byteLength = string.encodeToByteArray().size
        val dest = ByteArray(10 * (byteLength + 1)) // 10 is replacement worst case.
        val result = encoder.encodeFromUtf8(string, dest, last = true)
        assertEq(CoderResult.InputEmpty, result.result)
        assertEq(byteLength, result.read)
        assertEq(expect.size, result.written)
        assertEq(expect.toList(), dest.copyOf(result.written).toList())
    }

    fun encodeFromUtf16(encoding: Encoding, string: CharArray, expect: ByteArray) {
        val encoder = encoding.newEncoder()
        val dest = ByteArray(10 * (string.size + 1)) // 10 is replacement worst case.
        val result = encoder.encodeFromUtf16(string, dest, last = true)
        assertEq(CoderResult.InputEmpty, result.result)
        assertEq(string.size, result.read)
        assertEq(expect.toList(), dest.copyOf(result.written).toList())
    }

    fun encodeToVec(encoding: Encoding, string: String, expect: ByteArray) {
        val (bytes, _, _) = encoding.encode(string)
        assertEq(expect.toList(), bytes.toList())
    }

    fun utf16FromUtf8(string: String): CharArray = string.toCharArray()
}
