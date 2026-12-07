# Concurrent HNSW build retries a lost entry-node promotion with the wrong query vector

Finding LFV-061 · Area: search / HNSW · Priority: low · Impact: silent wrong results · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-061.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-061.html)

AI-assisted finding, confirmed by automated checks. Upstream status: Fix in progress, by qidaye (PR #17106, open when read on 2026-12-02) on 2026-12-02 (https://github.com/apache/lucene/pull/17106). PR #17106 (qidaye, opened 2026-12-02: 'Fix HNSW insertion retry scoring against the wrong node'; open when read on 2026-12-02) changes HnswGraphBuilder.java and HnswGraphTestCase.java; its description says: 'the retry searches with the wrong query vector: the neighbors chosen on the new levels can be wrong, and the stored neighbor scores are wrong'. This site files nothing upstream.

## What it shows

You build or merge HNSW graphs with more than one merge worker. You expect each node's neighbours to be scored against that node's vector. Instead, when an entry-node promotion is lost to another worker and retried, the shared scorer is not reset, so wrong scores are stored and the persisted topology changes.

The test shows that when two HnswConcurrentMergeBuilder workers both try to promote a new entry node and worker 0 loses, worker 0's retry of the new upper levels scores with its shared scorer still pointed at another node (node 0), not at the node it inserts (node 1).

## Expected vs actual

Expected every stored neighbour score to be sim(owner, neighbour), e.g. level 1: 1 -&gt; 3 = 0.027027028 (1/37). Actual: 0.02 (1/50 = sim(0, 3)).

## Files

- [src/org/apache/lucene/util/hnsw/TestHnswConcurrentMergeRetryScorer.java](src/org/apache/lucene/util/hnsw/TestHnswConcurrentMergeRetryScorer.java) (JUnit test)

## Run it

- Tested on Lucene main 5371f3ea2d84 (a commit of 2026-12-06): still reproduces.
- Tested on Lucene main 645d4fe14a20 (a commit of 2026-10-28): reproduced.
- Recorded outcome of run 1 on Lucene main 645d4fe14a20: 1 test(s) run, 1 failed.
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
     execute --select-class org.apache.lucene.util.hnsw.TestHnswConcurrentMergeRetryScorer
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

Formal models and scripts this finding's part of the hunt used: [../../models/study-hnsw-concurrent-merge/](../../models/study-hnsw-concurrent-merge/)

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
