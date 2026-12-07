# An IndexWriter opened from a reader's IndexCommit reports a failed read of that commit as IllegalArgumentException 'the provided reader is stale: its prior commit file "segments_N" is missing from index', although the file is in the index and the reader is not stale: the constructor's catch around SegmentInfos.readCommit takes IOException as a whole (run on the 10.6.0 release, branch_11x and main: an I/O error injected at the open or at a read of the commit file, a commit file without read permission, a commit file with one changed byte; with the injected error, a plain program with the test's steps also on the 104 releases from 5.3.0, the first with the catch, to 10.6.0)

Finding LFV-1617 · Area: core / index: IndexWriter constructor, the branch that opens a writer from a reader's commit (IndexWriterConfig#setIndexCommit(reader.getIndexCommit()); LUCENE-6524) · Priority: low · Impact: minor · Novelty: known outside Lucene

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

You open a DirectoryReader, pass its getIndexCommit() to IndexWriterConfig#setIndexCommit and open an IndexWriter, and while the constructor reads that commit again the read fails with an IOException (an I/O error, a commit file that cannot be read, a damaged commit file), although the commit file is still in the index. You expect that IOException: the constructor declares it and its javadoc names it for 'any other low-level IO error', and in the runs the same failure on a writer opened without a reader's commit arrives as itself (CorruptIndexException for a damaged file). Instead the constructor throws IllegalArgumentException 'the provided reader is stale: its prior commit file "segments_N" is missing from index', because its catch around SegmentInfos.readCommit takes IOException as a whole while its message speaks of one case, a commit file that a later commit deleted; the real exception is kept as the cause (from 9.0.0 on), the call fails either way and nothing is lost, but a catch (IOException) misses it and the message's diagnosis is false.

## Expected vs actual

- Expected: You expect that IOException: the constructor declares it and its javadoc names it for 'any other low-level IO error', and in the runs the same failure on a writer opened without a reader's commit arrives as itself (CorruptIndexException for a damaged file).
- Actual: The constructor throws IllegalArgumentException 'the provided reader is stale: its prior commit file "segments_N" is missing from index', because its catch around SegmentInfos.readCommit takes IOException as a whole while its message speaks of one case, a commit file that a later commit deleted; the real exception is kept as the cause (from 9.0.0 on), the call fails either way and nothing is lost, but a catch (IOException) misses it and the message's diagnosis is false.

## Files

- [src/org/apache/lucene/index/TestIndexWriterFromReaderCommitReadFailure.java](src/org/apache/lucene/index/TestIndexWriterFromReaderCommitReadFailure.java) (JUnit test)

## Run it

- Tested on Lucene main a20960887bdb (a commit of 2026-11-30): reproduced, with assertions on and off.
- Tested on Lucene main 7222b403987a (a commit of 2026-12-01): reproduced, with assertions on and off.
- Tested on Lucene branch_11x cef0e22733b2 (a commit of 2026-12-01): reproduced, with assertions on and off (11.0.0-SNAPSHOT).
- Tested on Lucene 10.6.0 (4ae946e5a9b9) (a commit of 2026-10-26): reproduced, with assertions on and off, on the 10.6.0 release jars, which are built from this commit (the tag releases/lucene/10.6.0).
- Not new in 11.0: the test fails the same way with the 10.6.0 release jars, on a build of branch_11x (cef0e22733b2) and on Lucene main, with and without assertions. What the test does: it makes an empty commit in a heap directory behind a FilterDirectory whose openInput throws an IOException for a commit file while a switch is on, opens a DirectoryReader, passes reader.getIndexCommit() to IndexWriterConfig#setIndexCommit, turns the switch on and opens an IndexWriter inside expectThrows(IOException.class, ...). The constructor throws java.lang.IllegalArgumentException: the provided reader is stale: its prior commit file "segments_1" is missing from index, with the injected IOException as its cause, although the commit file is still in the directory; so the test fails with 'Unexpected exception type, expected IOException but got java.lang.IllegalArgumentException'. The test's input has no randomness; the test framework draws its environment from the seed. The block was run as printed, and with the flags for a run without assertions, on 2026-12-01 on builds of main a20960887bdb and 7222b403987a and of branch_11x cef0e22733b2 and with the 10.6.0, 10.5.2, 9.12.3 and 9.1.0 release jars: 1 test found, 1 failed, in each run. A branch_11x checkout builds 11.0.0-SNAPSHOT jars, so set V=11.0.0-SNAPSHOT there; for a release, set V to its version (V=10.6.0) and use that release's three jars from Maven Central (org.apache.lucene: lucene-core, lucene-codecs, lucene-test-framework) in place of the three $LUCENE jars.
- This finding was re-run on Lucene main 5371f3ea2d84 on 2026-12-06: still reproduces.
- How to read the outcome: a failing test is the finding reproducing: the run reports 1 test found and 1 test failed, with junit.framework.AssertionFailedError: Unexpected exception type, expected IOException but got java.lang.IllegalArgumentException: the provided reader is stale: its prior commit file "segments_1" is missing from index.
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
     execute --select-class org.apache.lucene.index.TestIndexWriterFromReaderCommitReadFailure
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
