import ActivityKit
import AppIntents
import SwiftUI
import WidgetKit

/// The Live Activity of listening (phase 5): the lock screen banner and the Dynamic Island. Surah, ayah, play/pause (an App Intent that
/// runs in the app) and «Открыть» (a link to the reader at the ayah that sounds). No stars, no ornaments: type and two buttons.
struct ListeningLiveActivity: Widget {
    var body: some WidgetConfiguration {
        ActivityConfiguration(for: ListeningAttributes.self) { context in
            LockScreenView(attributes: context.attributes, state: context.state)
                .activityBackgroundTint(Color(.systemBackground).opacity(0.92))
                .widgetURL(readerURL(context.state))
        } dynamicIsland: { context in
            DynamicIsland {
                DynamicIslandExpandedRegion(.leading) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(context.state.surahName).font(.headline).lineLimit(1)
                        Text("\(context.attributes.ayahWord) \(context.state.ayah)").font(.subheadline).foregroundStyle(.secondary)
                    }
                }
                DynamicIslandExpandedRegion(.trailing) {
                    PlayPauseButton(attributes: context.attributes, state: context.state)
                }
                DynamicIslandExpandedRegion(.bottom) {
                    Link(context.attributes.openLabel, destination: readerURL(context.state))
                        .font(.subheadline.weight(.semibold))
                }
            } compactLeading: {
                Image(systemName: context.state.isPlaying ? "waveform" : "pause.fill")
                    .accessibilityHidden(true)
            } compactTrailing: {
                Text("\(context.state.ayah)").monospacedDigit()
                    .accessibilityLabel("\(context.attributes.ayahWord) \(context.state.ayah)")
            } minimal: {
                Image(systemName: context.state.isPlaying ? "waveform" : "pause.fill")
                    .accessibilityLabel(context.state.surahName)
            }
            .widgetURL(readerURL(context.state))
        }
    }
}

private func readerURL(_ state: ListeningAttributes.ContentState) -> URL {
    URL(string: "quranhifz://reader/\(state.surah)/\(state.ayah)?w=listening") ?? URL(string: "quranhifz://")!
}

private struct LockScreenView: View {
    let attributes: ListeningAttributes
    let state: ListeningAttributes.ContentState
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        let texts = VStack(alignment: .leading, spacing: 2) {
            Text(state.surahName).font(.headline).lineLimit(typeSize.isAccessibilitySize ? 3 : 1)
            Text("\(attributes.ayahWord) \(state.ayah)").font(.subheadline).foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .combine)
        let open = Link(attributes.openLabel, destination: readerURL(state)).font(.subheadline.weight(.semibold))
        if typeSize.isAccessibilitySize {
            VStack(alignment: .leading, spacing: 12) {
                texts
                HStack { PlayPauseButton(attributes: attributes, state: state); Spacer(); open }
            }
            .padding(16)
        } else {
            HStack(spacing: 12) {
                texts
                open
                PlayPauseButton(attributes: attributes, state: state)
            }
            .padding(16)
        }
    }
}

private struct PlayPauseButton: View {
    let attributes: ListeningAttributes
    let state: ListeningAttributes.ContentState

    var body: some View {
        Button(intent: ToggleListeningIntent()) {
            Image(systemName: state.isPlaying ? "pause.fill" : "play.fill")
                .font(.title3.weight(.bold))
                .frame(width: 44, height: 44)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(state.isPlaying ? attributes.pauseLabel : attributes.playLabel)
    }
}
