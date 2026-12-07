# SecondPassGroupingCollector and GroupReducer never call LeafCollector#finish on the per-group leaf collectors, so a custom GroupReducer whose collector does its per-segment work in finish (for example a stock FacetsCollector per group) silently sees no documents

Finding LFV-880 · Area: grouping / GroupReducer and SecondPassGroupingCollector (second-pass per-group collectors) · Priority: low · Impact: silent wrong results · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-880.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-880.html)

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

You write a GroupReducer that gives each group its own FacetsCollector (or any collector that compiles a segment's results in LeafCollector#finish), run it through SecondPassGroupingCollector, and expect each group's collector to see the documents of its group, as GroupReducer's javadoc says and as a plain IndexSearcher search would give. Instead every group's FacetsCollector reports no documents, with no error: GroupReducer.setNextReader replaces each group's leaf collector on every segment without calling finish() on the previous one, GroupReducer has no finish hook, and SecondPassGroupingCollector does not override finish(), so IndexSearcher's per-leaf finish() reaches only the outer collector. In the repro 5 documents in 2 segments are routed to groups a (3) and b (2), yet both groups report 0 hits; with assertions enabled FacetsCollector throws AssertionError on the second segment instead.

The test shows that a custom GroupReducer whose per-group collector is a stock FacetsCollector sees no hits, because SecondPassGroupingCollector/GroupReducer never call LeafCollector#finish on the per-group leaf collectors.

## Expected vs actual

Expected: group "a"'s FacetsCollector reports 1 hit (1 doc, 1 segment, 1 group). Actual: 0 (`expected:<1> but was:<0>`), with -ea and -da.

## Files

- [src/org/apache/lucene/search/grouping/TestGroupReducerFinish.java](src/org/apache/lucene/search/grouping/TestGroupReducerFinish.java) (JUnit test)

## Run it

- Tested on Lucene main f794ff5a505c (a commit of 2026-11-06): still reproduces.
- Tested on Lucene main 645d4fe14a20 (a commit of 2026-10-28): reproduced.
- On Lucene main since #16805 (e0a3a951e7e, merged 2026-11-09) the test needs a small adaptation, because #16805 removed IndexSearcher.search(Query, Collector) on main. Its backport to branch_11x (#17095, merged on 2026-12-03 as 2762eafc083e) did not carry the removal: branch_11x declared the method at 9d2b5a15427a (read on 2026-11-17) and at 2762eafc083e (read on 2026-12-03), and as shipped the test fails on a build of 2762eafc083e, 1 of 1 with and without assertions (run on 2026-12-03). Not new in 11.0: as shipped the test fails the same way with the 10.6.0 release jars, with and without assertions (run on 2026-12-03). The adaptation: the search call on line 56 passes its SecondPassGroupingCollector through a CollectorManager whose newCollector() returns that collector and whose reduce() returns null. So adapted, the test fails 1 of 1, with and without assertions, on main 781025d6fe32 (2026-11-13) and on main 9965d34e3c77 (2026-11-16). Later on 2026-12-03, #17113 (merged into branch_11x as b755612745be) removed IndexSearcher.search(Query, Collector) from branch_11x too: on a build of branch_11x 94566db3c915 the test as shipped stops at javac with one error, for the search call, and with the same adaptation it fails 1 of 1, with and without assertions (run on 2026-12-04).
- This finding was re-run on Lucene main 5371f3ea2d84 on 2026-12-06: still reproduces (the repro adapted to an API change on this commit).
- How to read the outcome: a failing test is the finding reproducing (the failure message states expected against actual, or names the exception that was thrown).
- Seeds: a rerun with the same seed replays the same random choices. Assertions off (-da -dsa -Dtests.asserts=false) is the production-like setting.

```bash
# Lucene checkout at the tested commit, built with: ./gradlew --no-daemon assemble   (JDK 25)
LUCENE=/path/to/lucene; V=12.0.0-SNAPSHOT
CP=$LUCENE/lucene/core/build/libs/lucene-core-$V.jar
CP=$CP:$LUCENE/lucene/codecs/build/libs/lucene-codecs-$V.jar
CP=$CP:$LUCENE/lucene/test-framework/build/libs/lucene-test-framework-$V.jar
CP=$CP:$LUCENE/lucene/facet/build/libs/lucene-facet-$V.jar
CP=$CP:$LUCENE/lucene/grouping/build/libs/lucene-grouping-$V.jar
CP=$CP:$LUCENE/lucene/queries/build/libs/lucene-queries-$V.jar
CP=$CP:randomizedtesting-runner-2.9.2.jar:junit-4.13.2.jar:hamcrest-3.0.jar   # test-framework dependencies (Maven Central)
CP=$CP:junit-platform-console-standalone-6.1.3.jar   # JUnit Platform console launcher (Maven Central)

javac -d classes -cp "$CP" $(find src -name '*.java')

# run 1: assertions on, seed DEADBEEF
java -ea -esa --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -Dtests.seed=DEADBEEF \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.search.grouping.TestGroupReducerFinish
```

The module(s) facet also need their third-party runtime jars; `./gradlew -p lucene/<module> dependencies` lists them.

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
