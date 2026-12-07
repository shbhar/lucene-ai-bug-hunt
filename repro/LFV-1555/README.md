# Latent: the doc-values cursor that BlockJoinSelector.wrap returns can pass over a child's value when advance(target &gt; 0) is the first call on it, so the parent can get a wrong minimum or maximum (run: one block [child 0: 1, child 1: 5, parent 2], MIN: advance(1) stops at parent 2 with the value 5, nextDoc() with 1); block-join sorting reads the cursor with advanceExact() and was not affected in what was run: in the releases 7.0.0 to 10.6.0; on main and branch_11x until upstream's fix #17096 of 2026-12-03

Finding LFV-1555 · Area: join / block-join value selection (BlockJoinSelector.wrap and its cursor ToParentDocValues) · Priority: low · Impact: minor · Novelty: known outside Lucene

AI-assisted finding, confirmed by automated checks. Upstream status: Fixed, by HoustonPutman (PR #17096) on 2026-12-03 (https://github.com/apache/lucene/pull/17096). PR #17096 ('Fix ToParentBlockJoinSortField child missing value handling', by HoustonPutman, opened on 2026-11-30) was merged into main on 2026-12-03 as 5751975bba64 and picked onto branch_11x as 56d2f039f160 the same day; main and branch_11x have the change when read on 2026-12-04. It rewrites ToParentDocValues.java, the class of this finding's cursor: in the merged commit nextDoc() is advance(docID + 1), and advance() moves the child iterator only when it stands before the first child of the target's block, so a first call no longer steps the child iterator a second time. From our runs of 2026-12-03, each with and without assertions: this finding's test passes on main 5751975bba64 and 141dd7d501be and on branch_11x 56d2f039f160 and 94566db3c915, and it fails on main 489908fc2f30 and on branch_11x 2762eafc083e, the commits before the change. This site files nothing upstream.

Fixed upstream: [#17096](https://github.com/apache/lucene/pull/17096) (commit [5751975bba64](https://github.com/apache/lucene/commit/5751975bba64fb3b7183a9598097aff0627bb73d)), merged 2026-12-03; also on branch_11x ([56d2f039f160](https://github.com/apache/lucene/commit/56d2f039f160)) and branch_10_6 ([e9bf7d4ff571](https://github.com/apache/lucene/commit/e9bf7d4ff571)).

## What it shows

You wrap a child field's doc values with BlockJoinSelector.wrap(values, MIN, parents, children) for one block [child 0: price 1, child 1: price 5, parent 2] and make advance(1) the first call on the returned NumericDocValues; you expect it to stop at parent 2 with longValue() 1, which is what nextDoc(), advance(0) and advanceExact(2) give, each on a fresh cursor over the same block. Instead, on a build with the defect, it stops at parent 2 with the value 5, silently, with assertions on and off: advance() has already put the child iterator on child 0, and the nextDoc() it then calls steps the child iterator once more because the parent cursor is still at -1, so child 0 never reaches the selection. It is latent: BlockJoinSelector is a public class tagged @lucene.internal, and block-join sorting through ToParentBlockJoinSortField, its one caller in Lucene's main sources, reads the cursor with advanceExact() (0 advance() and 0 nextDoc() calls on the cursor in 206,928 sorted searches on branch_11x f1b0f8e7c687 with assertions off), so sorting was not affected in what was run; it is not new in 11.0 (the same call fails the same way on the 10.6.0 and the 7.0.0 release jars). Where: the releases 7.0.0 to 10.6.0, and main and branch_11x until upstream's fix #17096 of 2026-12-03, which rewrote the cursor's nextDoc() and advance() so that the child iterator is not stepped a second time; on builds of main 5751975bba64 and of branch_11x 56d2f039f160 the first-call advance(1) stops at parent 2 with the value 1 (runs of 2026-12-03, with assertions on and off).

## Expected vs actual

- Expected: You expect it to stop at parent 2 with longValue() 1, which is what nextDoc(), advance(0) and advanceExact(2) give, each on a fresh cursor over the same block.
- Actual: On a build with the defect, it stops at parent 2 with the value 5, silently, with assertions on and off: advance() has already put the child iterator on child 0, and the nextDoc() it then calls steps the child iterator once more because the parent cursor is still at -1, so child 0 never reaches the selection.

## Files

- [src/org/apache/lucene/search/join/TestBlockJoinSelectorFirstAdvance.java](src/org/apache/lucene/search/join/TestBlockJoinSelectorFirstAdvance.java) (JUnit test)

## Run it

- Tested on Lucene branch_11x 56d2f039f160 (a commit of 2026-12-03): the test passes, with assertions on and off (run on 2026-12-03; V as printed): the pick of upstream's fix #17096 onto branch_11x.
- Tested on Lucene branch_11x 2762eafc083e (a commit of 2026-12-03): reproduced, with assertions on and off (run on 2026-12-03; V as printed): the commit of branch_11x before that pick.
- Tested on Lucene main 5751975bba64 (a commit of 2026-12-03): the test passes, with assertions on and off (run on 2026-12-03; set V=12.0.0-SNAPSHOT): this commit is upstream's fix #17096.
- Tested on Lucene main 489908fc2f30 (a commit of 2026-12-03): reproduced, with assertions on and off (run on 2026-12-03; set V=12.0.0-SNAPSHOT): the commit of main before upstream's fix.
- Upstream fixed this finding: #17096 was merged into main on 2026-12-03 as 5751975bba64 and picked onto branch_11x as 56d2f039f160 and onto branch_10_6 as e9bf7d4ff571 the same day (see Fixed upstream above). On builds of main 5751975bba64 and 141dd7d501be (set V=12.0.0-SNAPSHOT) and of branch_11x 56d2f039f160 and 94566db3c915 (V as printed: a branch_11x checkout builds 11.0.0-SNAPSHOT jars) the class reports 1 test found and 1 successful. To see the finding, run the commands on a build without the fix: on builds of main 489908fc2f30 (V=12.0.0-SNAPSHOT) and of branch_11x 2762eafc083e (V as printed), the commits before the fix and before its pick, the class reports 1 test found and 1 failed, with 'expected:&lt;1&gt; but was:&lt;5&gt;'. Without a build: put lucene-core-10.6.0.jar, lucene-codecs-10.6.0.jar, lucene-test-framework-10.6.0.jar, lucene-join-10.6.0.jar and lucene-queries-10.6.0.jar (Maven Central, org.apache.lucene) in place of the five $LUCENE jars and set V=10.6.0; the 10.6.0 release fails the test with the same message. Each of these runs gave the same result with and without assertions (the runs on the builds of 2026-12-03; the release jars again on 2026-12-04).
- This finding was re-run on Lucene main 5371f3ea2d84 on 2026-12-06: it no longer reproduces there; in the commands below, V=12.0.0-SNAPSHOT on a build of main 5371f3ea2d84.
- How to read the outcome: a failing test is the finding reproducing: the test ends with java.lang.AssertionError: expected:&lt;1&gt; but was:&lt;5&gt;; on the builds of main and branch_11x with upstream's fix that the note names, the test passes.
- Seeds: a rerun with the same seed replays the same random choices. Assertions off (-da -dsa -Dtests.asserts=false) is the production-like setting.

```bash
# Lucene checkout at the tested commit, built with: ./gradlew --no-daemon assemble   (JDK 25)
LUCENE=/path/to/lucene; V=11.0.0-SNAPSHOT
CP=$LUCENE/lucene/core/build/libs/lucene-core-$V.jar
CP=$CP:$LUCENE/lucene/codecs/build/libs/lucene-codecs-$V.jar
CP=$CP:$LUCENE/lucene/test-framework/build/libs/lucene-test-framework-$V.jar
CP=$CP:$LUCENE/lucene/join/build/libs/lucene-join-$V.jar
CP=$CP:$LUCENE/lucene/queries/build/libs/lucene-queries-$V.jar
CP=$CP:randomizedtesting-runner-2.9.2.jar:junit-4.13.2.jar:hamcrest-3.0.jar   # test-framework dependencies (Maven Central)
CP=$CP:junit-platform-console-standalone-6.1.3.jar   # JUnit Platform console launcher (Maven Central)

javac -d classes -cp "$CP" $(find src -name '*.java')

# run 1: assertions off (production-like), seed C0FFEE884
java -da -dsa -Dtests.asserts=false --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -Dtests.seed=C0FFEE884 \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.search.join.TestBlockJoinSelectorFirstAdvance
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
