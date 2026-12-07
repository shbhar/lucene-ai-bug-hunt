# JoinUtil's global-ordinals join with ScoreMode.None and a min or max filter scored every hit 0 instead of 1, so a boost on the join had no effect: on main from #16805 and on branch_11x from its backport of 2026-12-03, until upstream's fix #17117 of 2026-12-03

Finding LFV-1481 · Area: join / JoinUtil global-ordinals join: the score of a ScoreMode.None join that has a min/max filter (GlobalOrdinalsWithScoreQuery, GlobalOrdinalsWithScoreCollectorManager) · Priority: low · Impact: minor · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-1481.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-1481.html)

AI-assisted finding, confirmed by automated checks. Upstream status: Fixed, by javanna (PR #17117) on 2026-12-03 (https://github.com/apache/lucene/pull/17117). javanna fixed it in PR #17117 (opened and merged into main on 2026-12-03 as 141dd7d501be; picked onto branch_11x on the same day as 94566db3c915): the change gives GlobalOrdinalsWithScoreCollectorManager.score() a case for ScoreMode.None that returns 1 and adds a test to TestJoinUtil. The PR's description names #16805 as the change that introduced the defect. The row's test fails on builds of 5751975bba64 and b755612745be, the commits before the fix on main and before its pick on branch_11x, and passes on builds of 141dd7d501be and 94566db3c915, with and without assertions (run on 2026-12-03). This site files nothing upstream.

Fixed upstream: [#17117](https://github.com/apache/lucene/pull/17117) (commit [141dd7d501be](https://github.com/apache/lucene/commit/141dd7d501be51ad3d25f7d614d91c0e7744b531)), merged 2026-12-03; also on branch_11x ([94566db3c915](https://github.com/apache/lucene/commit/94566db3c915)).

## What it shows

You built a global-ordinals join with JoinUtil.createJoinQuery and ScoreMode.None on main or branch_11x before upstream's fix of 2026-12-03 (#17117) and asked for at least two "from" documents (min = 2); one "to" document had two, so it matched, and you expected the hit to score what the same join scores it without the min/max filter: the constant 1 (times any boost), as on 10.6.0 and every earlier release. Instead the hit scored 0.0, on main from #16805 and on branch_11x from its backport of 2026-12-03: the query asked the collector manager for the score, and for ScoreMode.None the manager read an empty score array and returned its unset value 0, while the old 'return 1f;' was still in the file with no caller. The hits and counts stayed right, but a boost on the join had no effect (0 times the boost), explain() reported 0, and a join clause next to other scoring clauses no longer ranked the joined documents higher.

## Expected vs actual

- Expected: Both joins score their one hit the same: 1.0 with and without `min = 2`, as on 10.6.0 and on `branch_11x` before #16805 reached it (at `c7be6707a9e4`, run on 2026-12-03).
- Actual: Before upstream's fix of 2026-12-03 the join with `min = 2` scored the hit 0.0: `expected:<1.0> but was:<0.0>` at line 56, with assertions on and off (main `781025d6fe32`, run on 2026-11-14; main `5751975bba64` and `branch_11x` `b755612745be`, run on 2026-12-03). On builds with the fix, main `141dd7d501be` and `branch_11x` `94566db3c915`, the test passes (run on 2026-12-03).

## Files

- [src/org/apache/lucene/search/join/TestGlobalOrdinalsJoinNoneScoreWithMin.java](src/org/apache/lucene/search/join/TestGlobalOrdinalsJoinNoneScoreWithMin.java) (JUnit test)

## Run it

- Tested on Lucene main 781025d6fe32 (a commit of 2026-11-13): reproduced.
- What the test does: it indexes one "to" document and two "from" documents that share one join value and compares the score of the ScoreMode.None join with min = 2 with the score of the same join without a min/max filter. On a build with the defect it fails because the filtered join scores 0.0 where the unfiltered join scores 1.0. The effects on a boost, on explain() and on ranking named above follow from that score and are not part of this test. The test shows the defect on main from e0a3a951e7ef (#16805) to 5751975bba64 and on branch_11x from 2762eafc083e (the backport of #16805) to b755612745be: on builds of 5751975bba64 and of 2762eafc083e it failed as described, with assertions on and off (run on 2026-12-03). Since upstream's fix #17117 of 2026-12-03 it passes: on builds of main 141dd7d501be and of branch_11x 94566db3c915, as on the 10.6.0 release and on a build of branch_11x c7be6707a9e4, the commit before the backport, with assertions on and off (run on 2026-12-03).
- This finding was re-run on Lucene main 5371f3ea2d84 on 2026-12-06: it no longer reproduces there.
- How to read the outcome: a failing test is the finding reproducing (the failure message states expected against actual, or names the exception that was thrown).
- Seeds: a rerun with the same seed replays the same random choices. Assertions off (-da -dsa -Dtests.asserts=false) is the production-like setting.

```bash
# Lucene checkout at the tested commit, built with: ./gradlew --no-daemon assemble   (JDK 25)
LUCENE=/path/to/lucene; V=12.0.0-SNAPSHOT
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
     execute --select-class org.apache.lucene.search.join.TestGlobalOrdinalsJoinNoneScoreWithMin
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Files shown on the finding page

- [TestGlobalOrdinalsJoinNoneScoreWithMin.java](TestGlobalOrdinalsJoinNoneScoreWithMin.java)

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
