# Intervals.ordered(a, a) and Intervals.unordered(a, a) report minExtent() 1 where, on text with one token per position, the narrowest interval either returns spans 2 positions, so an exact repeated match scores lower than a match of two different words; and through that number the default disjunction rewrite under phrase/maxgaps left or(ordered(a, a), a) unsplit, so phrase(x, or(ordered(a, a), a), c) missed 'x a a c' (the missed hit: 8.5.0 to 10.6.0, and main and branch_11x until the change #17084 of 2026-11-27; the reported width and the lower score: these lines and main and branch_11x after it)

Finding LFV-805 · Area: queries / intervals (RepeatingIntervalsSource.minExtent for ordered/unordered of equal sub-sources; Disjunctions rewrite under phrase/maxgaps) · Priority: low · Impact: silent wrong results · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-805.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-805.html)

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

You search with Intervals.phrase(x, Intervals.or(Intervals.ordered(a, a), a), c), meaning 'x, then either a a or a, then c', on the text 'x a a c' and expect a hit, because phrase(x, ordered(a, a), c) alone matches it and Intervals.or is documented to rewrite itself under gap-sensitive parents so that alternatives of different lengths are not lost. Instead, in every release from 8.5.0 to 10.6.0, it finds nothing: ordered(a, a) and unordered(a, a) are built as a RepeatingIntervalsSource whose minExtent() returns the minExtent of a single 'a' (1) instead of 2, the rewrite assumes that only single-position sources report 1 and so keeps or(ordered(a, a), a) as one OR, and inside that OR the interval of 'a a' contains the interval of a single 'a' and is minimized away. The same query with two different words, phrase(x, or(ordered(a, b), a), c) on 'x a b c', matches as expected. State on 2026-11-27: main and branch_11x find the hit since that day, because a merged change of the grouping of an interval disjunction now splits or(ordered(a, a), a); that change does not touch minExtent(), which still returns 1 for ordered(a, a) and unordered(a, a) on both lines, and an exact repeated match still scores lower there than a match of two different words (0.3333 for ordered(a, a) on 'a a' against 0.5 for ordered(a, b) on 'a b').

The test shows that `Intervals.unordered(a, a)` reports `minExtent()` 1, so in the releases from 8.5.0 to 10.6.0 (on main and branch_11x until 2026-11-27) the default `or()` rewrite under `phrase` keeps `or(unordered(a, a), a)` as one OR and `phrase(x, or(unordered(a, a), a), c)` misses `x a a c`.

## Expected vs actual

Expected: 1 hit (the alternative `unordered(a, a)` covers `a a`). Actual: 0 hits in the releases from 8.5.0 to 10.6.0 and on main and branch_11x until 2026-11-27; 1 hit there since that day.

## Files

- [src/org/apache/lucene/queries/intervals/TestRepeatAlternativeUnderPhrase.java](src/org/apache/lucene/queries/intervals/TestRepeatAlternativeUnderPhrase.java) (JUnit test)

## Run it

- Tested on Lucene main 645d4fe14a20 (a commit of 2026-10-28): reproduced.
- Recorded outcome of run 1 on Lucene main 645d4fe14a20: 1 test(s) run, 1 failed.
- Two faces of the finding, two tests. The test of this folder, TestRepeatAlternativeUnderPhrase, shows the missed hit: it fails (0 hits where 1 is expected) with the 10.6.0 release jars, on main cae8a4c32e27 and on branch_11x 278b0d20d3f7, and it passes on main from ba7caadd24f5 on and on branch_11x from bc20ad4e7963 on (both commits of 2026-11-27), where a merged change of the grouping of an interval disjunction finds the hit; with and without assertions each time. So on a build of main or branch_11x from those two commits on, the commands below report 1 test successful: the missed hit is repaired there and the finding is not fixed. What stands on every one of these builds is the other face: Intervals.ordered(a, a) and Intervals.unordered(a, a) report minExtent() 1 where the one interval each returns on 'a a' spans two positions, and each scores 0.3333333 there where ordered(a, b) on 'a b' scores 0.5. The re-runs on main since that change ran a test adapted to that face, TestRepeatMinExtentAndScore (two tests: the reported width and the score), which this folder does not ship; both of its tests fail on each build named here, with and without assertions. Not new in 11.0: the 10.6.0 release jars have both faces. For the release, set V=10.6.0 and use the four 10.6.0 jars from Maven Central (org.apache.lucene: lucene-core, lucene-codecs, lucene-test-framework, lucene-queries) in place of the four $LUCENE jars; on a branch_11x checkout set V=11.0.0-SNAPSHOT.
- This finding was re-run on Lucene main 9e9140c43b08 on 2026-11-27: still reproduces (with an adapted copy of the repro); in the commands below, V=12.0.0-SNAPSHOT on a build of main 9e9140c43b08.
- How to read the outcome: a failing test is the missed hit reproducing (the message says expected:&lt;1&gt; but was:&lt;0&gt;); a passing test, as on main and branch_11x since 2026-11-27, shows that the hit is found on that build and not that the finding is fixed (the note above says what stands).
- Seeds: a rerun with the same seed replays the same random choices. Assertions off (-da -dsa -Dtests.asserts=false) is the production-like setting.

```bash
# Lucene checkout at the tested commit, built with: ./gradlew --no-daemon assemble   (JDK 25)
LUCENE=/path/to/lucene; V=11.0.0-SNAPSHOT
CP=$LUCENE/lucene/core/build/libs/lucene-core-$V.jar
CP=$CP:$LUCENE/lucene/codecs/build/libs/lucene-codecs-$V.jar
CP=$CP:$LUCENE/lucene/test-framework/build/libs/lucene-test-framework-$V.jar
CP=$CP:$LUCENE/lucene/queries/build/libs/lucene-queries-$V.jar
CP=$CP:randomizedtesting-runner-2.9.2.jar:junit-4.13.2.jar:hamcrest-3.0.jar   # test-framework dependencies (Maven Central)
CP=$CP:junit-platform-console-standalone-6.1.3.jar   # JUnit Platform console launcher (Maven Central)

javac -d classes -cp "$CP" $(find src -name '*.java')

# run 1: assertions on, seed DEADBEEF
java -ea -esa --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -Dtests.seed=DEADBEEF \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.queries.intervals.TestRepeatAlternativeUnderPhrase
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
