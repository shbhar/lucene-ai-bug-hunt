# A MemoryIndex built without offsets (what new MemoryIndex() builds) returns 0 from startOffset() and endOffset() of its postings enums where PostingsEnum's javadoc says -1 'if offsets were not indexed' and an IndexWriter index of the same text, with positions and without offsets, returns -1: the two getters return fields that are assigned only when offsets are stored (each of the 130 releases from 4.1.0 to 10.6.0 that were run, branch_11x and main; 4.0.0 returned -1; known outside Lucene)

Finding LFV-1545 · Area: memory / MemoryIndex: the postings of its reader (MemoryPostingsEnum.startOffset and endOffset on an index built without offsets; the same values through Weight.matches) · Priority: low · Impact: minor · Novelty: known outside Lucene

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-1545.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-1545.html)

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

You build a MemoryIndex with its no-argument constructor, new MemoryIndex(), which does not store offsets, add the text 'alpha beta' to a field and read the postings of 'beta' from the index's reader, asking for offsets (PostingsEnum.OFFSETS). You expect startOffset() and endOffset() to return -1: PostingsEnum documents 'or -1 if offsets were not indexed', and an IndexWriter index of the same one-document text, with positions and without offsets, returns -1. Instead both return 0, a valid offset that reads as an empty span at the start of the text, because the enum keeps the two offsets in int fields that are assigned only when the MemoryIndex stores offsets and the getters return the fields as they are; Terms.hasOffsets() of the same reader correctly returns false, and the same 0 and 0 come out of MatchesIterator for a TermQuery. Not new in 11: each of the 130 releases from 4.1.0 to 10.6.0 that were run does it, and 4.0.0 returned -1.

## Expected vs actual

- Expected: `startOffset()` and `endOffset()` return -1 and -1 for `beta`, as `PostingsEnum` documents for a field without offsets and as an IndexWriter index of the same text answers.
- Actual: Both return 0, and the test's own comparison fails with `expected:<startOffset=[-1 endOffset=-1]> but was:<startOffset=[0 endOffset=0]>` at line 19. Nothing throws, with assertions on and off.

## Files

- [src/org/apache/lucene/index/memory/TestMemoryIndexOffsetsNotStored.java](src/org/apache/lucene/index/memory/TestMemoryIndexOffsetsNotStored.java) (JUnit test)

## Run it

- Tested on Lucene main a20960887bdb (a commit of 2026-11-30): reproduced, with assertions on and off.
- Tested on Lucene main 7222b403987a (a commit of 2026-12-01): reproduced, with assertions on and off.
- Tested on Lucene branch_11x cef0e22733b2 (a commit of 2026-12-01): reproduced, with assertions on and off (11.0.0-SNAPSHOT).
- Tested on Lucene 10.6.0 (4ae946e5a9b9) (a commit of 2026-10-26): reproduced, with assertions on and off, on the 10.6.0 release jars, which are built from this commit (the tag releases/lucene/10.6.0).
- Not new in 11.0: the test fails the same way with the 10.6.0 release jars, on a build of branch_11x (cef0e22733b2) and on Lucene main (a20960887bdb and 7222b403987a), with and without assertions (runs of 2026-12-01). What the test does: it builds new MemoryIndex(), which stores no offsets, adds the text 'alpha beta' to the field f, reads the postings of 'beta' from the index's reader with PostingsEnum.OFFSETS and compares startOffset() and endOffset() with -1 and -1, the value that PostingsEnum documents for offsets that were not indexed; both return 0, so the test's one comparison fails, with the message that 'Expected vs actual' above gives. The test draws no random value of its own (its MockAnalyzer takes the test framework's random source, and its tokens do not depend on it); the test framework draws its environment from the seed, and the outcome was the same under the two seeds of these runs (DEADBEEF and 66A0872). The block below runs it without assertions; for a run with assertions put -ea -esa -Dtests.asserts=true in place of -da -dsa -Dtests.asserts=false. A branch_11x checkout builds 11.0.0-SNAPSHOT jars, so set V=11.0.0-SNAPSHOT there; for the release, set V=10.6.0 and use the four 10.6.0 jars from Maven Central (org.apache.lucene: lucene-core, lucene-codecs, lucene-test-framework, lucene-memory) in place of the four $LUCENE jars. For the Gradle alternative at the end of this page the module is lucene/memory: with the test copied to lucene/memory/src/test/org/apache/lucene/index/memory/ it reports 1 test completed, 1 failed, with the same message, on main a20960887bdb, with -Ptests.asserts=true and with -Ptests.asserts=false (run on 2026-12-01).
- This finding was re-run on Lucene main 141dd7d501be on 2026-12-03: still reproduces.
- How to read the outcome: a failing test is the finding reproducing (the failure message states expected against actual, or names the exception that was thrown).
- Seeds: a rerun with the same seed replays the same random choices. Assertions off (-da -dsa -Dtests.asserts=false) is the production-like setting.

```bash
# Lucene checkout at the tested commit, built with: ./gradlew --no-daemon assemble   (JDK 25)
LUCENE=/path/to/lucene; V=12.0.0-SNAPSHOT
CP=$LUCENE/lucene/core/build/libs/lucene-core-$V.jar
CP=$CP:$LUCENE/lucene/codecs/build/libs/lucene-codecs-$V.jar
CP=$CP:$LUCENE/lucene/test-framework/build/libs/lucene-test-framework-$V.jar
CP=$CP:$LUCENE/lucene/memory/build/libs/lucene-memory-$V.jar
CP=$CP:randomizedtesting-runner-2.9.2.jar:junit-4.13.2.jar:hamcrest-3.0.jar   # test-framework dependencies (Maven Central)
CP=$CP:junit-platform-console-standalone-6.1.3.jar   # JUnit Platform console launcher (Maven Central)

javac -d classes -cp "$CP" $(find src -name '*.java')

# run 1: assertions off (production-like), seed DEADBEEF
java -da -dsa -Dtests.asserts=false --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -Dtests.seed=DEADBEEF \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.index.memory.TestMemoryIndexOffsetsNotStored
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Files shown on the finding page

- [TestMemoryIndexOffsetsNotStored.java](TestMemoryIndexOffsetsNotStored.java)

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
