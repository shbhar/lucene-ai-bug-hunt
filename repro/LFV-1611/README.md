# A containment or phrase over a default Intervals.or can miss a document that 10.6.0 finds (main and branch_11x, both unreleased): the disjunction rewrite of #17084 keeps alternatives together when they report equal minExtent() and maxExtent(), and maxwidth(4, unordered("a b", "b c")) reports 4 and 4 while its interval on 'a b c' is 3 positions wide

Finding LFV-1611 · Area: queries / intervals (the default disjunction rewrite since #17084: Disjunctions.splitDisjunctions keeps alternatives that report equal minExtent() and maxExtent() in one or(); the widths that maxwidth, unordered, atLeast and extend report); on main and branch_11x, both unreleased · Priority: low · Impact: silent wrong results · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-1611.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-1611.html)

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

On main and branch_11x (both unreleased; no release has it) you search the one document 'a b c x' with containedBy(term(x), or(maxwidth(4, unordered(phrase(a, b), phrase(b, c))), phrase(a, b, c, x))): find x inside either of two alternatives. You expect 1 hit, as the 10.6.0 release returns, because x lies inside the phrase 'a b c x' (in the javadoc of Intervals the words 'can miss valid hits due to minimization' stand at or(boolean rewrite, ...) for rewrite false, the form without the rewrite, which the query does not use). Instead the query counts 0, with no error: since #17084 the default rewrite keeps alternatives in one or() when they report the same fixed width, and the maxwidth alternative reports the width 4 as its minimum and its maximum (the unordered source adds 2 + 2 although the two phrases share the b, and the cap is 4) while its interval 'a b c' is 3 positions wide, so inside that or() the shorter interval hides the four-word phrase around it.

## Expected vs actual

- Expected: `IndexSearcher.count` returns 1 for the one document `a b c x`, as the 10.6.0 release returns: x lies inside the phrase `a b c x`, one of the two alternatives.
- Actual: `IndexSearcher.count` returns 0, and the test's own assertion fails with `expected:<1> but was:<0>` at line 30. The search throws nothing, with assertions on and off.

## Files

- [src/org/apache/lucene/queries/intervals/TestMaxWidthOverOverlappingPhrasesInDisjunction.java](src/org/apache/lucene/queries/intervals/TestMaxWidthOverOverlappingPhrasesInDisjunction.java) (JUnit test)

## Run it

- Tested on Lucene main 9e9140c43b08 (a commit of 2026-11-27): reproduced, with assertions on and off (runs of 2026-11-27 and 2026-11-28).
- Tested on Lucene branch_11x bc20ad4e7963 (a commit of 2026-11-27): reproduced, with assertions on and off (11.0.0-SNAPSHOT; runs of 2026-11-27 and 2026-11-28).
- Tested on Lucene main ba7caadd24f5 (a commit of 2026-11-27): reproduced, with assertions on and off (runs of 2026-11-27): this is the commit of the change #17084 on main.
- Tested on Lucene main cae8a4c32e27 (a commit of 2026-11-27): the test passes, with assertions on and off (runs of 2026-11-27 and 2026-11-28): this is the commit on main before the change #17084, so this run is a control.
- Tested on Lucene branch_11x 278b0d20d3f7 (a commit of 2026-11-27): the test passes, with assertions on and off (11.0.0-SNAPSHOT; runs of 2026-11-27 and 2026-11-28): this is the commit on branch_11x before the pick of #17084, so this run is a control.
- Tested on Lucene 10.6.0 (4ae946e5a9b9) (a commit of 2026-10-26): the test passes, with assertions on and off, on the 10.6.0 release jars, which are built from this commit (the tag releases/lucene/10.6.0): the release returns the document.
- The test fails on a build of branch_11x (bc20ad4e7963, a commit of 2026-11-27) and on builds of Lucene main (ba7caadd24f5 and 9e9140c43b08), with and without assertions, and it passes with the 10.6.0 release jars and on the commits before the change #17084 (main cae8a4c32e27, branch_11x 278b0d20d3f7): the 10.6.0 release returns the document. The change was in no release when read on 2026-11-28. What the test does: it indexes the one document 'a b c x' with a default IndexWriterConfig and counts the interval query containedBy(term(x), or(maxwidth(4, unordered(phrase(a, b), phrase(b, c))), phrase(a, b, c, x))) with a plain IndexSearcher. It expects 1, because x lies inside the phrase 'a b c x', one of the two alternatives, and gets 0: java.lang.AssertionError: CONTAINED_BY(x,or(BLOCK(a,b,c,x),MAXWIDTH/4(UNORDERED(BLOCK(a,b),BLOCK(b,c))))) expected:&lt;1&gt; but was:&lt;0&gt;, at line 30 of the test. Lucene throws nothing. The test has no random() call of its own; the test framework draws its environment from the seed. Run on 2026-11-28 with the block below, as printed for assertions off and with -ea -esa in the place of -da -dsa -Dtests.asserts=false for assertions on: 1 test found, 1 test failed, in a checkout of main 9e9140c43b08 and, with V=11.0.0-SNAPSHOT, in a checkout of branch_11x bc20ad4e7963; 1 test found, 1 test successful, with the jars of main cae8a4c32e27, with those of branch_11x 278b0d20d3f7 (V=11.0.0-SNAPSHOT) and with the 10.6.0 release jars. A branch_11x checkout builds 11.0.0-SNAPSHOT jars, so set V=11.0.0-SNAPSHOT there. For the release, set V=10.6.0 and use the four 10.6.0 jars from Maven Central (org.apache.lucene: lucene-core, lucene-codecs, lucene-test-framework, lucene-queries) in place of the four $LUCENE jars. For the Gradle alternative at the end of this page the module is lucene/queries: with the test copied to lucene/queries/src/test/org/apache/lucene/queries/intervals/ of the checkout, ./gradlew -p lucene/queries test --tests TestMaxWidthOverOverlappingPhrasesInDisjunction -Ptests.seed=C1A1025A reported 1 test completed, 1 failed, in checkouts of main 9e9140c43b08 and of branch_11x bc20ad4e7963 on 2026-11-28, with -Ptests.asserts=true and with -Ptests.asserts=false.
- This finding was re-run on Lucene main a20960887bdb on 2026-11-30: still reproduces.
- How to read the outcome: on a build of Lucene main or of branch_11x that has the change #17084 a failing test is the finding reproducing: the run reports 1 test found and 1 test failed, with java.lang.AssertionError: CONTAINED_BY(x,or(BLOCK(a,b,c,x),MAXWIDTH/4(UNORDERED(BLOCK(a,b),BLOCK(b,c))))) expected:&lt;1&gt; but was:&lt;0&gt; (the query counts 0 where the one document matches; Lucene throws no exception); with the 10.6.0 release jars and on the commits before the change the same test passes (1 test successful), and those runs are the controls.
- Seeds: a rerun with the same seed replays the same random choices. Assertions off (-da -dsa -Dtests.asserts=false) is the production-like setting.

```bash
# Lucene checkout at the tested commit, built with: ./gradlew --no-daemon assemble   (JDK 25)
LUCENE=/path/to/lucene; V=12.0.0-SNAPSHOT
CP=$LUCENE/lucene/core/build/libs/lucene-core-$V.jar
CP=$CP:$LUCENE/lucene/codecs/build/libs/lucene-codecs-$V.jar
CP=$CP:$LUCENE/lucene/test-framework/build/libs/lucene-test-framework-$V.jar
CP=$CP:$LUCENE/lucene/queries/build/libs/lucene-queries-$V.jar
CP=$CP:randomizedtesting-runner-2.9.2.jar:junit-4.13.2.jar:hamcrest-3.0.jar   # test-framework dependencies (Maven Central)
CP=$CP:junit-platform-console-standalone-6.1.3.jar   # JUnit Platform console launcher (Maven Central)

javac -d classes -cp "$CP" $(find src -name '*.java')

# run 1: assertions off (production-like), seed C1A1025A
java -da -dsa -Dtests.asserts=false --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -Dtests.seed=C1A1025A \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.queries.intervals.TestMaxWidthOverOverlappingPhrasesInDisjunction
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Files shown on the finding page

- [TestMaxWidthOverOverlappingPhrasesInDisjunction.java](TestMaxWidthOverOverlappingPhrasesInDisjunction.java)

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
