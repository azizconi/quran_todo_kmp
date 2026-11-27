import ComposeApp

extension Copy {
    /// The labelled actions of the reader, the mushaf zoom, the repeat state and the two voice features of the reader (`ReaderVoiceCopy.kt`).
    /// Reads `language` first, so a view that uses it is redrawn when the language changes.
    var readerVoice: ReaderVoiceCopy { ReaderVoiceCopyKt.readerVoiceCopy(language: language) }
}
