"""Ensure the requested scenarios actually ran, even if xcodebuild exited successfully."""
import argparse
import re
from pathlib import Path

QUICK = {
    "testCleanupRemovesOnlyAbandonedExportDirectories",
    "testCoordinatedDocumentReadChecksContentAndReleasesFile",
    "testStartupRejectsInvalidConfigurationBeforeSceneCreation",
    "testTabsSurviveBackground", "testImageAndPdfSelection", "testReceiptIsLocalAndNonPersistent",
    "testRotatedJPEGAndHEICBecomeUprightJPEG", "testPosterAndProofSizeBoundaries",
    "testWebsiteActivitiesAreDeliveredOncePerScene", "testPickerAndExportCancellationFinishOnceAndCanBeRepeated",
}
STRESS = {"testRepeatedProcessAndSceneTransitions", "testRepeatedPhotoTransitions",
          "testPhotoAfterCancellingShareAndReturningFromHome", "testSearchWithKeyboardAndRotation"}


def verify(text, suite, mode):
    expected = QUICK.copy()
    if suite != "quick":
        expected.add("testListDetailPhoto")
    if suite == "stress":
        expected.update(STRESS)
    passed = re.findall(r"^Test Case '-\[[^ ]+ (\w+)\]' passed", text, re.M)
    missing = expected.difference(passed)
    if missing:
        raise SystemExit("error: Missing passing tests: " + ", ".join(sorted(missing)))
    if not re.search(rf"Executed {len(passed)} tests?, with 0 failures", text):
        raise SystemExit("error: Inconsistent XCTest summary")
    if suite == "stress":
        count = 20 if mode == "Debug" else 5
        for pattern, total in [(rf"Photo (\d+) of {count}$", count), (r"Cold start and Home (\d+)$", 10)]:
            if list(map(int, re.findall(pattern, text, re.M))) != list(range(1, total + 1)):
                raise SystemExit(f"error: {mode} did not complete {total} repetitions of {pattern}")
    print(f"OK: {mode} {suite}: {len(passed)} XCTest cases")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("log", type=Path)
    parser.add_argument("suite", choices=["quick", "release", "stress"])
    parser.add_argument("mode", choices=["Debug", "Release"])
    args = parser.parse_args()
    verify(args.log.read_text(), args.suite, args.mode)
