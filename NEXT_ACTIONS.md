# Immediate Actions - High-Value Files

Based on AST analysis, here are the concrete next steps.

## Summary

- **Files Present:** 21/22 (95.5%)
- **Function parity:** 379/565 matched (target 421) — 67.1%
- **Class/type parity:** 58/58 matched (target 95) — 100.0%
- **Combined symbol parity:** 437/623 matched (target 516) — 70.1%
- **Average inline-code cosine:** 0.22 (function body across 21 matched files)
- **Average documentation cosine:** 0.10 (doc text across 21 matched files)
- **Cheat-zeroed Files:** 1
- **Critical Issues:** 19 files with <0.60 function similarity
- **Needs Review:** 0 files with 0.60-0.84 function similarity
- **Excellent:** 2 files with >=0.85 function similarity

## Priority 1: Fix Incomplete High-Dependency Files

No incomplete high-dependency files detected.

## Priority 2: Port Missing High-Value Files

Critical missing files (>10 dependencies):

No missing high-value files detected.

## Detailed Work Items

Every matched file is listed below with function and type symbol parity.

### 1. mem

- **Target:** `Mem`
- **Similarity:** 0.08
- **Dependents:** 0
- **Priority Score:** 438209.2
- **Functions:** 38/81 matched (target 40)
- **Missing functions:** `test_is_ascii_success`, `test_is_ascii_fail`, `test_is_basic_latin_success`, `test_is_basic_latin_fail`, `test_is_utf16_latin1_success`, `test_is_utf16_latin1_fail`, `test_is_str_latin1_success`, `test_is_str_latin1_fail`, `test_is_utf8_latin1_success`, `test_is_utf8_latin1_fail`, `test_is_utf8_latin1_invalid`, `test_convert_utf8_to_utf16`, `test_convert_str_to_utf16`, `test_convert_utf16_to_utf8_partial`, `test_convert_utf16_to_utf8`, `test_convert_latin1_to_utf16`, `test_convert_latin1_to_utf8_partial`, `test_convert_latin1_to_utf8`, `test_convert_utf8_to_latin1_lossy`, `test_convert_utf8_to_latin1_lossy_panics`, `test_convert_utf16_to_latin1_lossy`, `test_convert_utf16_to_latin1_lossy_panics`, `test_utf16_valid_up_to`, `test_ensure_utf16_validity`, `test_is_char_bidi`, `test_is_utf16_code_unit_bidi`, `test_is_str_bidi`, `test_is_utf8_bidi`, `test_is_utf16_bidi`, `test_check_str_for_latin1_and_bidi`, `test_check_utf8_for_latin1_and_bidi`, `test_check_utf16_for_latin1_and_bidi`, `reference_is_char_bidi`, `reference_is_utf16_code_unit_bidi`, `test_is_char_bidi_thoroughly`, `test_is_utf16_code_unit_bidi_thoroughly`, `test_is_str_bidi_thoroughly`, `test_is_utf8_bidi_thoroughly`, `test_is_utf16_bidi_thoroughly`, `test_is_utf8_bidi_edge_cases`, `test_decode_latin1`, `test_encode_latin1_lossy`, `test_convert_utf8_to_utf16_without_replacement`
- **Types:** 1/1 matched (target 2)
- **Missing types:** _none_
- **Tests:** 0/35 matched

### 2. handles

- **Target:** `Handles`
- **Similarity:** 0.27
- **Dependents:** 0
- **Priority Score:** 258407.3
- **Functions:** 132/156 matched (target 132)
- **Missing functions:** `len`, `copy_bmp_to`, `copy_unaligned_basic_latin_to_ascii`, `new`, `new`, `new`, `new`, `new`, `new`, `new`, `new`, `new`, `copy_utf16_from`, `new`, `new`, `new`, `new`, `new`, `new`, `new`, `new`, `new`, `new`, `new`
- **Types:** 28/28 matched (target 36)
- **Missing types:** _none_

### 3. utf_16

- **Target:** `Utf16`
- **Similarity:** 0.06
- **Dependents:** 0
- **Priority Score:** 162209.4
- **Functions:** 5/21 matched (target 7)
- **Missing functions:** `decode_utf_16le`, `decode_utf_16be`, `encode_utf_16le`, `encode_utf_16be`, `test_utf_16_decode`, `test_utf_16_encode`, `test_utf_16be_decode_one_by_one`, `test_utf_16le_decode_one_by_one`, `test_utf_16be_decode_three_at_a_time`, `test_utf_16le_decode_three_at_a_time`, `test_utf_16le_decode_bom_prefixed_split_byte_pair`, `test_utf_16be_decode_bom_prefixed_split_byte_pair`, `test_utf_16le_decode_bom_prefix`, `test_utf_16be_decode_bom_prefix`, `test_utf_16le_decode_near_end`, `test_utf_16be_decode_near_end`
- **Types:** 1/1 matched
- **Missing types:** _none_
- **Tests:** 0/12 matched

