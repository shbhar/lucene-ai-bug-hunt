# ToParentBlockJoinSortField treats a parent as having a missing child value whenever its block holds any document outside childFilter, even if every document has the sort field: in the releases 10.5.0 to 10.6.0; on main and branch_11x until upstream's fix #17096 of 2026-12-03 (regression in 10.5.0)

Finding LFV-220 · Area: join / ToParentBlockJoinSortField nested sort (ToParentDocValues missing-child count, #15727) · Priority: medium · Impact: silent wrong results · Novelty: known outside Lucene

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-220.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-220.html)

AI-assisted finding, confirmed by automated checks. Upstream status: Fixed, by HoustonPutman (PR #17096) on 2026-12-03 (https://github.com/apache/lucene/pull/17096). PR #17096 ('Fix ToParentBlockJoinSortField child missing value handling', by HoustonPutman, opened on 2026-11-30) was merged into main on 2026-12-03 as 5751975bba64 and picked onto branch_11x as 56d2f039f160 the same day; main and branch_11x have the change when read on 2026-12-04. The merged commit rewrites ToParentDocValues.java so that a parent's children are collected from the child filter alone, and changes ToParentBlockJoinSortField.java, BlockJoinSelector.java, TestBlockJoinSelector.java, TestBlockJoinSorting.java and CHANGES.txt. From our runs of 2026-12-03, each with and without assertions: this finding's test passes on main 5751975bba64 and 141dd7d501be and on branch_11x 56d2f039f160 and 94566db3c915, and it fails on main 489908fc2f30 and on branch_11x 2762eafc083e, the commits before the change. This site files nothing upstream.

Fixed upstream: [#17096](https://github.com/apache/lucene/pull/17096) (commit [5751975bba64](https://github.com/apache/lucene/commit/5751975bba64fb3b7183a9598097aff0627bb73d)), merged 2026-12-03; also on branch_11x ([56d2f039f160](https://github.com/apache/lucene/commit/56d2f039f160)) and branch_10_6 ([e9bf7d4ff571](https://github.com/apache/lucene/commit/e9bf7d4ff571)).

## What it shows

You index blocks with two kinds of non-parent documents, for example P1 = [type:a s=y n=40, type:b s=x n=7, parent P1] and P2 = [type:a s=d n=10, parent P2], and sort the parents of a ToParentBlockJoinQuery with new ToParentBlockJoinSortField("s", STRING, false, parents, childFilter type:a), expecting 'P2=d P1=y', which is what Lucene 10.4.0 returns. Instead 10.5.0 to 10.6.0 return 'P1=null P2=d', sorting P1 as if it had a child without the field although every document in both blocks has it, and a LONG sort with childMissingValue=0 gives 'P1=0 P2=10' instead of 'P2=10 P1=40'. The cause is that ToParentDocValues decides whether some child lacks a value by comparing the number of childFilter documents that have a value with the number of all documents in the block, so any document outside childFilter, with or without the field, forces the missing value. Where: the releases 10.5.0 to 10.6.0, and main and branch_11x until upstream's fix #17096 of 2026-12-03, which collects a parent's children from the child filter alone; on builds of main 5751975bba64 and 141dd7d501be both sorts return the expected order, and on a build of branch_11x 56d2f039f160 the STRING sort does (runs of 2026-12-03, with assertions on and off).

The test shows that on the releases from 10.5.0 to 10.6.0, and on main and branch_11x before upstream's fix #17096 of 2026-12-03, `ToParentBlockJoinSortField` (STRING, ascending, childFilter `type:a`) sorts parent P1 as if it had a child without a value only because its block also holds a `type:b` sibling outside childFilter, although every document has the sort field.

## Expected vs actual

Expected `P2=d P1=y` (MIN over the type:a children, as on 10.4.0); actual on a build without the fix: `P1=null P2=d`, with `-ea` and `-da`.

## Files

- [src/org/apache/lucene/search/join/TestBlockJoinSortFilteredOutSibling.java](src/org/apache/lucene/search/join/TestBlockJoinSortFilteredOutSibling.java) (JUnit test)

## Run it

- Tested on Lucene main 645d4fe14a20 (a commit of 2026-10-28): reproduced.
- Recorded outcome of run 1 on Lucene main 645d4fe14a20: 1 test(s) run, 1 failed.
- Upstream fixed this finding: #17096 was merged into main on 2026-12-03 as 5751975bba64 and picked onto branch_11x as 56d2f039f160 and onto branch_10_6 as e9bf7d4ff571 the same day (see Fixed upstream above). On builds of main 5751975bba64 and 141dd7d501be (set V=12.0.0-SNAPSHOT) and of branch_11x 56d2f039f160 and 94566db3c915 (V as printed) the class reports 1 test found and 1 successful. To see the finding, run the commands on a build without the fix: on builds of main 489908fc2f30 (V=12.0.0-SNAPSHOT) and of branch_11x 2762eafc083e (V as printed), the commits before the fix and before its pick, the class reports 1 test found and 1 failed, with 'expected:&lt;P[2=d P1=y]&gt; but was:&lt;P[1=null P2=d]&gt;'. Without a build: put lucene-core-10.6.0.jar, lucene-codecs-10.6.0.jar, lucene-test-framework-10.6.0.jar, lucene-join-10.6.0.jar and lucene-queries-10.6.0.jar (Maven Central, org.apache.lucene) in place of the five $LUCENE jars and set V=10.6.0; the 10.6.0 release fails the test with the same message. Each of these runs gave the same result with and without assertions (the runs on the builds of 2026-12-03; the release jars again on 2026-12-04).
- This finding was re-run on Lucene main 5371f3ea2d84 on 2026-12-06: it no longer reproduces there; in the commands below, V=12.0.0-SNAPSHOT on a build of main 5371f3ea2d84.
- How to read the outcome: a failing test is the finding reproducing: the test ends with org.junit.ComparisonFailure: expected:&lt;P[2=d P1=y]&gt; but was:&lt;P[1=null P2=d]&gt;; on the builds of main and branch_11x with upstream's fix that the note names, the test passes.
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

# run 1: assertions on, seed DEADBEEF
java -ea -esa --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -Dtests.seed=DEADBEEF \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.search.join.TestBlockJoinSortFilteredOutSibling
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
