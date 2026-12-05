# CachingCollector#replay (and CachingCollectorManager#replay) lets a CollectionTerminatedException from the second-pass collector escape to the caller instead of ending only that leaf as IndexSearcher does, so replaying into an early-terminating collector, such as a TopFieldCollector sorted by the index sort, throws

Finding LFV-154 · Area: search / CachingCollector replay (CachingCollector, CachingCollectorManager) · Priority: low · Impact: crash · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-154.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-154.html)

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

You run a query once through a CachingCollector (or CachingCollectorManager) and then replay the cached hits into a second-pass collector, expecting the same result as running that collector through IndexSearcher. When the second-pass collector stops a segment early by throwing CollectionTerminatedException, which is how LeafCollector#collect documents early termination and what a stock TopFieldCollector sorted by the index sort does once a segment has more than 1000 hits, IndexSearcher simply moves on to the next segment, but replay lets the exception escape to the caller, without a stack trace. Catching it around replay is no workaround: the later segments are never replayed, so in the repro the top 10 come back as [1000..1009] instead of [0..9].

The test shows that `CachingCollector#replay` lets a `CollectionTerminatedException` thrown by the second-pass collector's `collect` (the documented per-leaf stop signal) escape to the caller.

## Expected vs actual

Expected: replay ends that leaf and returns, as `IndexSearcher.search` does. Actual: the exception escapes `replay`, with -ea and -da.

## Files

- [src/org/apache/lucene/search/TestCachingCollectorReplayTerminatedLeaf.java](src/org/apache/lucene/search/TestCachingCollectorReplayTerminatedLeaf.java) (JUnit test)

## Run it

- Tested on Lucene main f794ff5a505c (a commit of 2026-11-06): still reproduces.
- Tested on Lucene main 645d4fe14a20 (a commit of 2026-10-28): reproduced.
- Recorded outcome of run 1 on Lucene main 645d4fe14a20: 1 test(s) run, 1 failed.
- On Lucene main since #16805 (e0a3a951e7e, merged 2026-11-09) the test needs a small adaptation, because #16805 removed IndexSearcher.search(Query, Collector) on main. Its backport to branch_11x (#17095, merged on 2026-12-03 as 2762eafc083e) did not carry the removal: branch_11x declared the method at 9d2b5a15427a (read on 2026-11-17) and at 2762eafc083e (read on 2026-12-03), and as shipped the test fails on a build of 2762eafc083e, 1 of 1 with and without assertions (run on 2026-12-03). Not new in 11.0: as shipped the test fails the same way with the 10.6.0 release jars, with and without assertions (run on 2026-12-03). The adaptation: on line 37, pass cache through a CollectorManager whose newCollector() returns cache and whose reduce() returns null. So adapted, the test fails 1 of 1, with and without assertions, on main 781025d6fe32 (2026-11-13) and on main 9965d34e3c77 (2026-11-16). Later on 2026-12-03, #17113 (merged into branch_11x as b755612745be) removed IndexSearcher.search(Query, Collector) from branch_11x too: on a build of branch_11x 94566db3c915 the test as shipped stops at javac with one error, for the search call, and with the same adaptation it fails 1 of 1, with and without assertions (run on 2026-12-04).
- This finding was re-run on Lucene main 141dd7d501be on 2026-12-03: still reproduces (the repro adapted to an API change on this commit).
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
     execute --select-class org.apache.lucene.search.TestCachingCollectorReplayTerminatedLeaf
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