### 4. utf_8

- **Target:** `Utf8`
- **Similarity:** 0.10
- **Dependents:** 0
- **Priority Score:** 133209.0
- **Functions:** 16/29 matched (target 19)
- **Missing functions:** `decode_utf8_to_utf8`, `decode_valid_utf8`, `encode_utf8_from_utf16`, `encode_utf8_from_utf8`, `encode_utf8_from_utf16_with_output_limit`, `test_utf8_decode`, `test_utf8_encode`, `test_encode_utf8_from_utf16_with_output_limit`, `test_utf8_max_length_from_utf16`, `test_decode_bom_prefixed_split_byte_triple`, `test_decode_bom_prefixed_split_byte_pair`, `test_decode_bom_prefix`, `test_tail`
- **Types:** 3/3 matched (target 4)
- **Missing types:** _none_
- **Tests:** 0/8 matched

### 5. iso_2022_jp

- **Target:** `Iso2022Jp`
- **Similarity:** 0.14
- **Dependents:** 0
- **Priority Score:** 112908.6
- **Functions:** 14/25 matched (target 16)
- **Missing functions:** `is_kanji_mapped`, `encode_kanji`, `decode_iso_2022_jp`, `encode_iso_2022_jp`, `test_iso_2022_jp_decode`, `test_iso_2022_jp_encode`, `test_iso_2022_jp_decode_all`, `test_iso_2022_jp_encode_all`, `test_iso_2022_jp_half_width_katakana_length`, `test_iso_2022_jp_length_after_escape`, `test_iso_2022_jp_encode_from_two_low_surrogates`
- **Types:** 4/4 matched
- **Missing types:** _none_
- **Tests:** 0/5 matched

### 6. gb18030

- **Target:** `Gb18030`
- **Similarity:** 0.09
- **Dependents:** 0
- **Priority Score:** 102609.0
- **Functions:** 13/23 matched (target 16)
- **Missing functions:** `encode_hanzi`, `decode_gb18030`, `encode_gb18030`, `encode_gbk`, `test_gb18030_decode`, `test_gb18030_encode`, `test_gbk_encode`, `test_gb18030_decode_all`, `test_gb18030_encode_all`, `test_gb18030_encode_from_utf16_max_length`
- **Types:** 3/3 matched (target 7)
- **Missing types:** _none_
- **Tests:** 0/4 matched

### 7. single_byte

- **Target:** `SingleByte`
- **Similarity:** 0.08
- **Dependents:** 0
- **Priority Score:** 102409.2
- **Functions:** 12/22 matched (target 15)
- **Missing functions:** `test_windows_1255_ca`, `test_ascii_punctuation`, `test_decode_malformed`, `test_encode_unmappables`, `test_encode_unpaired_surrogates`, `decode_single_byte`, `encode_single_byte`, `test_single_byte_from_two_low_surrogates`, `test_single_byte_decode`, `test_single_byte_encode`
- **Types:** 2/2 matched
- **Missing types:** _none_
- **Tests:** 0/8 matched

### 8. euc_kr

- **Target:** `EucKr`
- **Similarity:** 0.14
- **Dependents:** 0
- **Priority Score:** 92308.6
- **Functions:** 12/21 matched (target 14)
- **Missing functions:** `ksx1001_encode_hangul`, `ksx1001_encode_hanja`, `decode_euc_kr`, `encode_euc_kr`, `test_euc_kr_decode`, `test_euc_kr_encode`, `test_euc_kr_decode_all`, `test_euc_kr_encode_all`, `test_euc_kr_encode_from_two_low_surrogates`
- **Types:** 2/2 matched
- **Missing types:** _none_
- **Tests:** 0/3 matched

### 9. simd_funcs

- **Target:** `SimdFuncs`
- **Similarity:** 0.02
- **Dependents:** 0
- **Priority Score:** 92209.8
- **Functions:** 13/22 matched (target 19)
- **Missing functions:** `test_unpack`, `test_simd_is_basic_latin_success`, `test_simd_is_basic_latin_c0`, `test_simd_is_basic_latin_0fff`, `test_simd_is_basic_latin_ffff`, `test_simd_is_ascii_success`, `test_simd_is_ascii_failure`, `test_check_ascii`, `test_alu`
- **Types:** 0/0 matched (target 1)
- **Missing types:** _none_
- **Tests:** 0/9 matched

### 10. euc_jp

- **Target:** `EucJp`
- **Similarity:** 0.10
- **Dependents:** 0
- **Priority Score:** 82309.0
- **Functions:** 12/20 matched (target 14)
- **Missing functions:** `encode_kanji`, `decode_euc_jp`, `encode_euc_jp`, `test_euc_jp_decode`, `test_euc_jp_encode`, `test_jis0208_decode_all`, `test_jis0208_encode_all`, `test_jis0212_decode_all`
- **Types:** 3/3 matched (target 8)
- **Missing types:** _none_
- **Tests:** 0/2 matched

