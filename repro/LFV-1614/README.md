# A merge whose postings read fails in PostingsEnum.nextDoc() can throw a plain RuntimeException instead of the IOException: MappingMultiPostingsEnum's per-segment sub catches the IOException and rethrows it as RuntimeException, although the DocIDMerger.Sub.nextDoc() it overrides declares IOException since 7.0.0; shown for IndexWriter.addIndexes(CodecReader...) and for forceMerge under SerialMergeScheduler (the 10.6.0 release, branch_11x and main; the wrap was questioned in the review of 2016 and kept then, for a reason that ended with 7.0.0)

Finding LFV-1614 · Area: core / index: merging of postings (MappingMultiPostingsEnum over DocIDMerger, the postings view that FieldsConsumer.merge hands to a postings format; reached from IndexWriter.addIndexes(CodecReader...) and from merges) · Priority: low · Impact: minor · Novelty: known upstream

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

You add the segments of another index with IndexWriter.addIndexes(CodecReader...) (or run forceMerge under SerialMergeScheduler), and while the merge reads the postings of a source segment, PostingsEnum.nextDoc() fails with an IOException. You expect that IOException: the javadoc of addIndexes(CodecReader...) and of forceMerge names IOException for a low-level I/O error, addIndexes rethrows the merge's exception as it is, and the method that makes the read, DocIDMerger.Sub.nextDoc(), declares IOException since 7.0.0. Instead the call can throw a plain java.lang.RuntimeException with the IOException as its cause, because MappingMultiPostingsEnum's per-segment sub still catches the IOException and rethrows it: a wrap that was questioned in the review of 2016 and kept on purpose then, because the overridden method could not declare the exception at that time. A catch (IOException) around the call misses it, while the same IOException from freq() of the same postings reaches the caller as itself (run); the call still fails loudly, the cause is kept, no result is wrong and no data is lost.

## Expected vs actual

- Expected: You expect that IOException: the javadoc of addIndexes(CodecReader...) and of forceMerge names IOException for a low-level I/O error, addIndexes rethrows the merge's exception as it is, and the method that makes the read, DocIDMerger.Sub.nextDoc(), declares IOException since 7.0.0.
- Actual: The call can throw a plain java.lang.RuntimeException with the IOException as its cause, because MappingMultiPostingsEnum's per-segment sub still catches the IOException and rethrows it: a wrap that was questioned in the review of 2016 and kept on purpose then, because the overridden method could not declare the exception at that time.

## Files

- [src/org/apache/lucene/index/TestAddIndexesPostingsReadIOException.java](src/org/apache/lucene/index/TestAddIndexesPostingsReadIOException.java) (JUnit test)

## Run it

- Tested on Lucene main a20960887bdb (a commit of 2026-11-30): reproduced, with assertions on and off.
- Tested on Lucene main 7222b403987a (a commit of 2026-12-01): reproduced, with assertions on and off.
- Tested on Lucene branch_11x cef0e22733b2 (a commit of 2026-12-01): reproduced, with assertions on and off (11.0.0-SNAPSHOT).
- Tested on Lucene 10.6.0 (4ae946e5a9b9) (a commit of 2026-10-26): reproduced, with assertions on and off, on the 10.6.0 release jars, which are built from this commit (the tag releases/lucene/10.6.0).
- Not new in 11.0: the test fails the same way with the 10.6.0 release jars, on a build of branch_11x (cef0e22733b2) and on Lucene main, with and without assertions. What the test does: it indexes one document, opens a reader on that index and wraps its one segment in a FilterLeafReader whose postings throw an IOException from nextDoc(); it then calls IndexWriter.addIndexes(CodecReader...) with that reader on a second writer that uses SerialMergeScheduler, inside expectThrows(IOException.class, ...). The call throws java.lang.RuntimeException with the IOException as its cause, constructed at MappingMultiPostingsEnum$MappingPostingsSub.nextDoc, so the test fails with 'Unexpected exception type, expected IOException but got java.lang.RuntimeException: java.io.IOException: simulated read failure'. The test's input has no randomness; the test framework draws its environment from the seed. The block was run as printed, and with the flags for a run without assertions, on 2026-12-01 on builds of main a20960887bdb and 7222b403987a and of branch_11x cef0e22733b2 and with the 10.6.0, 10.5.2, 10.0.0, 9.12.3 and 9.1.0 release jars: 1 test found, 1 failed, in each run. A branch_11x checkout builds 11.0.0-SNAPSHOT jars, so set V=11.0.0-SNAPSHOT there; for a release, set V to its version (V=10.6.0) and use that release's three jars from Maven Central (org.apache.lucene: lucene-core, lucene-codecs, lucene-test-framework) in place of the three $LUCENE jars.
- This finding was re-run on Lucene main 141dd7d501be on 2026-12-03: still reproduces.
- How to read the outcome: a failing test is the finding reproducing: the run reports 1 test found and 1 test failed, with junit.framework.AssertionFailedError: Unexpected exception type, expected IOException but got java.lang.RuntimeException: java.io.IOException: simulated read failure.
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
java -ea -esa -Xmx1g --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -Dtests.seed=DEADBEEF \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.index.TestAddIndexesPostingsReadIOException
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
