# With assertions enabled, a re-sort through SortingCodecReader.wrap and addIndexes that really reorders documents can fail SortingCodecReader's cache assertion for a doc-values field that the merge reads twice through the wrapped reader and that no sort field names: the parent field of document blocks, the writer's soft-deletes field, or a field that a custom index-sort key reads

Finding LFV-112 · Area: index / SortingCodecReader re-sort (index sorting) · Priority: low · Impact: minor · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-112.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-112.html)

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

You re-sort an index the way the SortingCodecReader javadoc describes: wrap each segment with SortingCodecReader.wrap(reader, newSort) and pass the wrapped readers to IndexWriter#addIndexes(CodecReader...) of a fresh writer with the new index sort. You expect the re-sort to succeed, as it does with assertions disabled (the result is then correctly sorted). Instead, with Java assertions enabled (-ea) and a wrap that really reorders documents, addIndexes throws AssertionError 'only sort fields should be cached twice but [_parent] is not a sort field' (the brackets hold the field's name) for a doc-values field that the merge reads twice through the wrapped reader, with another field read in between, and that no sort field names: the wrapped reader keeps one rebuilt field at a time, and its internal check allows a second rebuild only for the fields that SortField#getField names. Runs show three such fields: the parent field of an index with document blocks (IndexWriterConfig#setParentField; 9.10.0 and later), which MultiSorter reads to find the blocks; the writer's soft-deletes field (8.7.0 and later), which IndexWriter reads to count soft deletes whenever the wrapped segment's field infos carry it; and a doc-values field that a custom index-sort key reads (a BinarySortField subclass as its javadoc describes, 10.5.0 and later; a SortField with an IndexSorter of its own, 8.7.0 and later), where 10 of the 12 shapes that were run with an IndexSorter of one's own throw. The second read is made by the doc-values merge; for the parent field with two or more sort fields on 9.10.0 to 10.4.0 it is already made inside MultiSorter.sort. In the runs that looked at the destination writer after the throw (the parent-field case on main, the soft-deletes case on 8.7.0 and later) it was closed on 10.0.0 and later and stayed open on 8.7.0 to 9.12.3.

The test shows that re-sorting an index with document blocks and a parent field through `SortingCodecReader.wrap` + `IndexWriter#addIndexes(CodecReader...)` (the recipe in the SortingCodecReader javadoc) trips SortingCodecReader's doc-values cache assertion, because MultiSorter and the doc-values merge both read the `_parent` field.

## Expected vs actual

Expected `addIndexes` to succeed; actual with `-ea`: `AssertionError: only sort fields should be cached twice but [_parent] is not a sort field`. With `-da` the test passes, as the claim says (assertion-only bug).

## Files

- [src/org/apache/lucene/index/TestSortingCodecReaderParentField.java](src/org/apache/lucene/index/TestSortingCodecReaderParentField.java) (JUnit test)
- [src/org/apache/lucene/index/TestSortingCodecReaderSoftDeletes.java](src/org/apache/lucene/index/TestSortingCodecReaderSoftDeletes.java) (JUnit test)

## Run it

- Tested on Lucene main 141dd7d501be (a commit of 2026-12-03): still reproduces.
- Tested on Lucene main 645d4fe14a20 (a commit of 2026-10-28): reproduced.
- Recorded outcome of run 1 on Lucene main 645d4fe14a20: 1 test(s) run, 1 failed.
- Not new in 11.0: each case of this finding fails on 10.6.0 and on older releases. TestSortingCodecReaderParentField.java (run 1) shows the parent-field case (9.10.0 and later); the outcomes recorded above are of this test. TestSortingCodecReaderSoftDeletes.java (run 2) shows the soft-deletes case (8.7.0 and later): run on 2026-12-02 with -ea it failed 1 of 1 with 'only sort fields should be cached twice but [_soft] is not a sort field', and passed with -da, on main a64e1036d532, branch_11x 52f15cb85b45, branch_10_6 122cc01ef00c, 10.6.0, 10.5.2 and 10.4.0. Its NoMergePolicy keeps the three documents in an order that the sort changes; a soft-deleted document is not needed, the soft-deletes field in the segment's field infos is enough. The third case (a field read by a custom index-sort key) has no file here.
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
     execute --select-class org.apache.lucene.index.TestSortingCodecReaderParentField

# run 2: assertions on, seed DEADBEEF, default flags
java -ea -esa --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -Dtests.seed=DEADBEEF \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.index.TestSortingCodecReaderSoftDeletes
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
