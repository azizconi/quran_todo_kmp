#if DEBUG
import ComposeApp
import Foundation
import SwiftUI

// DEBUG screenshots: `-qhDemoState memory|check|follow|echo|report` freezes a "live" picture for the store screenshots:
// no microphone, no audio, no timers. Read by the view models (`MemoryRecital`, `ReadAlong`, `VoiceCheck`), the lesson's listen step
// and the progress report sheet. Not compiled into a release build.
enum DemoState: String {
    case memory, check, follow, echo, report

    static let current: DemoState? = UserDefaults.standard.string(forKey: "qhDemoState").flatMap(DemoState.init(rawValue:))

    static func isOn(_ state: DemoState) -> Bool { current == state }

    /// The echo of the lesson's listen step: the reciter is on an ayah and it is the person's turn (the ring is part full).
    static let echoAudio = RecallAudioState(ayah: KotlinInt(int: 6), playing: true, paused: false, hasError: false, silenceSeconds: 5, silenceTotalSeconds: 8)
}

/// DEBUG screenshots: `-qhTranslationPicker YES` opens the sheet of translation editions over whatever is open (the second shot of
/// the "meaning" screen: many languages to choose from).
struct DebugTranslationPicker: ViewModifier {
    @State private var open = false

    func body(content: Content) -> some View {
        content
            .task {
                guard UserDefaults.standard.bool(forKey: "qhTranslationPicker") else { return }
                try? await Task.sleep(for: .seconds(5))
                open = true
            }
            .sheet(isPresented: $open) { TranslationEditionSheet() }
    }
}
#endif
