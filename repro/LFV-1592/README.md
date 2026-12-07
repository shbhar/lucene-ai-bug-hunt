# MatchHighlighter's re-analyzing offset strategies (OffsetsFromTokens, OffsetsFromPositions, OffsetsFromValues) do not close the analyzer's TokenStream when the stream throws after reset() (run: from incrementToken()), so after one failed highlight a later call on the same thread that reuses that analyzer's components (run: the next highlight, IndexWriter.addDocument) can fail with IllegalStateException 'TokenStream contract violation: close() call missing' for a healthy input

Finding LFV-1592 · Area: highlighter / matchhighlight: the three re-analyzing offset strategies (OffsetsFromTokens, OffsetsFromPositions, OffsetsFromValues) behind MatchRegionRetriever and MatchHighlighter; shows through core analysis (the per-thread reuse of an Analyzer's components) · Priority: low · Impact: minor · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-1592.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-1592.html)

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

You highlight hits with MatchHighlighter (or MatchRegionRetriever), which re-analyzes stored field values with the Analyzer you give it, and for one document that analysis throws: in the test the field is a StringField, which the writer never analyzed, and the analyzer's term-frequency filter refuses its value 'new|york', so the analyzer is out of step with the index for that field, which the documentation of the default strategies tells the caller to avoid. You expect that one call to fail and the next highlight, of another document, to work, as it does after the same kind of failure in the UnifiedHighlighter and in IndexWriter. Instead the offset strategy has left the analyzer's TokenStream open, so later calls on that thread that reuse the analyzer's components (run: the next highlight, IndexWriter.addDocument with the same Analyzer) fail with IllegalStateException 'TokenStream contract violation: close() call missing'; a new Analyzer or another thread works, and both failures are loud: each call that met the left-open stream threw, so it produced no wrong highlight.

## Expected vs actual

- Expected: The second highlight returns `[>boston<]` for the field `tag`: the value is healthy, and a fresh analyzer of the same chain returns exactly that (run).
- Actual: The second highlight throws `java.lang.IllegalStateException: TokenStream contract violation: close() call missing`, from `Tokenizer.setReader` under `OffsetsFromTokens.get`, with assertions on and off. Through Lucene's own build, whose test JVM has one processor by default, it arrives as the cause of a `java.io.IOException`.

## Files

- [src/org/apache/lucene/search/matchhighlight/TestMatchHighlighterAnalyzerAfterFailure.java](src/org/apache/lucene/search/matchhighlight/TestMatchHighlighterAnalyzerAfterFailure.java) (JUnit test)

## Run it

- Tested on Lucene main a20960887bdb (a commit of 2026-11-30): reproduced, with assertions on and off.
- Tested on Lucene main 7222b403987a (a commit of 2026-12-01): reproduced, with assertions on and off.
- Tested on Lucene branch_11x cef0e22733b2 (a commit of 2026-12-01): reproduced, with assertions on and off (11.0.0-SNAPSHOT).
- Tested on Lucene 10.6.0 (4ae946e5a9b9) (a commit of 2026-10-26): reproduced, with assertions on and off, on the 10.6.0 release jars, which are built from this commit (the tag releases/lucene/10.6.0).
- Not new in 11.0: the test fails the same way with the 10.6.0 release jars, on a build of branch_11x (cef0e22733b2) and on Lucene main (a20960887bdb and 7222b403987a), with and without assertions (runs of 2026-12-01; main a20960887bdb also on 2026-11-30). What the test does: it stores two documents with a StringField tag, new|york and boston, and builds a MatchHighlighter over an analyzer of the whitespace tokenizer and the delimitedTermFrequency filter. The highlight of the hit new|york throws, which the test expects: the writer does not analyze a StringField, so this analyzer does not fit the field. The next highlight, of the hit boston on the same thread, is expected to return [&gt;boston&lt;] and throws java.lang.IllegalStateException: TokenStream contract violation: close() call missing, from Tokenizer.setReader under OffsetsFromTokens.get. With the 4 processors of the block below the exception is thrown as it is; with 1 or 2 processors it arrives as the cause of a java.io.IOException (run on main 9e9140c43b08 on 2026-11-29). The test's input has no randomness; the test framework draws its environment from the seed. A branch_11x checkout builds 11.0.0-SNAPSHOT jars, so set V=11.0.0-SNAPSHOT there; for the release, set V=10.6.0 and put the seven 10.6.0 jars from Maven Central (org.apache.lucene: lucene-core, lucene-codecs, lucene-test-framework, lucene-analysis-common, lucene-highlighter, lucene-memory, lucene-queries) at the paths that the block names. For the Gradle alternative at the end of this page the module is lucene/highlighter: with the test copied to lucene/highlighter/src/test/org/apache/lucene/search/matchhighlight/ it reported 1 test, 1 failure on main a20960887bdb with -Ptests.asserts=true and with -Ptests.asserts=false (2026-12-01), there with the IllegalStateException as the cause of a java.io.IOException, because Lucene's build gives its test JVM one processor by default.
- This finding was re-run on Lucene main 5371f3ea2d84 on 2026-12-06: still reproduces.
- How to read the outcome: a failing test is the finding reproducing (the failure message states expected against actual, or names the exception that was thrown).
- Seeds: a rerun with the same seed replays the same random choices. Assertions off (-da -dsa -Dtests.asserts=false) is the production-like setting.

```bash
# Lucene checkout at the tested commit, built with: ./gradlew --no-daemon assemble   (JDK 25)
LUCENE=/path/to/lucene; V=12.0.0-SNAPSHOT
CP=$LUCENE/lucene/core/build/libs/lucene-core-$V.jar
CP=$CP:$LUCENE/lucene/codecs/build/libs/lucene-codecs-$V.jar
CP=$CP:$LUCENE/lucene/test-framework/build/libs/lucene-test-framework-$V.jar
CP=$CP:$LUCENE/lucene/analysis/common/build/libs/lucene-analysis-common-$V.jar
CP=$CP:$LUCENE/lucene/highlighter/build/libs/lucene-highlighter-$V.jar
CP=$CP:$LUCENE/lucene/memory/build/libs/lucene-memory-$V.jar
CP=$CP:$LUCENE/lucene/queries/build/libs/lucene-queries-$V.jar
CP=$CP:randomizedtesting-runner-2.9.2.jar:junit-4.13.2.jar:hamcrest-3.0.jar   # test-framework dependencies (Maven Central)
CP=$CP:junit-platform-console-standalone-6.1.3.jar   # JUnit Platform console launcher (Maven Central)

javac -d classes -cp "$CP" $(find src -name '*.java')

# run 1: assertions on, seed DEADBEEF
java -ea -esa -Xmx1g --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -XX:ActiveProcessorCount=4 -Dtests.seed=DEADBEEF \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.search.matchhighlight.TestMatchHighlighterAnalyzerAfterFailure
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Files shown on the finding page

- [TestMatchHighlighterAnalyzerAfterFailure.java](TestMatchHighlighterAnalyzerAfterFailure.java)

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
