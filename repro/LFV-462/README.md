# MultiTermIntervalsSource.matches() checks the expansion limit with a post-increment ('count++ &gt; maxExpansions'), so Weight#matches, and highlighting through it, accepts a document with exactly maxExpansions + 1 matching terms, where the javadoc and the search path (which uses '++count') reject it (IllegalStateException; IndexSearcher.TooManyClauses on main since #16899): in the releases 8.2.0 to 10.6.0; on main and branch_11x until upstream's fix #17123 of 2026-12-06

Finding LFV-462 · Area: queries / intervals (MultiTermIntervalsSource behind Intervals.prefix, wildcard, regexp, range, fuzzyTerm and multiterm; Weight#matches / IntervalsSource#matches) · Priority: low · Impact: wrong error · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-462.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-462.html)

AI-assisted finding, confirmed by automated checks. Upstream status: Fixed, by dweiss (PR #17123) on 2026-12-06 (https://github.com/apache/lucene/pull/17123). PR #17123 ('Fix performance bug in intervals expansions', by dweiss, opened on 2026-12-06) was merged into main on 2026-12-06 as 5371f3ea2d84 and picked onto branch_11x as 75ee21039332 the same day; main and branch_11x have the change when read on 2026-12-06. The merged commit changes MultiTermIntervalsSource.java and CHANGES.txt: matches() now tests '++count &gt; maxExpansions' at the head of its loop, for every term that the pattern expands to in the segment, where it tested 'count++ &gt; maxExpansions' after adding a term that the document contains. From our runs of 2026-12-06, each with and without assertions: this finding's test passes on main 5371f3ea2d84 and on branch_11x 75ee21039332 and 869c7491cff1, and it fails on main 141dd7d501be and on branch_11x 94566db3c915, the last commits built before the change. This site files nothing upstream.

Fixed upstream: [#17123](https://github.com/apache/lucene/pull/17123) (commit [5371f3ea2d84](https://github.com/apache/lucene/commit/5371f3ea2d846bc8f5368e5974b42808518a3373)), merged 2026-12-06; also on branch_11x ([75ee21039332](https://github.com/apache/lucene/commit/75ee21039332)).

## What it shows

You build IntervalQuery("f", Intervals.prefix(new BytesRef("p"), 2)) over a document 'pa pb pc' (three terms match p*) and call Weight#matches for it, as a highlighter does. You expect the over-expansion exception (IllegalStateException; IndexSearcher.TooManyClauses on main since #16899), because the javadoc says the source throws if the prefix 'expands to more than maxExpansions terms', and searching the same query on the same segment does throw. Instead matches() tests 'count++ &gt; maxExpansions' after adding each term, so it returns a Matches for exactly maxExpansions + 1 matching terms in the document and throws only at maxExpansions + 2; the same holds for wildcard, regexp, range, fuzzyTerm and multiterm. Where: the releases 8.2.0 to 10.6.0, and main and branch_11x until upstream's fix #17123 of 2026-12-06, since which matches() tests '++count &gt; maxExpansions' at the head of its loop, for every term that the pattern expands to in the segment; on builds of main 5371f3ea2d84 and of branch_11x 75ee21039332 the call throws IndexSearcher.TooManyClauses (runs of 2026-12-06, with assertions on and off).

The test shows that `Weight#matches` for `IntervalQuery("f", Intervals.prefix(new BytesRef("p"), 2))` on one document `pa pb pc` (3 = maxExpansions + 1 matching terms) returns a `Matches`, while searching the same query throws (`MultiTermIntervalsSource.matches()` tests `count++ > maxExpansions`, the search path `++count`).

## Expected vs actual

Expected `IndexSearcher.TooManyClauses` (javadoc: thrown if the prefix expands to more than maxExpansions terms); actual: no exception (`Expected exception TooManyClauses but no exception was thrown`).

## Files

- [src/org/apache/lucene/queries/intervals/TestMultiTermIntervalsMatchesLimit.java](src/org/apache/lucene/queries/intervals/TestMultiTermIntervalsMatchesLimit.java) (JUnit test)

## Run it

- Tested on Lucene main 645d4fe14a20 (a commit of 2026-10-28): reproduced.
- Recorded outcome of run 1 on Lucene main 645d4fe14a20: 1 test(s) run, 1 failed.
- This finding was re-run on Lucene main 5371f3ea2d84 on 2026-12-06: it no longer reproduces there; in the commands below, V=12.0.0-SNAPSHOT on a build of main 5371f3ea2d84.
- How to read the outcome: a failing test is the finding reproducing (the failure message states expected against actual, or names the exception that was thrown).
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
     execute --select-class org.apache.lucene.queries.intervals.TestMultiTermIntervalsMatchesLimit
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
