import ComposeApp
import SwiftUI

// The pieces that make a feature screen explain itself (UX26-I): one plain line at the top that says what the feature is, a visible
// «Как это работает» in the «⋯» menu, and, for the two features whose first screen cannot carry the explanation, the intro the first time.

/// The words of the features (`FeaturesCopy`), the same as the catalog and Android.
extension Copy {
    var featureWords: FeaturesCopy { s7Features }
    /// The teaching empty state of «Мои заметки».
    var notesWords: NotesCopy { NotesCopyKt.notesCopy(language: language) }
}

/// The first line of a feature screen: what it is, from `FeaturesCopy.oneLine`. For a `ScrollView` screen.
struct FeatureLeadText: View {
    @Environment(Copy.self) private var copy
    let id: FeatureId

    var body: some View {
        Text(copy.featureWords.oneLine(id: id))
            .qhText({ $0.callout }, color: { $0.inkSecondary })
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal, QhSpacing.x1)
    }
}

/// The same line as the first row of a `List` / `Form`, with no card behind it.
struct FeatureLeadSection: View {
    @Environment(Copy.self) private var copy
    let id: FeatureId

    var body: some View {
        Section {
            Text(copy.featureWords.oneLine(id: id))
                .qhText({ $0.callout }, color: { $0.inkSecondary })
                .listRowBackground(Color.clear)
                .listRowInsets(EdgeInsets(top: 0, leading: QhSpacing.screen, bottom: 0, trailing: QhSpacing.screen))
        }
    }
}

/// The intro sheet of a feature: its steps, one button that closes it. Opened from «Как это работает» and, once, by [View.featureAutoIntro].
struct FeatureHowSheet: View {
    @Environment(Copy.self) private var copy
    @Environment(\.dismiss) private var dismiss
    let id: FeatureId
    let icon: String

    var body: some View {
        let f = copy.featureWords
        FeatureIntroSheet(icon: icon, title: f.title(id: id), oneLine: f.oneLine(id: id), steps: f.steps(id: id),
                          startLabel: f.gotIt) { dismiss() }
    }
}

private struct FeatureHowMenu: ViewModifier {
    @Environment(Copy.self) private var copy
    let id: FeatureId
    let icon: String
    @State private var open = false

    func body(content: Content) -> some View {
        content
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Menu {
                        Button { Track.tap("season_open"); open = true } label: { Label(copy.featureWords.howItWorks, systemImage: "questionmark.circle") }
                    } label: {
                        Image(systemName: "ellipsis.circle")
                    }
                    .accessibilityLabel(copy.featureWords.howItWorks)
                }
            }
            .sheet(isPresented: $open) { FeatureHowSheet(id: id, icon: icon) }
    }
}

private struct FeatureAutoIntro: ViewModifier {
    let id: FeatureId
    let icon: String

    func body(content: Content) -> some View {
        // The seen flag is `UiPrefs.featureIntrosSeen` (reset by «Показать подсказки снова»); the key is the id of the catalog.
        content.qhFeatureIntro(id: id.key) { FeatureHowSheet(id: id, icon: icon) }
    }
}

extension View {
    /// Puts «Как это работает» in the «⋯» menu of the navigation bar; it opens the intro sheet of [id] on demand.
    func featureHowItWorks(_ id: FeatureId, icon: String) -> some View {
        modifier(FeatureHowMenu(id: id, icon: icon))
    }

    /// Opens the intro of [id] by itself the first time the person opens the screen (only Taraweeh and the khatm by prayers use it).
    func featureAutoIntro(_ id: FeatureId, icon: String) -> some View {
        modifier(FeatureAutoIntro(id: id, icon: icon))
    }
}

/// The Ramadan windows the screens ask about (the shared calendar, the same dates the Lesson tab uses).
@MainActor
enum SeasonWindows {
    /// Shaaban, Ramadan and the three days of Eid: the days Taraweeh with me is offered.
    static func tarawihIsOpen() -> Bool {
        let seasons = IosUi.shared.seasonCalendar.seasonsOn(epochDay: Int32(LessonToday.epochDay), localTime: nil)
        return seasons.contains { $0 is SeasonRamadan || $0 is SeasonShaaban || $0 is SeasonEidFitr }
    }
}
