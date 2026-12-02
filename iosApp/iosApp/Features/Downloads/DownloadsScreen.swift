import ComposeApp
import SwiftUI

/// "Downloads and storage" (Android `DownloadsScreen`): options, the queue, storage, translations, then the plan, mushaf pages,
/// 30 juz and 114 surahs (with a search). Native `List` in grouped sections in our colours; swipe a row to delete what it holds.
struct DownloadsScreen: View {
    @Environment(\.qh) private var qh
    @Environment(Copy.self) private var copy
    @LazyModel private var model = DownloadsModel()
    @State private var query = ""
    @State private var ask: DownloadsAsk?
    @Environment(\.dynamicTypeSize) private var typeSize
    private var env: AppEnvironment { AppEnvironment.shared }

    var body: some View {
        let d = copy.s7Downloads
        let ui = model.ui.value
        let hidden = model.undoPending?.rowId
        let nothingYet = ui.loaded && ui.queue == nil && ui.storage.downloadsBytes == 0
        ScrollViewReader { proxy in
        List {
            if nothingYet {
                // Nothing downloaded: a chest and "Choose surahs" which scrolls to the list of surahs. It is the header of an empty
                // section, not a row: a row gives the state a fixed height and clips the title at AX3.
                Section {
                    EmptyView()
                } header: {
                    QhStateView(screen: .downloads, kind: .empty, onAction: { Track.tap("downloads_scroll_to"); withQhAnimation { proxy.scrollTo("surahs-section", anchor: .top) } })
                        .textCase(nil)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, QhSpacing.x4)
                }
            }
            optionsSection(d, ui)
            if let queue = ui.queue { queueSection(d, queue, ui) }
            storageSection(d, ui.storage)
            translationsSection(ui)
            if ui.loaded {
                if let planAll = ui.planAll {
                    Section { rows([planAll] + ui.planRows, hidden) } header: { header(d.sectionPlan) }
                }
                Section { rows(ui.juz, hidden) } header: { header(d.sectionJuz) }
                pagesSection(ui, hidden)
                surahsSection(d, ui, hidden)
            }
        }
        .listStyle(.insetGrouped)
        .listSectionSpacing(QhSpacing.x4)
        .navigationTitle(d.title)
        .navigationBarTitleDisplayMode(typeSize.isAccessibilitySize ? .inline : .large)
        .qhNavigationStyle(grouped: true)
        .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .automatic), prompt: d.searchPlaceholder)
        .task { model.bind(env: env); model.bindCompleted() }
        .onAppear { model.vm.refreshCache(); model.syncScreenReader() }
        .onReceive(NotificationCenter.default.publisher(for: UIAccessibility.voiceOverStatusDidChangeNotification)) { _ in model.syncScreenReader() }
        // Leaving the screen does the deletion that waits (the files go when the window ends or here).
        .onDisappear { model.vm.commitDelete() }
        .qhUndoBar(message: model.undoPending == nil ? nil : copy.state.undoRemoved(kind: .download), actionTitle: copy.state.undo) {
            UndoTelemetry.restored(.download)
            model.vm.undoDelete()
        }
        .confirmationDialog(askTitle(d), isPresented: askBinding, titleVisibility: .visible, presenting: ask) { current in
            Button(askConfirm(current, d), role: .destructive) { Track.tap("downloads_confirm"); confirm(current) }
            Button(d.cancel, role: .cancel) { Track.tap("downloads_cancel");}
        } message: { current in
            Text(askMessage(current, d, ui))
        }
        }
    }

    // MARK: Sections

    private func header(_ text: String) -> some View {
        QhSectionHeader(text).padding(.top, QhSpacing.x2)
    }

    private func optionsSection(_ d: DownloadsCopy, _ ui: DownloadsUi) -> some View {
        Section {
            QhValueRow(title: d.reciter, value: ui.reciter.shortName(language: env.language), description: d.reciterHint,
                       icon: "waveform", iconTint: qh.colors.gold).card(qh, inset: 0)
            QhSwitchRow(title: d.wifiOnly, isOn: Track.bind(Binding(get: { ui.wifiOnly }, set: { model.vm.setWifiOnly(value: $0) }), "downloads_wifi_only"),
                        description: d.wifiOnlyHint, icon: "wifi", iconTint: qh.colors.primary).card(qh, inset: 0)
            // A bundled edition is already on the phone: nothing to download with the audio.
            if TranslationRowState.shared.showsWithTranslationSwitch(chosenBundled: ui.chosenBundled) {
                QhSwitchRow(title: d.withTranslationLabel(languageName: env.language.nativeLabel),
                            isOn: Track.bind(Binding(get: { ui.withTranslation }, set: { model.vm.setWithTranslation(value: $0) }), "downloads_binding"),
                            description: d.withTranslationHint, icon: "character.book.closed", iconTint: qh.colors.due).card(qh, inset: 0)
            }
        }
    }

    private func queueSection(_ d: DownloadsCopy, _ queue: QueueUi, _ ui: DownloadsUi) -> some View {
        let pages = copy.s7Pages
        let failure = [d.failureLabel(ayahs: queue.failedAyahs, translations: queue.failedTranslations),
                       pages.failedPages(n: queue.failedPages)].filter { !$0.isEmpty }.joined(separator: " · ")
        let status: String? = {
            guard queue.hasActive else { return nil }
            if queue.paused { return d.queuePaused }
            if queue.phase == .waiting { return ui.wifiOnly ? d.queueWaitingWifi : d.queueWaitingNetwork }
            return nil
        }()
        let details = [status,
                       queue.remainingBytes.map { d.queueRemainingLabel(bytes: $0.int64Value) },
                       queue.waiting > 0 ? d.queueWaitingLabel(n: queue.waiting) : nil].compactMap { $0 }.joined(separator: " · ")
        return Section {
            VStack(alignment: .leading, spacing: QhSpacing.x2) {
                if queue.hasActive {
                    Text(d.queueTitleLabel(title: queue.title, done: queue.done, total: queue.total))
                        .qhText({ $0.title2 }).qhTabular().lineLimit(2)
                    QhLinearProgress(progress: queue.total > 0 ? Double(queue.done) / Double(queue.total) : 0)
                    if !details.isEmpty { Text(details).qhText({ $0.callout }, color: { $0.inkSecondary }) }
                }
                if !failure.isEmpty {
                    HStack {
                        Text(failure).qhText({ $0.callout }, color: { $0.danger })
                        Spacer(minLength: QhSpacing.x2)
                        QhButton(d.retry, variant: .tonal, size: .s) { Track.tap("downloads_retry"); model.vm.retry() }
                    }
                }
                HStack(spacing: QhSpacing.x2) {
                    if queue.hasActive {
                        QhButton(queue.paused ? d.resume : d.pauseAll, variant: .tonal, size: .s,
                                 icon: queue.paused ? "play.fill" : "pause.fill") { Track.tap("downloads_tap");
                            if queue.paused { model.vm.resume() } else { model.vm.pauseAll() }
                        }
                    }
                    QhButton(d.cancelAll, variant: .text, size: .s) { Track.tap("downloads_cancel_all"); ask = .cancelAll }
                }
            }
            .padding(.vertical, QhSpacing.x2)
            .animation(QhMotion.reduced ? nil : QhMotion.gentle, value: queue.hasActive)
            .card(qh)
        }
    }

    private func storageSection(_ d: DownloadsCopy, _ s: StorageUi) -> some View {
        Section {
            storageLine(title: d.storageDownloads, value: d.sizeLabel(bytes: s.downloadsBytes), hint: d.storageDownloadsHint,
                        action: d.storageDeleteAll, enabled: s.downloadsBytes >= 1024, icon: "arrow.down.circle", tint: qh.colors.primary) { ask = .deleteAll }
            storageLine(title: d.storageCache, value: d.sizeLabel(bytes: s.cacheBytes), hint: d.storageCacheHint,
                        action: d.storageClear, enabled: s.cacheBytes > 0, icon: "trash.slash", tint: qh.colors.gold) { ask = .clearCache }
            QhValueRow(title: d.storageFree, value: d.sizeLabel(bytes: s.freeBytes), icon: "internaldrive", iconTint: qh.colors.learned).card(qh, inset: 0)
        } header: { header(d.sectionStorage) }
    }

    private func storageLine(title: String, value: String, hint: String, action: String, enabled: Bool, icon: String,
                             tint: Color, onAction: @escaping () -> Void) -> some View {
        VStack(alignment: .leading, spacing: QhSpacing.x2) {
            HStack(spacing: QhSpacing.x3) {
                QhIconTile(icon: icon, tint: tint)
                VStack(alignment: .leading, spacing: 2) {
                    Text(title).qhText({ $0.title2 })
                    Text(hint).qhText({ $0.callout }, color: { $0.inkSecondary })
                }
                Spacer(minLength: QhSpacing.x2)
                Text(value).qhText({ $0.title2 }).qhTabular().lineLimit(1)
            }
            QhButton(action, variant: .tonal, size: .s, action: onAction).disabled(!enabled)
        }
        .padding(.vertical, QhSpacing.x2)
        .accessibilityElement(children: .contain)
        .card(qh)
    }

    private func translationsSection(_ ui: DownloadsUi) -> some View {
        let t = copy.s7Translation
        let d = copy.s7Downloads
        return Section {
            ForEach(ui.translations, id: \.key) { row in translationRow(row, t, d) }
        } header: {
            header(t.downloadsSection)
        } footer: {
            Text(t.downloadsHint).qhText({ $0.callout }, color: { $0.inkSecondary })
        }
    }

    private func pagesSection(_ ui: DownloadsUi, _ hidden: String?) -> some View {
        let p = copy.s7Pages
        let all = (ui.pagesAll.map { [$0] } ?? []) + ui.pagesJuz
        return Section {
            rows(all, hidden)
        } header: {
            header(p.downloadsSection)
        } footer: {
            Text(p.downloadsHint).qhText({ $0.callout }, color: { $0.inkSecondary })
        }
    }

    private func surahsSection(_ d: DownloadsCopy, _ ui: DownloadsUi, _ hidden: String?) -> some View {
        let shown: [RowUi] = {
            guard !query.trimmingCharacters(in: .whitespaces).isEmpty, let index = ui.searchIndex else { return ui.surahs }
            let byNumber = Dictionary(uniqueKeysWithValues: ui.surahs.map { (Int($0.number), $0) })
            return index.search(query: query).compactMap { byNumber[$0.intValue] }
        }()
        return Section {
            if shown.isEmpty {
                QhStateView(screen: .search, kind: .empty, title: copy.state.searchEmpty(query: query.trimmingCharacters(in: .whitespaces)), onAction: { Track.tap("downloads_query"); query = "" })
                    .frame(maxWidth: .infinity).listRowBackground(Color.clear)
            } else {
                rows(shown, hidden)
            }
        } header: { header(d.sectionSurahs).id("surahs-section") }
    }

    private func rows(_ list: [RowUi], _ hidden: String?) -> some View {
        // The row that waits for "Undo" is gone from the screen at once (the files go after the window); the others close the gap.
        ForEach(list.filter { $0.id != hidden }, id: \.id) { row in
            DownloadRowView(row: row, copy: copy.s7Downloads, pages: copy.s7Pages, language: env.language,
                            download: { model.download(row.id) },
                            pause: { model.vm.pauseAll() }, resume: { model.vm.resume() },
                            cancel: { model.vm.cancel(rowId: row.id) },
                            delete: { removeRow(row) })
                .card(qh)
                .transition(.move(edge: .trailing).combined(with: .opacity))
                .swipeActions(edge: .trailing, allowsFullSwipe: false) {
                    if row.hasFiles {
                        Button(role: .destructive) { Track.tap("downloads_remove_row"); removeRow(row) } label: { Label(copy.s7Downloads.actionDelete, systemImage: "trash") }
                    }
                }
        }
    }

    /// One row removed (movement no. 29): no question, the bar of "Undo" is the way back. A tick of haptic; the next removal commits this one.
    private func removeRow(_ row: RowUi) {
        QhHaptics.shared.perform(.tick)
        UndoTelemetry.deleted(.download, source: "edit")
        withQhAnimation(QhMotion.snappy) { model.vm.deleteWithUndo(rowId: row.id) }
    }

    private func translationRow(_ row: TranslationRowUi, _ t: TranslationCopy, _ d: DownloadsCopy) -> some View {
        let status: String
        switch onEnum(of: row.queue) {
        case .waiting: status = d.rowQueued
        case let .active(a): status = d.rowDownloadingLabel(done: a.done, total: a.total)
        case let .paused(p): status = "\(d.queuePaused) · \(d.rowDownloadingLabel(done: p.done, total: p.total))"
        case .failed: status = t.downloadsFailed
        case .none:
            if row.updateAvailable && (row.complete || row.bundled) { status = t.updateAvailable }
            else if row.bundled { status = t.onDevice }
            else if row.complete { status = d.rowCompleteLabel(bytes: row.wireBytes) }
            else { status = t.offer(size: d.sizeLabel(bytes: row.wireBytes)) }
        }
        let busy: Bool = { if case .none = onEnum(of: row.queue) { return false } else { return true } }()
        return HStack(spacing: QhSpacing.x3) {
            QhIconTile(icon: "character.book.closed", tint: qh.colors.primary).frame(width: 40, height: 40)
            VStack(alignment: .leading, spacing: 2) {
                Text(row.name).qhText({ $0.title2 }).lineLimit(2)
                Text(row.author.isEmpty ? status : "\(row.author) · \(status)")
                    .qhText({ $0.callout }, color: { row.queueIsFailed ? $0.danger : $0.inkSecondary }).lineLimit(2)
            }
            Spacer(minLength: QhSpacing.x2)
            if busy {
                QhIconButton(icon: "xmark", label: "\(d.actionCancel): \(row.name)", filled: false, tint: qh.colors.inkSecondary) { Track.tap("downloads_cancel_2");
                    model.vm.cancel(rowId: DownloadRequest.Companion.shared.translationId(editionKey: row.key))
                }
            } else if row.bundled {
                // Never deleted; only an update of it can be downloaded.
                if row.updateAvailable {
                    QhIconButton(icon: "arrow.down.circle", label: "\(d.actionDownload): \(row.name)", filled: false, tint: qh.colors.primary) { Track.tap("downloads_download_translation");
                        model.downloadTranslation(row.key)
                    }
                }
            } else if row.complete {
                QhIconButton(icon: "trash", label: "\(d.actionDelete): \(row.name)", filled: false, tint: qh.colors.inkSecondary) { Track.tap("downloads_ask_delete_translation");
                    ask = .deleteTranslation(row)
                }
            } else {
                QhIconButton(icon: "arrow.down.circle", label: "\(d.actionDownload): \(row.name)", filled: false, tint: qh.colors.primary) { Track.tap("downloads_download_translation_2");
                    model.downloadTranslation(row.key)
                }
            }
        }
        .padding(.vertical, QhSpacing.x1)
        .accessibilityElement(children: .combine)
        .card(qh)
    }

    // MARK: Dialogs

    private var askBinding: Binding<Bool> {
        Binding(get: { ask != nil }, set: { if !$0 { ask = nil } })
    }

    private func askTitle(_ d: DownloadsCopy) -> String {
        switch ask {
        case .deleteTranslation: return d.deleteTitle
        case .deleteAll: return d.deleteAllTitle
        case .clearCache: return d.cacheClearTitle
        case .cancelAll: return d.cancelAllTitle
        case nil: return ""
        }
    }

    private func askConfirm(_ a: DownloadsAsk, _ d: DownloadsCopy) -> String {
        switch a {
        case .deleteTranslation: return d.deleteConfirm
        case .deleteAll: return d.deleteAllConfirm
        case .clearCache: return d.cacheClearConfirm
        case .cancelAll: return d.cancelAllConfirm
        }
    }

    private func askMessage(_ a: DownloadsAsk, _ d: DownloadsCopy, _ ui: DownloadsUi) -> String {
        switch a {
        case let .deleteTranslation(row): return copy.s7Translation.deleteBody(name: row.name)
        case .deleteAll: return d.deleteAllBodyLabel(bytes: ui.storage.downloadsBytes)
        case .clearCache: return d.cacheClearBody
        case .cancelAll: return d.cancelAllBody
        }
    }

    private func confirm(_ a: DownloadsAsk) {
        switch a {
        case let .deleteTranslation(row): model.vm.deleteTranslation(key: row.key)
        case .deleteAll: model.vm.deleteAll()
        case .clearCache: model.vm.clearCache()
        case .cancelAll: model.vm.cancelAll()
        }
    }
}

extension View {
    /// A list row on the card surface with our separator colour.
    func card(_ qh: QhTheme, inset: CGFloat = QhSpacing.card) -> some View {
        self
            .listRowBackground(qh.colors.surface)
            .listRowSeparatorTint(qh.colors.hairline)
            .listRowInsets(EdgeInsets(top: 0, leading: inset, bottom: 0, trailing: inset))
    }
}

extension TranslationRowUi {
    var queueIsFailed: Bool { if case .failed = onEnum(of: queue) { return true } else { return false } }
}
