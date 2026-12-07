# PositiveScoresOnlyCollector inherits its wrapped collector's scoreMode() and setWeight(), so a wrapped sort-by-field TopFieldCollector or TotalHitCountCollector silently gets the wrong hits or count instead of exactly the hits that score &gt; 0 (score-mode leg since 5.1.0, count leg since 9.3.0)

Finding LFV-900 · Area: core / search collectors (PositiveScoresOnlyCollector; FilterCollector scoreMode and setWeight forwarding; TotalHitCountCollector Weight#count shortcut) · Priority: low · Impact: silent wrong results · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-900.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-900.html)

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

You wrap a collector in PositiveScoresOnlyCollector, whose javadoc says it 'makes sure only documents with scores &gt; 0 are collected' and which Collector's overview says 'wraps any other Collector', and expect the wrapped collector to see exactly the matches that score &gt; 0: in the repro 6 hits for the TermQuery g:y with a TopFieldCollector sorted by a field, and counts 0 for (f:x)^0 and 6 for (g:y)^2 OR (f:x)^0 with a TotalHitCountCollector. Instead the sort-by-field collector receives 0 hits and the counter reports 12 for both queries, because PositiveScoresOnlyCollector, which reads scorer.score() itself, inherits two FilterCollector hooks: scoreMode() reports the wrapped collector's no-score mode, so the search builds scorers without scores and the &gt; 0 test reads placeholder values (0 for TermQuery, so real hits are dropped; a constant positive value for FunctionScoreQuery over MatchAllDocsQuery, so zero-score hits get through), and setWeight() hands the wrapped TotalHitCountCollector the Weight, so it counts whole segments with Weight#count and never goes through the filter. Overriding scoreMode() to return COMPLETE when the wrapped collector needs no scores, and passing on a Weight whose count() returns -1 (or not forwarding setWeight at all), fixes both.

The test shows that PositiveScoresOnlyCollector inherits scoreMode() and setWeight() from FilterCollector, so on a one-document index a wrapped sort-by-field TopFieldCollector loses the positive-score hit and a wrapped TotalHitCountCollector counts the zero-score hit (TestPositiveScoresOnlyCollectorWrapsNoScoreCollector, one test per leg).

## Expected vs actual

Expected: 1 hit for TermQuery f:x sorted by field, count 0 for (f:x)^0; actual: 0 hits (`expected:<1> but was:<0>`) and count 1 (`expected:<0> but was:<1>`), with -ea and -da.

## Files

- [src/org/apache/lucene/search/TestPositiveScoresOnlyCollectorWrapsNoScoreCollector.java](src/org/apache/lucene/search/TestPositiveScoresOnlyCollectorWrapsNoScoreCollector.java) (JUnit test)

## Run it

- Tested on Lucene main f794ff5a505c (a commit of 2026-11-06): still reproduces.
- Tested on Lucene main 645d4fe14a20 (a commit of 2026-10-28): reproduced.
- Recorded outcome of run 1 on Lucene main 645d4fe14a20: 2 test(s) run, 2 failed.
- On Lucene main since #16805 (e0a3a951e7e, merged 2026-11-09) the test needs a small adaptation, because #16805 removed IndexSearcher.search(Query, Collector) on main. Its backport to branch_11x (#17095, merged on 2026-12-03 as 2762eafc083e) did not carry the removal: branch_11x declared the method at 9d2b5a15427a (read on 2026-11-17) and at 2762eafc083e (read on 2026-12-03), and as shipped both tests fail on a build of 2762eafc083e, 2 of 2 with and without assertions (run on 2026-12-03). Not new in 11.0: as shipped both tests fail the same way with the 10.6.0 release jars, with and without assertions (run on 2026-12-03). The adaptation: on line 43, pass the PositiveScoresOnlyCollector through a CollectorManager whose newCollector() returns it and whose reduce() returns null. So adapted, both tests fail (2 of 2), with and without assertions, on main 781025d6fe32 (2026-11-13) and on main 9965d34e3c77 (2026-11-16). Later on 2026-12-03, #17113 (merged into branch_11x as b755612745be) removed IndexSearcher.search(Query, Collector) from branch_11x too: on a build of branch_11x 94566db3c915 the test file as shipped stops at javac with one error, for the search call, and with the same adaptation both tests fail (2 of 2), with and without assertions (run on 2026-12-04).
- This finding was re-run on Lucene main 5371f3ea2d84 on 2026-12-06: still reproduces (the repro adapted to an API change on this commit).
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
     execute --select-class org.apache.lucene.search.TestPositiveScoresOnlyCollectorWrapsNoScoreCollector
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
