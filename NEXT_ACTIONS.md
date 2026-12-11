# Immediate Actions - High-Value Files

Based on AST analysis, here are the concrete next steps.

## Summary

- **Files Present:** 18/22 (81.8%)
- **Function parity:** 487/565 matched (target 737) — 86.2%
- **Class/type parity:** 58/58 matched (target 124) — 100.0%
- **Combined symbol parity:** 545/623 matched (target 861) — 87.5%
- **Average inline-code cosine:** 0.27 (function body across 18 matched files)
- **Average documentation cosine:** 0.23 (doc text across 18 matched files)
- **Cheat-zeroed Files:** 5
- **Critical Issues:** 17 files with <0.60 function similarity
- **Needs Review:** 0 files with 0.60-0.84 function similarity
- **Excellent:** 1 files with >=0.85 function similarity

## Priority 1: Fix Incomplete High-Dependency Files

No incomplete high-dependency files detected.

## Priority 2: Port Missing High-Value Files

Critical missing files (>10 dependencies):

No missing high-value files detected.

## Detailed Work Items

Every matched file is listed below with function and type symbol parity.

### 1. mem

- **Target:** `mem.Mem [ZERO]`
- **Similarity:** 0.00
- **Dependents:** 0
- **Priority Score:** 218210.0
- **Functions:** 60/81 matched (target 119)
- **Missing functions:** `convert_utf8_to_utf16_without_replacement`, `convert_utf16_to_utf8_partial`, `convert_utf16_to_utf8`, `convert_utf16_to_str_partial`, `convert_utf16_to_str`, `convert_latin1_to_utf16`, `convert_latin1_to_utf8_partial`, `convert_latin1_to_utf8`, `convert_latin1_to_str_partial`, `convert_latin1_to_str`, `convert_utf8_to_latin1_lossy`, `convert_utf16_to_latin1_lossy`, `decode_latin1`, `encode_latin1_lossy`, `utf16_valid_up_to`, `utf8_latin1_up_to`, `str_latin1_up_to`, `ensure_utf16_validity`, `copy_ascii_to_ascii`, `copy_ascii_to_basic_latin`, `copy_basic_latin_to_ascii`
- **Types:** 1/1 matched (target 4)
- **Missing types:** _none_
- **Tests:** 35/35 matched

### 2. data

- **Target:** `data.Data`
- **Similarity:** 0.38
- **Dependents:** 0
- **Priority Score:** 75506.2
- **Functions:** 47/54 matched (target 47)
- **Missing functions:** `gb2312_level1_hanzi_encode`, `jis0208_level1_kanji_shift_jis_encode`, `jis0208_level1_kanji_euc_jp_encode`, `jis0208_level1_kanji_iso_2022_jp_encode`, `big5_level1_hanzi_encode`, `big5_level1_hanzi_encode`, `big5_other_encode`
- **Types:** 1/1 matched
- **Missing types:** _none_

### 3. handles

- **Target:** `handles.Handles [ZERO]`
- **Similarity:** 0.00
- **Dependents:** 0
- **Priority Score:** 48410.0
- **Functions:** 153/156 matched (target 175)
- **Missing functions:** `simd_at`, `copy_bmp_to`, `copy_unaligned_basic_latin_to_ascii`
- **Types:** 28/28 matched (target 36)
- **Missing types:** _none_
- **Lint issues:** 10

### 4. iso_2022_jp

- **Target:** `iso2022jp.Iso2022Jp`
- **Similarity:** 0.34
- **Dependents:** 0
- **Priority Score:** 22906.6
- **Functions:** 23/25 matched (target 56)
- **Missing functions:** `is_kanji_mapped`, `encode_kanji`
- **Types:** 4/4 matched (target 14)
- **Missing types:** _none_
- **Tests:** 5/5 matched

### 5. euc_kr

- **Target:** `euckr.EucKr`
- **Similarity:** 0.34
- **Dependents:** 0
- **Priority Score:** 22306.6
- **Functions:** 19/21 matched (target 29)
- **Missing functions:** `ksx1001_encode_hangul`, `ksx1001_encode_hanja`
- **Types:** 2/2 matched (target 4)
- **Missing types:** _none_
- **Tests:** 3/3 matched
- **Lint issues:** 2

### 6. gb18030

