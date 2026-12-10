L = lambda a, b, c: {"MIN_LETTERS": a, "MIN_LETTERS_LOW": b, "MIN_LETTERS_NEAR": c}
ORIG = dict(L(18, 16, 15), KEEP_COVER_LOW=0.6, MEMBER_MIN_EXACT=4, TWO_MAX_DF=0)
B = dict(KEEP_COVER_LOW=0.0, TWO_MAX_DF=0, MEMBER_MIN_EXACT=3)
DF2 = {2: 6, 3: 10, 4: 16, 5: 20}
ROWS = [
 ("R0 prototype params (letters 18/16/15, cover .6)", ORIG),
 ("R1 R0 + family member min 3 words", dict(ORIG, MEMBER_MIN_EXACT=3)),
 ("R2 R1 + cover rule off", dict(ORIG, MEMBER_MIN_EXACT=3, KEEP_COVER_LOW=0.0)),
 ("R3 letters 15/13/12", dict(B, **L(15, 13, 12))),
 ("R4 letters 12/11/11", dict(B, **L(12, 11, 11))),
 ("R5 letters 10/10/10", dict(B, **L(10, 10, 10))),
 ("R6 R5 + formula df 3:10 4:16 5:20", dict(B, FORMULA_DF=DF2, **L(10, 10, 10))),
 ("R7 R5 + seeds bigram df<=10, letters>=6", dict(B, BI_MAX_DF=10, BI_MIN_LETTERS=6, **L(10, 10, 10))),
 ("R8 R5 + two-word rare (df<=2), member min 2", dict(B, TWO_MAX_DF=2, MEMBER_MIN_EXACT=2, **L(10, 10, 10))),
 ("R9 FINAL = R5 + two-word rare (df<=3), member min 2", {}),
 ("R10 FINAL, two-word df<=6", dict(TWO_MAX_DF=6)),
 ("R11 FINAL, soft key without ب/ل prefixes", dict(SOFT_PREP=False)),
 ("R12 FINAL, keep exact >=3 (no 4-word rule)", dict(KEEP_EXACT=3)),
 ("R13 FINAL, letters 14/14/14", L(14, 14, 14)),
 ("R14 FINAL, formula df 3:10 4:16 5:20", dict(FORMULA_DF=DF2)),
]
