# An IOException late in a doc-values update write leaves IndexWriter open but inconsistent: the failed call does not checkpoint the update files it published, so they can be deleted while still referenced, and after a failed pooled-reader re-open the acknowledged update can be missing from later successful commits and from the index after close(), with no further exception, or, with doc-values overlays, a later commit() and close() can return and leave an index that cannot be opened

Finding LFV-110 · Area: index / IndexWriter doc-values update write path (ReadersAndUpdates.writeFieldUpdates, the checkpoint after writeReaderPool, IndexFileDeleter reference counts) · Priority: medium · Impact: data corruption · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-110.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-110.html)

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

You update a doc-values field (updateNumericDocValue, updateBinaryDocValue, or a soft delete) and open an NRT reader, flush or commit, and the doc-values update write throws a non-tragic IOException after the new files were already published into the segment's SegmentCommitInfo (re-opening the writer's pooled segment reader fails, or a second segment's update write in the same batch fails); the writer stays open (isOpen() true, no tragic exception) and you keep using it. You expect the acknowledged update to reach the next NRT reader and commit, and every file the writer's SegmentInfos references to stay on disk, as in 6.x and as the since-deleted test testNoLostDeletesOrUpdates required. Instead the writer skips its IndexFileDeleter checkpoint and keeps a stale pooled reader whose pending update was already pruned: in releases (and on main with maxDocValuesOverlays=0) the next update rewrites the column from that stale reader and a later commit succeeds with the update reverted (doc 0 = 0 instead of 100, no exception), while with overlays (main's default), when the next step is another update or a delete in that segment, or on the partial-batch path, when the next step is a delete or a further doc-values update (in the runs on 10.6.0 with its default configuration, not after every such update), the writer later deletes the published files and NRT opens or commits fail with NoSuchFileException. When the write whose re-open failed had instead rewritten the whole column (it removed a value, or it folded overlays whose counts of documents with a value add up to at least half of the segment's documents) and the next step is an update that sets that field in that segment, no later call of the writer threw in the runs of 2026-11-27, each with one IOException injected at an open inside the re-open, on branch_11x bc20ad4e7963 and main ba7caadd24f5 with an untouched IndexWriterConfig and on the 10.6.0 release with its experimental setting maxDocValuesOverlays at 1 or 8 (not at its default 0): commit() and close() returned, and with the default deletion policy and no merge of that segment DirectoryReader.open on the index they left, on a file-system directory too, threw NoSuchFileException, because the commit records as the field's base a doc-values generation whose files it does not hold; no run of the unchanged builds without an injected exception is on record for this outcome. On main's default config the silent revert happens too when the next step is a merge of that segment, for example forceMerge(1): the merge reads the stale pooled reader, the published overlay files are no longer referenced, and the following commit succeeds with the old value and a clean CheckIndex. No merge call is needed for it: when the application goes on adding documents no later call throws and the commits made after the default merge policy has merged the segment hold the old value, and when it closes the writer without adding a document, close() returns normally and the index has the old value (10.6.0, branch_11x and main). The same missing checkpoint can also leave a segment's new live-docs file unregistered when a later write of pending deletes or doc-values updates in the same commit() fails, with or without a doc-values update: once the writer has deleted that file, commit() and close() on a file-system directory can both throw NoSuchFileException, and then nothing new is committed.

## Expected vs actual

- Expected: After the failed refresh, the second update and the commit, the reopened index holds `n` = 100 200 2 3.
- Actual: 10.6.0, 10.5.2, 9.12.3: the commit succeeds and holds 0 200 2 3; main and `branch_11x`: the next refresh throws `FileNotFoundException: _0_1_Lucene90_0.dvm`.

## Files

- [src/org/apache/lucene/index/TestDocValuesUpdateReopenFailure.java](src/org/apache/lucene/index/TestDocValuesUpdateReopenFailure.java) (JUnit test)
- [src/org/apache/lucene/index/TestDocValuesUpdateReopenFailureFullRewrite.java](src/org/apache/lucene/index/TestDocValuesUpdateReopenFailureFullRewrite.java) (JUnit test)

