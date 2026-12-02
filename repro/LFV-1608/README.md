# The numeric doc-values and norms iterator of an index-sorted flush that reorders the segment (NumericDocValuesWriter.SortingNumericDocValues) throws IndexOutOfBoundsException from intoBitSet for a field that only some documents have, when the destination bit set holds every document the iterator returns but ends before min(upTo, maxDoc), contrary to the DocIdSetIterator#intoBitSet contract (latent: no Lucene caller passes such a destination in what was run and read; since 10.5.0, #16126)

Finding LFV-1608 · Area: index / flush-time doc-values and norms iterators with index sorting (NumericDocValuesWriter.SortingNumericDocValues.intoBitSet; SortingCodecReader hands out the same class) · Priority: low · Impact: minor · Novelty: new

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

Latent: Lucene's own doc-values and norms writers load into a 65,536-bit buffer that covers each window they ask for and did not fail in what was run (a stock index-sorted flush of 2 and of 70,000 documents with the default codec); the failure is a loud bounds exception before any bit is written, and no wrong bit, value or index was seen. A custom doc-values codec, at the flush of an index-sorted writer whose documents arrived out of order, positions the iterator it is handed for a numeric field with nextDoc() and calls intoBitSet(NO_MORE_DOCS, bits, 0) with a bit set just large enough for the documents that iterator returns: in the test the segment has two documents and only document 0 has the field, so a 1-bit destination should get bit 0 and the iterator should end on NO_MORE_DOCS, because the javadoc says that intoBitSet 'should behave exactly as if implemented as' the loop 'for (int doc = docID(); doc &lt; upTo; doc = nextDoc()) bitSet.set(doc - offset)'. Instead NumericDocValuesWriter.SortingNumericDocValues.intoBitSet hands the whole slice [docID, min(upTo, maxDoc)) of its docs-with-field set to FixedBitSet.orRange, which checks the full length against the destination whether the bits there are set or not, and the call throws IndexOutOfBoundsException 'Range [0, 0 + 2) out of bounds for length 1', with and without assertions, so IndexWriter.commit() throws. Run on main 82cf7465bb8f and branch_11x cd97de3d3673 (both unreleased) and on the releases 10.5.0 to 10.6.0; 10.4.0, where the class runs the default loop, passes. A destination of maxDoc bits, a destination that ends on upTo, and a flush that does not reorder the segment pass (each run). That such a destination is legal is upstream's own rule: it was stated when the same call shape was repaired in BitSetIterator (#14142) and in IndexedDISI's dense block (#14922), as Adrien Grand pointed out on both.

## Expected vs actual

- Expected: The test passes: it asserts the documented behaviour.
- Actual: NumericDocValuesWriter.SortingNumericDocValues.intoBitSet hands the whole slice [docID, min(upTo, maxDoc)) of its docs-with-field set to FixedBitSet.orRange, which checks the full length against the destination whether the bits there are set or not, and the call throws IndexOutOfBoundsException 'Range [0, 0 + 2) out of bounds for length 1', with and without assertions, so IndexWriter.commit() throws.

## Files

- [src/org/apache/lucene/index/TestSortedFlushIntoBitSetShortDestination.java](src/org/apache/lucene/index/TestSortedFlushIntoBitSetShortDestination.java) (JUnit test)

## Run it

- Tested on Lucene main 9e9140c43b08 (a commit of 2026-11-27): reproduced, with assertions on and off.
- Tested on Lucene main 82cf7465bb8f (a commit of 2026-11-26): reproduced, with assertions on and off.
- Tested on Lucene branch_11x bc20ad4e7963 (a commit of 2026-11-27): reproduced, with assertions on and off (11.0.0-SNAPSHOT).
- Tested on Lucene 10.6.0 (4ae946e5a9b9) (a commit of 2026-10-26): reproduced, with assertions on and off, on the 10.6.0 release jars, which are built from this commit (the tag releases/lucene/10.6.0).
- Latent, and not new in 11.0: the test fails the same way with the 10.6.0 release jars, on a build of branch_11x (bc20ad4e7963) and on a build of Lucene main (9e9140c43b08), with and without assertions; with the 10.4.0 release jars, where the class runs the default loop, it passes. No stock Lucene path failed in what was run: Lucene's own doc-values and norms writers pass a buffer that covers each window they ask for. What the test does: it installs a FilterCodec whose DocValuesFormat wraps the default format's consumer, sets an index sort on the numeric doc-values field 'n' and adds two documents, an empty one and then one with n = -1, which sorts first, so the flush reorders the segment and document 0 is the only one with the field. In addNumericField the wrapping consumer positions the iterator it is handed with nextDoc() and calls intoBitSet(NO_MORE_DOCS, bits, 0) with a 1-bit destination, which has room for the one document the iterator returns. The call throws java.lang.IndexOutOfBoundsException: Range [0, 0 + 2) out of bounds for length 1 out of IndexWriter.commit(), so the test's assertion that bit 0 is set is not reached. The test's input has no randomness; the test framework draws its environment from the seed. A branch_11x checkout builds 11.0.0-SNAPSHOT jars, so set V=11.0.0-SNAPSHOT there; for a release, set V to its version and use the three release jars from Maven Central (org.apache.lucene: lucene-core, lucene-codecs, lucene-test-framework) in place of the three $LUCENE jars: the test fails on 10.5.0, 10.5.1, 10.5.2 and 10.6.0 and passes on 10.4.0 (run on 2026-11-28, with and without assertions). For the Gradle alternative at the end of this page the module is lucene/core: with the test copied to lucene/core/src/test/org/apache/lucene/index/ it reports 1 test completed, 1 failed, with the same exception, on main 9e9140c43b08, with -Ptests.asserts=true and with -Ptests.asserts=false (run on 2026-11-28).
- This finding was re-run on Lucene main a20960887bdb on 2026-11-30: still reproduces.
- How to read the outcome: a failing test is the finding reproducing: the run reports 1 test found and 1 test failed, with java.lang.IndexOutOfBoundsException: Range [0, 0 + 2) out of bounds for length 1, thrown in FixedBitSet.orRange under the consumer's intoBitSet call; on a build without the defect (10.4.0) the run reports 1 test successful.
- Seeds: a rerun with the same seed replays the same random choices. Assertions off (-da -dsa -Dtests.asserts=false) is the production-like setting.

```bash
# Lucene checkout at the tested commit, built with: ./gradlew --no-daemon assemble   (JDK 25)
LUCENE=/path/to/lucene; V=12.0.0-SNAPSHOT
CP=$LUCENE/lucene/core/build/libs/lucene-core-$V.jar
CP=$CP:$LUCENE/lucene/codecs/build/libs/lucene-codecs-$V.jar
CP=$CP:$LUCENE/lucene/test-framework/build/libs/lucene-test-framework-$V.jar
CP=$CP:randomizedtesting-runner-2.9.2.jar:junit-4.13.2.jar:hamcrest-3.0.jar   # test-framework dependencies (Maven Central)
CP=$CP:junit-platform-console-standalone-6.1.3.jar   # JUnit Platform console launcher (Maven Central)

javac -d classes -cp "$CP" $(find src -name '*.java')

# run 1: assertions off (production-like), seed DEADBEEF
java -da -dsa -Dtests.asserts=false -Xmx1g --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -XX:ActiveProcessorCount=4 -Dtests.seed=DEADBEEF \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.index.TestSortedFlushIntoBitSetShortDestination
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
