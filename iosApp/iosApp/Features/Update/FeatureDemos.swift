import ComposeApp
import SwiftUI

// MARK: - Feature demos (banner intros, 2026-12-03)
//
// The looping picture on top of a feature intro (`FeatureDemo` in commonMain): the same kit and rules as the update demos (`Demos.swift`),
// no words inside, real Arabic only, a finger dot for the taps. The twins are `FeatureDemos.kt`: the same numbers on both platforms.
// The scenes live in `FeatureDemoScenesA.swift` (tarawih … reciters) and `FeatureDemoScenesB.swift` (tajweed … quiz).

extension Pen {
    static func scene(for demo: FeatureDemo) -> (Pen) -> Void {
        switch demo {
        case .tarawih: return { $0.featureTarawih() }
        case .memoryMode: return { $0.featureMemoryMode() }
        case .lesson: return { $0.featureLesson() }
        case .plan: return { $0.featurePlan() }
        case .follow: return { $0.featureFollow() }
        case .reciters: return { $0.featureReciters() }
        case .tajweed: return { $0.featureTajweed() }
        case .tafsir: return { $0.featureTafsir() }
        case .report: return { $0.featureReport() }
        case .wallpaper: return { $0.featureWallpaper() }
        case .meanings: return { $0.featureMeanings() }
        case .quiz: return { $0.featureQuiz() }
        default: return { _ in }
        }
    }
}
