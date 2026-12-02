# Sandbox histogram collector drops counts for values near Long.MAX_VALUE

Finding LFV-051 · Area: sandbox / facets · Priority: low · Impact: silent wrong results · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-051.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-051.html)

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

You compute a histogram with the sandbox HistogramCollectorManager over a point field that contains values near Long.MAX_VALUE. You expect every value to be counted in its bucket. Instead leafMax + 1 overflows and counts are dropped; a segment whose maximum is Long.MAX_VALUE loses all its counts, so results depend on the flush/merge layout.

The test shows that the sandbox HistogramCollectorManager's point-tree bulk path drops every count of a segment whose maximum is Long.MAX_VALUE (one LongField doc at Long.MAX_VALUE, width 2, match-all), because leafMax + 1 overflows.

## Expected vs actual

Expected: {4611686018427387903=&gt;1} (the doc in bucket floorDiv(Long.MAX_VALUE, 2), as the doc-values path counts it); actual (-ea and -da): {}.

## Files

- [src/org/apache/lucene/sandbox/facet/plain/histograms/TestHistogramLongMaxValue.java](src/org/apache/lucene/sandbox/facet/plain/histograms/TestHistogramLongMaxValue.java) (JUnit test)

## Run it

- Tested on Lucene main a20960887bdb (a commit of 2026-11-30): still reproduces.
- Tested on Lucene main 645d4fe14a20 (a commit of 2026-10-28): reproduced.
- Recorded outcome of run 1 on Lucene main 645d4fe14a20: 1 test(s) run, 1 failed.
- Not new in 11.0: the test fails the same way with the 10.6.0 release jars, on a build of branch_11x (bc20ad4e7963) and on Lucene main (9e9140c43b08), with and without assertions (run on 2026-11-28); the finding's record lists the releases from 10.3.0 on. What the test does: it indexes one document whose LongField f holds Long.MAX_VALUE, runs a match-all query with the sandbox HistogramCollectorManager("f", 2) and expects the histogram {4611686018427387903=&gt;1}, the document in the bucket of Long.MAX_VALUE / 2. The histogram comes back empty, and the test fails with java.lang.AssertionError: expected:&lt;[4611686018427387903=&gt;1]&gt; but was:&lt;[]&gt;. The test's input has no randomness. A branch_11x checkout builds 11.0.0-SNAPSHOT jars, so set V=11.0.0-SNAPSHOT there; for the release, set V=10.6.0 and use the six 10.6.0 jars from Maven Central (org.apache.lucene: lucene-core, lucene-codecs, lucene-test-framework, lucene-facet, lucene-queries, lucene-sandbox) in place of the six $LUCENE jars; with the release jars a run without assertions needs the three flags -da -dsa -Dtests.asserts=false. For the Gradle alternative at the end of this page the module is lucene/sandbox: with the test copied to lucene/sandbox/src/test/org/apache/lucene/sandbox/facet/plain/histograms/ it reports 1 test completed, 1 failed, with the same message, on main 9e9140c43b08 and on branch_11x bc20ad4e7963, with -Ptests.asserts=true and with -Ptests.asserts=false.
- How to read the outcome: a failing test is the finding reproducing (the failure message states expected against actual, or names the exception that was thrown).
- Seeds: a rerun with the same seed replays the same random choices. Assertions off (-da -dsa -Dtests.asserts=false) is the production-like setting.

```bash
# Lucene checkout at the tested commit, built with: ./gradlew --no-daemon assemble   (JDK 25)
LUCENE=/path/to/lucene; V=12.0.0-SNAPSHOT
CP=$LUCENE/lucene/core/build/libs/lucene-core-$V.jar
CP=$CP:$LUCENE/lucene/codecs/build/libs/lucene-codecs-$V.jar
CP=$CP:$LUCENE/lucene/test-framework/build/libs/lucene-test-framework-$V.jar
CP=$CP:$LUCENE/lucene/facet/build/libs/lucene-facet-$V.jar
CP=$CP:$LUCENE/lucene/queries/build/libs/lucene-queries-$V.jar
CP=$CP:$LUCENE/lucene/sandbox/build/libs/lucene-sandbox-$V.jar
CP=$CP:randomizedtesting-runner-2.9.2.jar:junit-4.13.2.jar:hamcrest-3.0.jar   # test-framework dependencies (Maven Central)
CP=$CP:junit-platform-console-standalone-6.1.3.jar   # JUnit Platform console launcher (Maven Central)

javac -d classes -cp "$CP" $(find src -name '*.java')

# run 1: assertions on, seed DEADBEEF
java -ea -esa --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -Dtests.seed=DEADBEEF \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.sandbox.facet.plain.histograms.TestHistogramLongMaxValue
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

Formal models and scripts this finding's part of the hunt used: [../../models/study-bkd-points-proof/](../../models/study-bkd-points-proof/)

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
