package tj.app.quran_todo.common.similar

import tj.app.quran_todo.common.mushaf.AyahKey

/** Real texts of the bundled Quran (`quran-uthmani.tsv`) for the tests of similar ayahs, as the screens draw them. */
object SimilarFixtures {
    const val AL_BAQARA_35 = "وَقُلْنَا يَٰٓـَٔادَمُ ٱسْكُنْ أَنتَ وَزَوْجُكَ ٱلْجَنَّةَ وَكُلَا مِنْهَا رَغَدًا حَيْثُ شِئْتُمَا وَلَا تَقْرَبَا هَٰذِهِ ٱلشَّجَرَةَ فَتَكُونَا مِنَ ٱلظَّٰلِمِينَ"
    const val AL_ARAF_19 = "وَيَٰٓـَٔادَمُ ٱسْكُنْ أَنتَ وَزَوْجُكَ ٱلْجَنَّةَ فَكُلَا مِنْ حَيْثُ شِئْتُمَا وَلَا تَقْرَبَا هَٰذِهِ ٱلشَّجَرَةَ فَتَكُونَا مِنَ ٱلظَّٰلِمِينَ"
    const val AL_BAQARA_58 = "وَإِذْ قُلْنَا ٱدْخُلُوا۟ هَٰذِهِ ٱلْقَرْيَةَ فَكُلُوا۟ مِنْهَا حَيْثُ شِئْتُمْ رَغَدًۭا وَٱدْخُلُوا۟ ٱلْبَابَ سُجَّدًۭا وَقُولُوا۟ حِطَّةٌۭ نَّغْفِرْ لَكُمْ خَطَٰيَٰكُمْ ۚ وَسَنَزِيدُ ٱلْمُحْسِنِينَ"
    const val AL_ARAF_161 = "وَإِذْ قِيلَ لَهُمُ ٱسْكُنُوا۟ هَٰذِهِ ٱلْقَرْيَةَ وَكُلُوا۟ مِنْهَا حَيْثُ شِئْتُمْ وَقُولُوا۟ حِطَّةٌۭ وَٱدْخُلُوا۟ ٱلْبَابَ سُجَّدًۭا نَّغْفِرْ لَكُمْ خَطِيٓـَٰٔتِكُمْ ۚ سَنَزِيدُ ٱلْمُحْسِنِينَ"
    const val AR_RAHMAN_13 = "فَبِأَىِّ ءَالَآءِ رَبِّكُمَا تُكَذِّبَانِ"

    val BAQARA_35 = AyahKey(2, 35)
    val ARAF_19 = AyahKey(7, 19)
    val BAQARA_58 = AyahKey(2, 58)
    val ARAF_161 = AyahKey(7, 161)

    /**
     * A small index in the format of the file (v2): three NEAR families (2:35 / 7:19 at 81, 2:35 / 2:58 at 20, 2:58 / 7:161 at 70), one refrain,
     * a variant rule, a comment, a damaged line of each kind. The consensus words are not the real ones: only the tests of the pairs use it.
     */
    const val INDEX = """# comment
V	2
F	1	N	81	2	1	-	a b c
M	1	2:35	0	3	=
M	1	7:19	0	3	S1=1,#1
F	2	N	20	2	1	-	a b c
M	2	2:35	0	3	=
M	2	2:58	0	3	=
F	3	N	70	2	1	-	a b c
M	3	2:58	0	3	=
M	3	7:161	0	3	=
F	4	R	30	3	1	-	a b c
M	4	55:13	0	3	=
M	4	55:16	0	3	=
M	4	55:18	0	3	=
G	1	a b
V	1	1	a b	2:35,7:19
V	1	0	a b [no c]	2:58
F	bad	line
F	5	N	50	2	1	-	a b c
M	5	3:4	not-a-number	3	=
M	5	3:4	0	3	broken-op
M	5	99	0	3	=
M	6	3:4	0	3	=
"""

    /** Texts by key, for the tests of the pairs. */
    val texts: Map<AyahKey, String> = mapOf(
        BAQARA_35 to AL_BAQARA_35,
        ARAF_19 to AL_ARAF_19,
        BAQARA_58 to AL_BAQARA_58,
        ARAF_161 to AL_ARAF_161,
    )
}
