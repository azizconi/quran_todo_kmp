import ComposeApp
import SwiftUI

extension MushafContent {
    /// The bar of the pages (UX26-F): the title opens "Go to" (with its chevron), «Следить» and «Текст» are icon + word, the rest is in
    /// «⋯» with words. At accessibility text sizes the two words fold into the menu too.
    @ToolbarContentBuilder func toolbar(page: Int, arr: MushafArrangement) -> some ToolbarContent {
        ToolbarItem(placement: .principal) {
            let first = MushafPages.shared.firstAyahOf(page: Int32(page))
            Button { Track.tap("mushaf_goto_sheet"); gotoSheet = true } label: {
                VStack(spacing: 0) {
                    HStack(spacing: 4) {
                        Text(model.name(Int(first.surah))).qhText({ $0.title2 }).lineLimit(1).minimumScaleFactor(0.85)
                        Image(systemName: "chevron.down").qhIcon(11, weight: .bold, relativeTo: .caption).foregroundStyle(qh.colors.inkSecondary)
                    }
                    placeLine(page: page)
                }
                .frame(minHeight: 44)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(model.name(Int(first.surah)))
            .accessibilityHint(copy.goTo.title)
        }
        // One item, so the three buttons sit side by side in one small capsule (separate items were spread across the bar).
        ToolbarItem(placement: .topBarTrailing) {
          HStack(spacing: 0) {
            let rv = copy.readerVoice
            if arr.mode != nil { modeMenu(arr) }
            if !typeSize.isAccessibilitySize {
                // The voice: «Следить за чтением» (the text stays) or «По памяти» (the ayahs are hidden and open as they are read).
                Menu {
                    followMenu(page: page, rv, suffix: "")
                    if memory.isOffered { memoryMenu(page: page, rv, suffix: "") }
                } label: {
                    // The icon alone: a hidden title still took room in the bar and pushed «Aa» and «⋯» apart.
                    Image(systemName: "mic").qhIcon(17, weight: .medium).foregroundStyle(qh.colors.primary).frame(width: 40, height: 44)
                }
                .accessibilityLabel(rv.follow)
            }
            Button { Track.tap("mushaf_appearance_sheet"); appearanceSheet = true } label: {
                Text(verbatim: "Aa").font(.custom("Manrope-Bold", size: 17)).foregroundStyle(qh.colors.ink)
                    .frame(width: 40, height: 44)
            }
            .accessibilityLabel(copy.reader.textSettings)
            Menu {
                Button { Track.tap("mushaf_listen"); QhHaptics.shared.perform(.tick); listen(page: page) } label: {
                    Label(model.anything.value.boolValue ? copy.reader.pause : rv.listenAction,
                          systemImage: model.anything.value.boolValue ? "pause.fill" : "play.fill")
                }
                if typeSize.isAccessibilitySize {
                    followMenu(page: page, rv, suffix: "_2")
                    if memory.isOffered { memoryMenu(page: page, rv, suffix: "_2") }
                }
                // One mode: where the voice is offered, the tap check is «Без голоса» in the «По памяти» menu.
                if !memory.isOffered {
                    Button { Track.tap("mushaf_start_check"); startCheck(from: nil) } label: { Label(rv.checkYourself, systemImage: "eye") }
                }
                if typeSize.isAccessibilitySize {
                    Button { Track.tap("mushaf_open_text"); openText(page: page) } label: { Label(rv.textAction, systemImage: "text.alignright") }
                }
                // A Button, not a Toggle: a Toggle inside this toolbar menu crashed SwiftUI when the bar was built (iOS 26 simulator).
                Button { Track.tap("mushaf_set_zoom_on"); setZoomOn(!zoomOn) } label: {
                    Label(rv.mushafZoomSwitch, systemImage: zoomOn ? "checkmark" : "plus.magnifyingglass")
                }
                .accessibilityAddTraits(zoomOn ? .isSelected : [])
                Divider()
                Button { Track.tap("mushaf_goto_sheet_2"); gotoSheet = true } label: { Label(rv.goToAyahMenu, systemImage: "number") }
            } label: {
                Image(systemName: "ellipsis").qhIcon(17, weight: .medium).foregroundStyle(qh.colors.ink).frame(width: 40, height: 44)
            }
            .accessibilityLabel(copy.reader.more)
          }
        }
    }

    /// "Juz 1 · Hizb 1 · p. 1" under the title; where the bar is too narrow (long surah names, tg/uz/tr) the hizb goes first, then the juz,
    /// so the page number, shown nowhere else on the pages, is never cut.
    @ViewBuilder func placeLine(page: Int) -> some View {
        let place = model.place(of: page)
        let m = copy.mushaf
        let sep = " · "
        ViewThatFits(in: .horizontal) {
            placeText(m.placeText(place: place))
            placeText(m.juzLabel(juz: place.juz) + sep + m.pageLabel(page: place.page))
            placeText(m.pageLabel(page: place.page))
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(m.placeText(place: place))
    }

    private func placeText(_ s: String) -> some View {
        Text(s).qhText({ $0.label }, color: { $0.inkSecondary }).lineLimit(1).fixedSize(horizontal: true, vertical: false)
    }

    /// Back to the list reader, at the ayah that is selected or the first one of the page.
    func openText(page: Int) {
        IosUi.shared.uiPrefs.setReaderLayout(value: ReaderLayout.list)
        let first = MushafPages.shared.firstAyahOf(page: Int32(page))
        router.replaceTop(with: .reader(Int(selected?.surah ?? Int(first.surah)), ayah: Int(selected?.ayah ?? Int(first.ayah)), origin: "pages"))
    }

    /// «По памяти» with the end to choose: this page, the end of the surah, the end of the juz.
    @ViewBuilder func memoryMenu(page: Int, _ rv: ReaderVoiceCopy, suffix: String) -> some View {
        Menu {
            Button { Track.tap("mushaf_start_memory_page" + suffix); startMemory(page: page, from: selected, end: .page) } label: { Text(rv.memoryEndPage) }
            Button { Track.tap("mushaf_start_memory_surah" + suffix); startMemory(page: page, from: selected, end: .surah) } label: { Text(rv.memoryEndSurah) }
            Button { Track.tap("mushaf_start_memory_juz" + suffix); startMemory(page: page, from: selected, end: .juz) } label: { Text(rv.memoryEndJuz) }
            Button { Track.tap("mushaf_memory_no_voice" + suffix); startCheck(from: selected) } label: { Label(rv.memoryNoVoice, systemImage: "hand.tap") }
        } label: { Label(rv.memoryMode, systemImage: "eye.slash") }
    }

    /// «Текст виден»: the voice goes with the text that stays on the page; the end to choose (the same four as «По памяти» has three of),
    /// and «откуда я читаю» to let the app find the place by listening.
    @ViewBuilder func followMenu(page: Int, _ rv: ReaderVoiceCopy, suffix: String) -> some View {
        Menu {
            ForEach(VoiceScope.allCases, id: \.self) { scope in
                Button { Track.tap("mushaf_start_follow_" + scope.rawValue + suffix); startFollow(page: page, scope: scope) } label: { Text(scope.title(rv)) }
            }
            Divider()
            Button { Track.tap("mushaf_start_follow_locate" + suffix); startFollow(page: page, scope: .untilStop, locate: true) } label: {
                Label(rv.locateStart, systemImage: "location.magnifyingglass")
            }
        } label: { Label(rv.textVisible, systemImage: "mic") }
    }

    /// «Текст виден» from the ayah that is selected or the first one of the page, exactly there (no listening first), to the end of
    /// [scope]; with [locate] the app first works out where the person reads.
    func startFollow(page: Int, scope: VoiceScope = .untilStop, locate: Bool = false) {
        let first = MushafPages.shared.firstAyahOf(page: Int32(page))
        let ref = selected ?? AyahRef(Int(first.surah), Int(first.ayah))
        lastManualTurn = .distantPast
        readAlong.request(surah: ref.surah, ayah: ref.ayah, locate: locate, scope: scope)
    }
}
