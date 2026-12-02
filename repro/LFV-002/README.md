# Merge doc-values carry-over (#16570) can lose an acknowledged update or close the writer on a duplicate delGen: in 10.6.0 only with the opt-in overlays; on main and branch_11x with any overlays setting until upstream's fix #16988 of 2026-11-30

Finding LFV-002 · Area: index / IndexWriter merge · Priority: medium · Impact: data corruption · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-002.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-002.html)

AI-assisted finding, confirmed by automated checks. Upstream status: Fixed, by Jim Ferenczi (jimczi; Lucene PMC; PR #16988, merged by them on 2026-11-30; their cherry-picks to branch_11x (3d3919765f8e) and to branch_10_6 (0804e22a8752) were committed the same day) on 2026-11-30 (https://github.com/apache/lucene/pull/16988). Jim Ferenczi (jimczi) fixed it in PR #16988, opened on 2026-11-06. It changes one expression in IndexWriter's merge carry-over of doc-values updates read from disk: where a residual update exists, the delGen of the carried-over value is now min(minResidual - 1, completedDelGen), the lower of the smallest residual generation minus one and the last completed generation, in place of minResidual - 1. It also adds a test class, TestMergeDocValuesCarryOverRace, which differs from this finding's minimal test of the same name in the method name, one added setting (setMaxDocValuesOverlays(16)), a lambda parameter name and comments. The author merged the pull request into main on 2026-11-30 as 82539d50db90; the author's cherry-picks to branch_11x, 3d3919765f8e, and to branch_10_6, 0804e22a8752, were committed the same day. From our runs of 2026-11-30, each with and without assertions: this finding's test passes on main 82539d50db90 and b2ee33a102f1 and on branch_11x 3d3919765f8e, as published and with setMaxDocValuesOverlays(0), (1) or (8) added, and fails in each of these four forms on the commits before the fix (main 9e9140c43b08, branch_11x bc20ad4e7963); on branch_10_6 it passes with (1) and with (8) at 0804e22a8752 and fails with them at 451a69c1d4a6, the commit before, as it does on the 10.6.0 release; as published and with (0) it passes on all three. This site files nothing upstream.

Fixed upstream: [#16988](https://github.com/apache/lucene/pull/16988) (commit [82539d50db90](https://github.com/apache/lucene/commit/82539d50db90068023984ba00574fb78071d1fc6)), merged 2026-11-30; also on branch_11x ([3d3919765f8e](https://github.com/apache/lucene/commit/3d3919765f8e)) and branch_10_6 ([0804e22a8752](https://github.com/apache/lucene/commit/0804e22a8752)).

## What it shows

While a merge runs, a document in a merging segment gets an older doc-values update that is still being applied and a newer update to the same segment and field that finishes first. You expect the newest value to win on the merged segment. Instead the merge gives the carried-over on-disk value a delGen at or above the in-flight packet's, so the older value silently wins and survives commit and reopen, or, with assertions on and equal gens, a duplicate-delGen assertion closes the writer and discards uncommitted changes. Where: the 10.6.0 release, only with the opt-in setMaxDocValuesOverlays(n &gt; 0), and main and branch_11x, with any overlays setting, until upstream's fix #16988 of 2026-11-30; on builds of main 82539d50db90 and of branch_11x 3d3919765f8e, and of branch_10_6 0804e22a8752 with setMaxDocValuesOverlays(8), the newest value wins and the writer stays open (runs of 2026-11-30, with assertions on and off).

The test shows that during a merge, a doc-values update whose packet is still being applied loses to an older value carried over from disk, when a newer packet on the same segment and field finishes first (#16570 carry-over path).

## Expected vs actual

Expected the k0 document's last update `n=2` after the merge, commit and reopen; actual: the older `n=1` (`expected:<2> but was:<1>`), with `-ea` and `-da`.

## Files

- [src/org/apache/lucene/index/TestMergeDocValuesCarryOverRace.java](src/org/apache/lucene/index/TestMergeDocValuesCarryOverRace.java) (JUnit test)

## Run it

- Tested on Lucene main 2cf3f5776d9e (a commit of 2026-11-19): reproduced, with assertions on and off.
- Tested on Lucene branch_11x 75eea467ac52 (a commit of 2026-11-19): reproduced, with assertions on and off (set V=11.0.0-SNAPSHOT).
- Tested on Lucene main 645d4fe14a20 (a commit of 2026-10-28): reproduced (set V=11.0.0-SNAPSHOT: a build of this commit has 11.0.0-SNAPSHOT jars).
- Tested on Lucene main 82539d50db90 (a commit of 2026-11-30): the test passes, with assertions on and off (run on 2026-11-30): this commit is upstream's fix #16988.
- Tested on Lucene branch_11x 3d3919765f8e (a commit of 2026-11-30): the test passes, with assertions on and off (run on 2026-11-30; set V=11.0.0-SNAPSHOT): the cherry-pick of the fix to branch_11x.
- Recorded outcome of run 1 on Lucene main 645d4fe14a20: 1 test(s) run, 1 failed.
- Upstream fixed this finding: #16988 was merged into main on 2026-11-30 as 82539d50db90, and its cherry-picks to branch_11x, 3d3919765f8e, and to branch_10_6, 0804e22a8752, were committed the same day (see Fixed upstream above). On builds with the fix the test passes: on builds of main 82539d50db90 (V as printed) and of branch_11x 3d3919765f8e (set V=11.0.0-SNAPSHOT) the class reports 1 test found and 1 successful. To see the finding, run the commands on a build without the fix: on builds of main 9e9140c43b08 (V as printed) and of branch_11x bc20ad4e7963 (V=11.0.0-SNAPSHOT), the commits before the fix and before the cherry-pick, the class reports 1 test found and 1 failed, with 'expected:&lt;2&gt; but was:&lt;1&gt;'. Each of these runs, made on 2026-11-30, gave the same result with and without assertions. The test leaves maxDocValuesOverlays at its default: 8 on main and on branch_11x, 0 (off) in 10.6.0. So the 10.6.0 release needs one more line: with the three 10.6.0 jars from Maven Central (org.apache.lucene: lucene-core, lucene-codecs and lucene-test-framework) in place of the three $LUCENE jars and V=10.6.0 the test as shipped passes; with one line added after new IndexWriterConfig(), .setMaxDocValuesOverlays(1), it fails there with the same message (runs of 2026-11-19 and of 2026-11-30, with assertions on and off). With that line the test also fails on a build of branch_10_6 451a69c1d4a6, the commit before the cherry-pick, and passes on a build of branch_10_6 0804e22a8752 (V=10.6.1-SNAPSHOT; runs of 2026-11-30). Before the fix the test also failed on main and on branch_11x with .setMaxDocValuesOverlays(0) (runs of 2026-11-19 on main 2cf3f5776d9e and on branch_11x 75eea467ac52). The commits with the fix hold upstream's own test class of the same name, lucene/core/src/test/org/apache/lucene/index/TestMergeDocValuesCarryOverRace.java: the commands below compile the copy of this folder and do not read that file; for the Gradle alternative, this folder's file has that same path in the checkout. The test pins the race with latches: a failing run shows the outcome of that schedule, not how often a workload meets it.
- This finding was re-run on Lucene main a20960887bdb on 2026-11-30: it no longer reproduces there.
- How to read the outcome: a failing test is the finding reproducing: the test ends with java.lang.AssertionError: expected:&lt;2&gt; but was:&lt;1&gt;; on the builds with upstream's fix that the note names, the test passes.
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
     execute --select-class org.apache.lucene.index.TestMergeDocValuesCarryOverRace
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
