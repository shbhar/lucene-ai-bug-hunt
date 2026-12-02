# With the Panama vector provider, NumericDocValues.rangeIntoBitSet on a dense default-codec field sets bits for a reversed, and therefore empty, doc range [fromDoc, toDoc) with fromDoc &gt; toDoc, where the scalar provider, the default per-doc loop and Lucene90's multi-valued sorted-numeric overrides set none (since 10.5.0)

Finding LFV-1145 · Area: codecs / doc values bulk range scan (Lucene90DocValuesProducer dense paths -> internal vectorization PanamaDocValuesRangeSupport) · Priority: low · Impact: minor · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-1145.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-1145.html)

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

You index 16 documents with NumericDocValuesField values 0..15 on the default codec (a dense field), run the JVM with the vector incubator module enabled, and call NumericDocValues.rangeIntoBitSet(12, 5, Long.MIN_VALUE, Long.MAX_VALUE, bits, 0); you expect no bit to be set, because the Javadoc of this public method defines the result as the doc IDs in [fromDoc, toDoc), which is empty here, and states no condition on the order of the two bounds, and the scalar provider, the default per-doc loop and Lucene90's own multi-valued sorted-numeric overrides all set nothing. With the Panama provider doc 4 is set, with no error under -ea or -da. The default codec's dense field passes both bounds on unchanged to PanamaDocValuesRangeSupport.rangeIntoBitSet, which has no empty-range guard: loopBound = fromDoc + LONG_SPECIES.loopBound(toDoc - fromDoc) rounds the negative length down to a multiple of the lane count and lands below toDoc, the SIMD loop is skipped, and the scalar tail tests and sets the docs in [loopBound, toDoc) that were never requested (here the length -7 rounds down to -8 with 2, 4 or 8 lanes, so the tail starts at doc 4). The Javadoc of the internal interface that this class implements, DocValuesRangeSupport, asks its callers for 0 &lt;= fromDoc &lt;= toDoc and calls the behaviour undefined otherwise (since #17082, merged into main on 2026-11-26).

## Expected vs actual

- Expected: `bits.cardinality()` is 0: `[12, 5)` contains no doc, as the scalar provider gives.
- Actual: `expected:<0> but was:<1>`: doc 4 is marked, with assertions on and off, and no error.

## Files

- [src/org/apache/lucene/index/TestReversedRangeIntoBitSet.java](src/org/apache/lucene/index/TestReversedRangeIntoBitSet.java) (JUnit test)

## Run it

- Tested on Lucene main a20960887bdb (a commit of 2026-11-30): still reproduces.
- Tested on Lucene main 5adff78bb168 (a commit of 2026-11-02): reproduced.
- The finding shows only with Lucene's Panama (SIMD) provider. The commands below enable it for the test JVM (--add-modules jdk.incubator.vector). For the Gradle alternative at the end of this page the module is lucene/core, and the command needs -Ptests.defaultvectorization=true: ./gradlew :lucene:core:test --tests org.apache.lucene.index.TestReversedRangeIntoBitSet -Ptests.seed=DEADBEEF -Ptests.defaultvectorization=true fails with java.lang.AssertionError: expected:&lt;0&gt; but was:&lt;1&gt;, and without that property Lucene's local default test options run the scalar provider and the test passes (both run on main 9e9140c43b08 on 2026-11-29).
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
java -ea -esa -Xmx512m --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -XX:ActiveProcessorCount=3 -Dtests.seed=DEADBEEF \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.index.TestReversedRangeIntoBitSet
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Files shown on the finding page

- [TestReversedRangeIntoBitSet.java](TestReversedRangeIntoBitSet.java)

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
