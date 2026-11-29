import XCTest
@testable import Quran_Hifz

/// Which ayah the text reader says is being read (`ReadingLine`): the end of the surah, a jump, a surah that fits on the screen.
@MainActor
final class ReadingLineTests: XCTestCase {
    private typealias F = ReadingLine.Frame

    /// Al-Fatiha as a phone shows it: 800 high, bar 100 on top, dock 120 under (container = the 580 between them); header 0...300, ayahs 7 x 90, the card after them.
    private func fatiha(offset: CGFloat, content: CGFloat = 1100) -> (frames: [Int: F], metrics: ReadingLine.Metrics) {
        var frames: [Int: F] = [0: F(minY: 0, height: 300)]
        for i in 0..<7 { frames[i + 1] = F(minY: 300 + CGFloat(i) * 90, height: 90) }
        frames[8] = F(minY: 930, height: 170)
        return (frames, ReadingLine.Metrics(offsetY: offset, contentHeight: content, containerHeight: 580, insetTop: 100, insetBottom: 120))
    }

    func testBottomOfFatihaIsTheLastAyah() {
        // Scrolled to the end: offset = content + insetBottom - container.
        let (frames, metrics) = fatiha(offset: 1100 - 580 - 100)
        XCTAssertTrue(metrics.atEnd)
        XCTAssertEqual(ReadingLine.ayah(frames: frames, metrics: metrics, total: 7), 6)
    }

    func testOnePointFromTheEndStillCountsAsTheEnd() {
        let (frames, metrics) = fatiha(offset: 1100 - 580 - 100 - 1.5)
        XCTAssertEqual(ReadingLine.ayah(frames: frames, metrics: metrics, total: 7), 6)
    }

    func testTopShowsTheHeader() {
        let (frames, metrics) = fatiha(offset: -100)
        XCTAssertEqual(ReadingLine.ayah(frames: frames, metrics: metrics, total: 7), ReadingLine.headerOnTop)
    }

    func testTheAyahCrossingTheLineCounts() {
        // Visible top at content y 400, visible height 580, line at 400 + 174 = 574: ayah 3 (index 2) spans 480...570? no: 300 + 2*90 = 480..570,
        // ayah 4 spans 570...660, so the line is in ayah 4 (index 3).
        let (frames, metrics) = fatiha(offset: 300)
        XCTAssertEqual(ReadingLine.ayah(frames: frames, metrics: metrics, total: 7), 3)
    }

    func testASurahThatFitsReportsTheFirstAyah() {
        var frames: [Int: F] = [0: F(minY: 0, height: 200)]
        for i in 0..<3 { frames[i + 1] = F(minY: 200 + CGFloat(i) * 80, height: 80) }
        frames[4] = F(minY: 440, height: 100)
        let metrics = ReadingLine.Metrics(offsetY: -100, contentHeight: 540, containerHeight: 580, insetTop: 100, insetBottom: 120)
        XCTAssertFalse(metrics.scrollable)
        XCTAssertEqual(ReadingLine.ayah(frames: frames, metrics: metrics, total: 3), 0)
    }

    func testNothingMeasuredIsNotMeasured() {
        XCTAssertEqual(ReadingLine.ayah(frames: [:], metrics: ReadingLine.Metrics(), total: 7), ReadingLine.notMeasured)
    }

    func testAJumpIsReportedWhileItIsInView() {
        let tracker = ReaderScrollTracker()
        let (frames, metrics) = fatiha(offset: 300)
        tracker.frames = frames
        tracker.metrics = metrics
        tracker.pin = 2   // a short ayah above the line: without the pin the ayah below it would be read
        XCTAssertEqual(tracker.reading(total: 7), 2)
        tracker.pin = nil
        XCTAssertEqual(tracker.reading(total: 7), 3)
    }

    func testAJumpThatHasNotArrivedKeepsTheReading() {
        let tracker = ReaderScrollTracker()
        let (frames, metrics) = fatiha(offset: -100)
        tracker.frames = frames.filter { $0.key <= 3 }
        tracker.metrics = metrics
        tracker.pin = 6
        XCTAssertNil(tracker.reading(total: 7))
    }
}
