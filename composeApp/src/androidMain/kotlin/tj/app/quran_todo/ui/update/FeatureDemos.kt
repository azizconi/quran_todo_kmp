package tj.app.quran_todo.ui.update

import tj.app.quran_todo.ui.features.FeatureDemo

// -- Feature demos (banner intros, 2026-12-03) ----------------------------------------------------------------------------
//
// The looping picture on top of a feature intro ([FeatureDemo]): the same kit and rules as the update demos (`Demos.kt`), no words
// inside, real Arabic only, a finger dot for the taps. The twins are `FeatureDemos.swift`: the same numbers on both platforms.
// The scenes live in `FeatureDemoScenesA.kt` (tarawih … reciters) and `FeatureDemoScenesB.kt` (tajweed … quiz).

internal fun sceneOf(demo: FeatureDemo): Pen.() -> Unit = when (demo) {
    FeatureDemo.TARAWIH -> Pen::featureTarawih
    FeatureDemo.MEMORY_MODE -> Pen::featureMemoryMode
    FeatureDemo.LESSON -> Pen::featureLesson
    FeatureDemo.PLAN -> Pen::featurePlan
    FeatureDemo.FOLLOW -> Pen::featureFollow
    FeatureDemo.RECITERS -> Pen::featureReciters
    FeatureDemo.TAJWEED -> Pen::featureTajweed
    FeatureDemo.TAFSIR -> Pen::featureTafsir
    FeatureDemo.REPORT -> Pen::featureReport
    FeatureDemo.WALLPAPER -> Pen::featureWallpaper
    FeatureDemo.MEANINGS -> Pen::featureMeanings
    FeatureDemo.QUIZ -> Pen::featureQuiz
}