## Run it

- Tested on Lucene main 9e9140c43b08 (a commit of 2026-11-27): still reproduces.
- Tested on Lucene main ea57360912ed (a commit of 2026-10-24): reproduced.
- Runs 1 and 2 use the two test classes under src/. Run as printed on 2026-11-28 on a build of main 9e9140c43b08: run 1 (TestDocValuesUpdateReopenFailure; also run with assertions off) reports 2 tests found and 2 failed, testDefaultConfig with java.nio.file.NoSuchFileException: _0_1_Lucene90_0.dvm and testFailureInAnotherSegmentsWrite with java.nio.file.NoSuchFileException: _0_1.fnm; run 2 (TestDocValuesUpdateReopenFailureFullRewrite; also run with assertions on) reports 1 test found and 1 failed, with org.junit.ComparisonFailure: NRT reader after the failed getReader expected:&lt;[10]0 200 2 3&gt; but was:&lt;[]0 200 2 3&gt;. On a build of branch_11x bc20ad4e7963 (set V=11.0.0-SNAPSHOT) the runs report the same failures (run the same day). The three tests fail with the 10.6.0 release jars as well (set V=10.6.0 and use the lucene-core, lucene-codecs and lucene-test-framework 10.6.0 jars from Maven Central in place of the three $LUCENE jars; run the same day, with assertions on and off): testDefaultConfig and the full-rewrite test with the ComparisonFailure above, the lost update, and testFailureInAnotherSegmentsWrite with a missing _0_1.fnm. The expected and actual lines above are those of the finding page's one-method copy at the top of this folder, which has the same class name as the two-test file under src/: name the one-method copy alone in the javac line, in place of $(find src -name '*.java'), and run the first java command; it then fails 1 of 1 with java.io.FileNotFoundException: _0_1_Lucene90_0.dvm on the two builds and with org.junit.ComparisonFailure: last commit expected:&lt;[10]0 200 2 3&gt; but was:&lt;[]0 200 2 3&gt; with the 10.6.0 jars (run the same day, with assertions on and off). The test framework's MockDirectoryWrapper throws FileNotFoundException or NoSuchFileException for a missing file at random, so the class can differ between two tests under one seed. The second file shown on the finding page, TestIndexOpensAfterFailedReopen.java, is for the outcome of 2026-11-27, an index that cannot be opened after commit() and close() returned; it injects one IOException and is not compiled by the recipe either: name it alone in the javac line and select the class org.apache.lucene.index.TestIndexOpensAfterFailedReopen in the first java command. Run on 2026-11-28 with three seeds, it fails in 3 of 3 launches with assertions and 3 of 3 without on the build of main 9e9140c43b08 and on the build of branch_11x bc20ad4e7963, with java.nio.file.NoSuchFileException for a doc-values file of the first update's generation (_0_1_Lucene90_0.dvm under seed DEADBEEF), and passes in 3 of 3 and 3 of 3 with the 10.6.0 release jars, which have doc-values overlays off by default.
- How to read the outcome: a failing test is the finding reproducing (the failure message states expected against actual, or names the exception that was thrown).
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

# run 1: assertions on, seed DEADBEEF
java -ea -esa --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -Dtests.seed=DEADBEEF \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.index.TestDocValuesUpdateReopenFailure

# run 2: assertions off (production-like), seed DEADBEEF
java -da -dsa -Dtests.asserts=false -Xmx2g --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -Dtests.seed=DEADBEEF \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.index.TestDocValuesUpdateReopenFailureFullRewrite
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Files shown on the finding page

- [TestDocValuesUpdateReopenFailure.java](TestDocValuesUpdateReopenFailure.java)
- [TestIndexOpensAfterFailedReopen.java](TestIndexOpensAfterFailedReopen.java)

Formal models and scripts this finding's part of the hunt used: [../../models/dv-overlays/](../../models/dv-overlays/)

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
