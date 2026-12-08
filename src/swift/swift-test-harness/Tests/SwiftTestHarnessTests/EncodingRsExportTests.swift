import Testing
import EncodingRs
import KotlinStdlib

@Suite
struct EncodingRsExportTests {
    @Test
    func gb180302022OverrideTableMatchesCommonTest() {
        #expect(gb180302022OverrideCount() == 18)
        #expect(gb180302022OverridePuaAt(index: 0) == 0xE78D)
        #expect(gb180302022OverrideByteAt(index: 0, byteIndex: 0) == 0xA6)
        #expect(gb180302022OverrideByteAt(index: 0, byteIndex: 1) == 0xD9)
        #expect(gb180302022OverridePuaAt(index: 17) == 0xE864)
        #expect(gb180302022OverrideByteAt(index: 17, byteIndex: 0) == 0xFE)
        #expect(gb180302022OverrideByteAt(index: 17, byteIndex: 1) == 0xA0)
    }

    @Test
    func initStaticsAndInboundCallerConstantsMatch() {
        #expect(UTF_8_INIT == UTF_8)
        #expect(IBM866_INIT == IBM866)
        #expect(WINDOWS_1252_INIT == WINDOWS_1252)
        #expect(SHIFT_JIS_INIT == SHIFT_JIS)
        #expect(ISO_2022_JP_INIT == ISO_2022_JP)
        #expect(ISO_2022_JP.isPotentiallyBorrowable())
        #expect(!ISO_2022_JP.isAsciiCompatible())
        #expect(UTF_8.serialize() == "UTF-8")
    }

    @Test
    func streamingDecoderAndEncoderRoundTripShiftJis() {
        let encoder = SHIFT_JIS.newEncoder()
        let encodedBuf = kotlin.ByteArray(size: 16)
        let encodeOutcome = encoder.encodeFromUtf8(src: "日本語", dst: encodedBuf, last: true)
        #expect(encodeOutcome.result == CoderResult.InputEmpty)
        #expect(encodeOutcome.written == 6)
        #expect(!encodeOutcome.hadErrors)

        let trimmed = kotlin.ByteArray(size: encodeOutcome.written)
        for idx in 0..<encodeOutcome.written {
            trimmed._set(index: idx, value: encodedBuf._get(index: idx))
        }

        let decoder = SHIFT_JIS.newDecoderWithoutBomHandling()
        let decodedBuf = kotlin.ByteArray(size: 16)
        let decodeOutcome = decoder.decodeToUtf8(src: trimmed, dst: decodedBuf, last: true)
        #expect(decodeOutcome.result == CoderResult.InputEmpty)
        #expect(decodeOutcome.read == 6)
        #expect(decodeOutcome.written == 9)
        #expect(!decodeOutcome.hadErrors)
        #expect(SHIFT_JIS.decodeWithoutBomHandlingAndWithoutReplacement(bytes: trimmed) == "日本語")
    }
}