### 11. shift_jis

- **Target:** `ShiftJis`
- **Similarity:** 0.12
- **Dependents:** 0
- **Priority Score:** 82008.8
- **Functions:** 10/18 matched (target 12)
- **Missing functions:** `encode_kanji`, `decode_shift_jis`, `encode_shift_jis`, `test_shift_jis_decode`, `test_shift_jis_encode`, `test_shift_jis_decode_all`, `test_shift_jis_encode_all`, `test_shift_jis_half_width_katakana_length`
- **Types:** 2/2 matched
- **Missing types:** _none_
- **Tests:** 0/3 matched

### 12. data

- **Target:** `Data`
- **Similarity:** 0.30
- **Dependents:** 0
- **Priority Score:** 75507.0
- **Functions:** 47/54 matched (target 50)
- **Missing functions:** `gb2312_level1_hanzi_encode`, `jis0208_level1_kanji_shift_jis_encode`, `jis0208_level1_kanji_euc_jp_encode`, `jis0208_level1_kanji_iso_2022_jp_encode`, `big5_level1_hanzi_encode`, `big5_level1_hanzi_encode`, `big5_other_encode`
- **Types:** 1/1 matched (target 2)
- **Missing types:** _none_

### 13. big5

- **Target:** `Big5`
- **Similarity:** 0.08
- **Dependents:** 0
- **Priority Score:** 71809.2
- **Functions:** 9/16 matched (target 11)
- **Missing functions:** `decode_big5`, `encode_big5`, `test_big5_decode`, `test_big5_encode`, `test_big5_decode_all`, `test_big5_encode_all`, `test_big5_encode_from_two_low_surrogates`
- **Types:** 2/2 matched
- **Missing types:** _none_
- **Tests:** 0/2 matched

### 14. x_user_defined

- **Target:** `XUserDefined`
- **Similarity:** 0.09
- **Dependents:** 0
- **Priority Score:** 61609.1
- **Functions:** 8/14 matched (target 10)
- **Missing functions:** `decode_to_utf16_raw`, `decode_x_user_defined`, `encode_x_user_defined`, `test_x_user_defined_decode`, `test_x_user_defined_encode`, `test_x_user_defined_from_two_low_surrogates`
- **Types:** 2/2 matched
- **Missing types:** _none_
- **Tests:** 0/3 matched

### 15. replacement

- **Target:** `Replacement`
- **Similarity:** 0.16
- **Dependents:** 0
- **Priority Score:** 41108.4
- **Functions:** 6/10 matched (target 6)
- **Missing functions:** `decode_replacement`, `encode_replacement`, `test_replacement_decode`, `test_replacement_encode`
- **Types:** 1/1 matched
- **Missing types:** _none_
- **Tests:** 0/2 matched

### 16. test_labels_names

- **Target:** `TestLabelsNames [ZERO]`
- **Similarity:** 0.00
- **Dependents:** 0
- **Priority Score:** 10110.0
- **Functions:** 0/1 matched (target 0)
- **Missing functions:** `test_all_labels`
- **Types:** 0/0 matched (target 1)
- **Missing types:** _none_
- **Tests:** 0/1 matched

### 17. variant

- **Target:** `Variant`
- **Similarity:** 0.17
- **Dependents:** 0
- **Priority Score:** 1708.3
- **Functions:** 14/14 matched (target 15)
- **Missing functions:** _none_
- **Types:** 3/3 matched (target 16)
- **Missing types:** _none_

### 18. testing

- **Target:** `Testing`
- **Similarity:** 0.40
- **Dependents:** 0
- **Priority Score:** 1606.0
- **Functions:** 16/16 matched (target 17)
- **Missing functions:** _none_
- **Types:** 0/0 matched (target 1)
- **Missing types:** _none_

### 19. ascii

- **Target:** `Ascii`
- **Similarity:** 0.31
- **Dependents:** 0
- **Priority Score:** 206.9
- **Functions:** 2/2 matched (target 8)
- **Missing functions:** _none_
- **Types:** 0/0 matched (target 1)
- **Missing types:** _none_

## Success Criteria

For each file to be considered "complete":
- **Similarity ≥ 0.85** (Excellent threshold)
- All public APIs ported
- All tests ported
- Documentation ported
- port-lint header present

## Reexport / Wiring Modules

These files match `reexport_modules` patterns in `.ast_distance_config.json`. They are filtered out of
normal priority and missing-file ladders because they are wiring
modules, not direct logic ports. Consult them for call-site routing;
do not treat them as the next implementation target by default.

### Matched

| Source | Target | Path |
|--------|--------|------|
| `macros` | `Macros` | `macros` |
| `gb18030_2022` | `Gb180302022` | `gb18030_2022` |

### Missing

| Source | Expected target | Deps | Source path | Expected path |
|--------|-----------------|------|-------------|---------------|
| `lib` | `Lib` | 0 | `lib.rs` | `Lib.kt` |