- **Target:** `gb18030.Gb18030 [ZERO]`
- **Similarity:** 0.00
- **Dependents:** 0
- **Priority Score:** 12610.0
- **Functions:** 22/23 matched (target 33)
- **Missing functions:** `encode_hanzi`
- **Types:** 3/3 matched (target 9)
- **Missing types:** _none_
- **Tests:** 4/4 matched
- **Lint issues:** 2

### 7. euc_jp

- **Target:** `eucjp.EucJp`
- **Similarity:** 0.37
- **Dependents:** 0
- **Priority Score:** 12306.3
- **Functions:** 19/20 matched (target 30)
- **Missing functions:** `encode_kanji`
- **Types:** 3/3 matched (target 10)
- **Missing types:** _none_
- **Tests:** 2/2 matched
- **Lint issues:** 2

### 8. shift_jis

- **Target:** `shiftjis.ShiftJis`
- **Similarity:** 0.32
- **Dependents:** 0
- **Priority Score:** 12006.8
- **Functions:** 17/18 matched (target 26)
- **Missing functions:** `encode_kanji`
- **Types:** 2/2 matched (target 4)
- **Missing types:** _none_
- **Tests:** 3/3 matched
- **Lint issues:** 2

### 9. x_user_defined

- **Target:** `xuserdefined.XUserDefined`
- **Similarity:** 0.33
- **Dependents:** 0
- **Priority Score:** 11606.7
- **Functions:** 13/14 matched (target 21)
- **Missing functions:** `decode_to_utf16_raw`
- **Types:** 2/2 matched (target 4)
- **Missing types:** _none_
- **Tests:** 3/3 matched
- **Lint issues:** 1

### 10. utf_8

- **Target:** `utf8.Utf8 [ZERO]`
- **Similarity:** 0.00
- **Dependents:** 0
- **Priority Score:** 3210.0
- **Functions:** 29/29 matched (target 47)
- **Missing functions:** _none_
- **Types:** 3/3 matched (target 5)
- **Missing types:** _none_
- **Tests:** 8/8 matched
- **Lint issues:** 2

### 11. single_byte

- **Target:** `singlebyte.SingleByte [ZERO]`
- **Similarity:** 0.00
- **Dependents:** 0
- **Priority Score:** 2410.0
- **Functions:** 22/22 matched (target 33)
- **Missing functions:** _none_
- **Types:** 2/2 matched (target 4)
- **Missing types:** _none_
- **Tests:** 8/8 matched
- **Lint issues:** 4

### 12. utf_16

- **Target:** `utf16.Utf16`
- **Similarity:** 0.34
- **Dependents:** 0
- **Priority Score:** 2206.6
- **Functions:** 21/21 matched (target 39)
- **Missing functions:** _none_
- **Types:** 1/1 matched (target 3)
- **Missing types:** _none_
- **Tests:** 12/12 matched

### 13. big5

- **Target:** `big5.Big5`
- **Similarity:** 0.36
- **Dependents:** 0
- **Priority Score:** 1806.4
- **Functions:** 16/16 matched (target 25)
- **Missing functions:** _none_
- **Types:** 2/2 matched (target 4)
- **Missing types:** _none_
- **Tests:** 2/2 matched
- **Lint issues:** 2

### 14. variant

- **Target:** `variant.Variant`
- **Similarity:** 0.34
- **Dependents:** 0
- **Priority Score:** 1706.6
- **Functions:** 14/14 matched
- **Missing functions:** _none_
- **Types:** 3/3 matched (target 17)
- **Missing types:** _none_

### 15. replacement

- **Target:** `replacement.Replacement`
- **Similarity:** 0.37
- **Dependents:** 0
- **Priority Score:** 1106.3
- **Functions:** 10/10 matched (target 15)
- **Missing functions:** _none_
- **Types:** 1/1 matched (target 3)
- **Missing types:** _none_
- **Tests:** 2/2 matched
- **Lint issues:** 2

### 16. ascii

- **Target:** `ascii.Ascii`
- **Similarity:** 0.31
- **Dependents:** 0
- **Priority Score:** 206.9
- **Functions:** 2/2 matched (target 28)
- **Missing functions:** _none_
- **Types:** 0/0 matched (target 2)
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
| `macros` | `encodingrs.Macros` | `macros` |
| `gb18030_2022` | `gb180302022.Gb180302022` | `gb18030_2022` |

### Missing

| Source | Expected target | Deps | Source path | Expected path |
|--------|-----------------|------|-------------|---------------|
| `lib` | `Lib` | 0 | `lib.rs` | `Lib.kt` |

