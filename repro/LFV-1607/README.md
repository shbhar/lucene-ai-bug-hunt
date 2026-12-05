# Old behaviour, new sentence: the class javadoc of RandomAccessInput on branch_11x and main (since #17026 of 2026-11-15; in no release when read on 2026-11-28) says 'If any read goes beyond the end of the input, it will throw EOFException', but a positional readShort, readInt or readLong through IndexInput.randomAccessSlice over NIOFSDirectory that starts inside the input and ends beyond it throws IndexOutOfBoundsException (run: each of the 11 such starts on a 100-byte file), as it does on the 10.6.0 release (documentation finding; which side changes is not claimed)

Finding LFV-1607 · Area: store / RandomAccessInput (class javadoc: the end-of-input sentence of #17026) against BufferedIndexInput's positional reads (the random-access views of NIOFSDirectory inputs) · Priority: low · Impact: minor · Novelty: new

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

Old behaviour, new sentence. You take a random-access view of a 100-byte NIOFSDirectory file with IndexInput.randomAccessSlice and call readInt(98), a 4-byte read with 2 bytes left; by the class javadoc of RandomAccessInput on main and branch_11x ('If any read goes beyond the end of the input, it will throw EOFException', added by #17026 on 2026-11-15 and in no release when read on 2026-11-28) you expect an EOFException. Instead the call throws the unchecked IndexOutOfBoundsException, with and without assertions (run on main 82cf7465bb8f and branch_11x cd97de3d3673 on 2026-11-26), exactly as it does on the 10.6.0 release, whose javadoc names no exception: BufferedIndexInput refills its buffer up to the end of the file and then asks the JDK buffer for more bytes than it holds. On the same builds the same call over MMapDirectory throws EOFException, and so does a read over NIOFSDirectory that starts at or behind the end; nothing regressed, no value is returned on the builds that throw, and which side changes, the sentence or the reads, is not claimed.

## Expected vs actual

- Expected: You expect an EOFException.
- Actual: The call throws the unchecked IndexOutOfBoundsException, with and without assertions (run on main 82cf7465bb8f and branch_11x cd97de3d3673 on 2026-11-26), exactly as it does on the 10.6.0 release, whose javadoc names no exception: BufferedIndexInput refills its buffer up to the end of the file and then asks the JDK buffer for more bytes than it holds.

## Files

- [src/org/apache/lucene/store/TestPositionalReadIntAcrossEnd.java](src/org/apache/lucene/store/TestPositionalReadIntAcrossEnd.java) (JUnit test)

## Run it

- Tested on Lucene main 9e9140c43b08 (a commit of 2026-11-27): the test fails, with assertions on and off.
- Tested on Lucene main 82cf7465bb8f (a commit of 2026-11-26): the test fails, with assertions on and off.
- Tested on Lucene branch_11x bc20ad4e7963 (a commit of 2026-11-27): the test fails, with assertions on and off (11.0.0-SNAPSHOT).
- Tested on Lucene 10.6.0 (4ae946e5a9b9) (a commit of 2026-10-26): the test fails the same way, with assertions on and off, on the 10.6.0 release jars, which are built from this commit (the tag releases/lucene/10.6.0); the release's javadoc has no such sentence, so there the failure contradicts nothing.
- Old behaviour, new sentence. Not new in 11.0: the test fails the same way with the 10.6.0 release jars, on a build of branch_11x (bc20ad4e7963) and on a build of Lucene main (9e9140c43b08), with and without assertions. On the two unreleased builds the failure is the finding: the class javadoc of RandomAccessInput there says 'If any read goes beyond the end of the input, it will throw EOFException' (since #17026 of 2026-11-15; in no release when read on 2026-11-28). On 10.6.0 the failing test shows no defect of the release: the javadoc of RandomAccessInput in 10.6.0 names no exception, so the release contradicts no sentence of its own, and nothing regressed. What the test does: it writes a 100-byte file into an NIOFSDirectory, takes a random-access view of it with IndexInput.randomAccessSlice(0, length) and calls readInt(98), a 4-byte read with 2 bytes left, inside expectThrows(EOFException.class, ...). It fails with junit.framework.AssertionFailedError: Unexpected exception type, expected EOFException but got java.lang.IndexOutOfBoundsException. The test has no random() call of its own; the test framework draws its environment from the seed. Which side changes, the sentence or the reads, is not claimed. A branch_11x checkout builds 11.0.0-SNAPSHOT jars, so set V=11.0.0-SNAPSHOT there; for the release, set V=10.6.0 and use the three 10.6.0 jars from Maven Central (org.apache.lucene: lucene-core, lucene-codecs, lucene-test-framework) in place of the three $LUCENE jars. For the Gradle alternative at the end of this page the module is lucene/core: with the test copied to lucene/core/src/test/org/apache/lucene/store/ it reports 1 test completed, 1 failed, with the same message, on main 9e9140c43b08, with -Ptests.asserts=true and with -Ptests.asserts=false (run on 2026-11-28).
- This finding was re-run on Lucene main 141dd7d501be on 2026-12-03: still reproduces.
- How to read the outcome: a failing test shows the behaviour: the run reports 1 test found and 1 test failed, with junit.framework.AssertionFailedError: Unexpected exception type, expected EOFException but got java.lang.IndexOutOfBoundsException; on main and branch_11x that is against the javadoc sentence, and on the 10.6.0 release, whose javadoc has no such sentence, it is against nothing.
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
java -da -dsa -Dtests.asserts=false -Xmx1g --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -Dtests.seed=DEADBEEF \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.store.TestPositionalReadIntAcrossEnd
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
