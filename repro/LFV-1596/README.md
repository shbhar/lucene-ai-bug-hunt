# Sandbox KMeans.cluster, called without assignment (assignCentroidsToVectors == false), returns the zero vector as its only centroid when one cluster results (one cluster asked, or a non-empty set of fewer than 200 vectors, where the method lowers the count to one): the vectors (1,2) and (3,4) give (0,0), not (2,3) (known upstream: the class's author corrected it in 2024 in a commit of the closed draft pull request #13651, and that correction never reached main or a release)

Finding LFV-1596 · Area: sandbox / codecs.quantization: KMeans (the expert overload of KMeans.cluster, called for centroids only) · Priority: low · Impact: minor · Novelty: known upstream

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

You ask the sandbox k-means utility for centroids only: KMeans.cluster(vectors, numClusters, assignCentroidsToVectors = false, ...) over the two vectors (1,2) and (3,4), with one cluster asked, or with eight (for a set of fewer than 200 vectors the method lowers the number of clusters to one). You expect the centroid (2,3): the method's return sentence promises 'produced centroids' and makes only the assignment depend on the flag, and the same call with assignment returns (2,3), as does the simple entry point (run). Instead the call returns one centroid (0,0) and no error, because for one cluster the method only allocates the centroid and the one step that fills it runs only when the assignment is asked: the one test fails with and without assertions on the 10.0.0 and 10.6.0 releases, on branch_11x and on main, both unreleased.

## Expected vs actual

- Expected: You expect the centroid (2,3): the method's return sentence promises 'produced centroids' and makes only the assignment depend on the flag, and the same call with assignment returns (2,3), as does the simple entry point (run).
- Actual: The call returns one centroid (0,0) and no error, because for one cluster the method only allocates the centroid and the one step that fills it runs only when the assignment is asked: the one test fails with and without assertions on the 10.0.0 and 10.6.0 releases, on branch_11x and on main, both unreleased.

## Files

- [src/TestKMeansCentroidsOnly.java](src/TestKMeansCentroidsOnly.java) (JUnit test)

## Run it

- Tested on Lucene main 9e9140c43b08 (a commit of 2026-11-27): reproduced, with assertions on and off.
- Tested on Lucene branch_11x bc20ad4e7963 (a commit of 2026-11-27): reproduced, with assertions on and off (11.0.0-SNAPSHOT).
- Tested on Lucene main b1099362566b (a commit of 2026-11-24): reproduced, with assertions on and off.
- Tested on Lucene branch_11x f4fd551ca6de (a commit of 2026-11-24): reproduced, with assertions on and off (11.0.0-SNAPSHOT).
- Tested on Lucene 10.6.0 (4ae946e5a9b9) (a commit of 2026-10-26): reproduced, with assertions on and off, on the 10.6.0 release jars, which are built from this commit (the tag releases/lucene/10.6.0).
- Tested on Lucene 10.0.0 (eadc07cc6a17) (a commit of 2024-10-09): reproduced, with assertions on and off, on the 10.0.0 release jars, which are built from this commit (the tag releases/lucene/10.0.0).
- Not new in 11.0: the test fails the same way with the 10.0.0 and 10.6.0 release jars, on a build of branch_11x (bc20ad4e7963) and on a build of Lucene main (9e9140c43b08), with and without assertions. The class is in Lucene's sandbox module, and no production source of main 9e9140c43b08 or branch_11x bc20ad4e7963 names it outside its own package (read on 2026-11-28). What the test does: it calls the expert overload of KMeans.cluster over the two vectors (1,2) and (3,4) with one cluster asked and assignCentroidsToVectors == false (the k-means++ start; the class's default restarts, iterations and sample size) and expects the centroid (2,3). The call returns the one centroid (0,0) and throws nothing: arrays first differed at element [0]; expected:&lt;2.0&gt; but was:&lt;0.0&gt;. The test has one method and no randomness. A longer form with a second method (eight clusters asked of the same two vectors, where the method lowers the number of clusters to one) fails 2 of 2 the same way on each of the 13 releases from 10.0.0 to 10.6.0 with assertions on. A branch_11x checkout builds 11.0.0-SNAPSHOT jars, so set V=11.0.0-SNAPSHOT there; for a release, set V to its version (10.6.0, or 10.0.0, the first release with the class) and use the six jars of that release from Maven Central (org.apache.lucene: lucene-core, lucene-codecs, lucene-test-framework, lucene-facet, lucene-queries, lucene-sandbox) in place of the six $LUCENE jars. For the Gradle alternative at the end of this page the module is lucene/sandbox: with the test copied to lucene/sandbox/src/test/ it reports 1 test completed, 1 failed, with the same message, on branch_11x bc20ad4e7963 and on main 9e9140c43b08, with -Ptests.asserts=true and with -Ptests.asserts=false.
- This finding was re-run on Lucene main a20960887bdb on 2026-11-30: still reproduces.
- How to read the outcome: a failing test is the finding reproducing: the run reports 1 test found and 1 test failed, with 'arrays first differed at element [0]; expected:&lt;2.0&gt; but was:&lt;0.0&gt;'; Lucene throws no exception, and the outcome is the same with assertions on and off.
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

# run 1: assertions on, seed 79A979
java -ea -esa -Xmx1g --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -XX:ActiveProcessorCount=4 -Dtests.seed=79A979 \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class TestKMeansCentroidsOnly
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
