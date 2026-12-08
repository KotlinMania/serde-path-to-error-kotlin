import Testing
import SerdePathToError

@Suite("SerdePathToError Swift Export Tests")
struct SerdePathToErrorExportTests {
    @Test("Path formats empty, nested Map/Seq/Enum/Unknown segments, and sealed variants")
    func pathAndSegmentsFormatting() {
        let empty = Path.Companion.shared.empty()
        #expect(empty.isEmpty())
        #expect(empty.isOnlyUnknown())
        #expect(empty.toString() == ".")

        let segments: [Segment] = [
            Segment.Map(key: "dependencies"),
            Segment.Seq(index: 2),
            Segment.Enum(variant: "Detailed"),
            Segment.Unknown.shared,
        ]
        let path = Path(segments: segments)
        #expect(!path.isEmpty())
        #expect(!path.isOnlyUnknown())
        #expect(path.segments.count == 4)
        #expect(path.toString() == "dependencies[2].Detailed.?")
        #expect(Segment.Unknown.shared.isUnknown())
        #expect(!Segment.Map(key: "a").isUnknown())

        let labels = path.segments.map { seg -> String in
            switch seg.sealedType() {
            case let .map(s): return "map:\(s.value.key)"
            case let .seq(s): return "seq:\(s.value.index)"
            case let .`enum`(s): return "enum:\(s.value.variant)"
            case .unknown: return "unknown"
            }
        }
        #expect(labels == ["map:dependencies", "seq:2", "enum:Detailed", "unknown"])
    }

    @Test("Track starts with empty path and Error formats path prefix cleanly")
    func trackAndErrorFormatting() {
        let track = Track.Companion.shared.new()
        #expect(track.path().isEmpty())
        #expect(track.path().toString() == ".")

        let path = Path(segments: [Segment.Map(key: "dependencies"), Segment.Map(key: "serde")])
        let err = Error.Companion.shared.new(path: path, inner: nil)
        #expect(err.path.toString() == "dependencies.serde")
        #expect(err.toString() == "dependencies.serde: null")
        #expect(err.toSerdeError().message == "dependencies.serde: null")

        let unknownOnly = Path(segments: [Segment.Unknown.shared])
        #expect(unknownOnly.isOnlyUnknown())
        let unknownErr = Error.Companion.shared.new(path: unknownOnly, inner: nil)
        #expect(unknownErr.toString() == "null")
    }

    @Test("PathResult.ok supports nullable nil success values cleanly across Swift Export")
    func pathResultOkNullableAndNonNull() {
        let okNil = PathResult.Companion.shared.ok(value: nil)
        #expect(okNil.isSuccess())
        #expect(!okNil.isFailure())
        #expect(okNil.getOrNull() == nil)
        #expect(okNil.toString() == "PathResult.Success(null)")

        let pathPayload = Path(segments: [Segment.Map(key: "k")])
        let okVal = PathResult.Companion.shared.ok(value: pathPayload)
        #expect(okVal.isSuccess())
        #expect(!okVal.isFailure())
        #expect((okVal.getOrNull() as? Path)?.toString() == "k")
    }
}
