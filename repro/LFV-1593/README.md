# SimpleNaiveBayesDocumentClassifier does not close the analyzer's TokenStream when analysis of the document throws, so after one failed assignClass or getClasses call a later call with the same Analyzer on the same thread can throw IllegalStateException 'TokenStream contract violation: close() call missing' for a healthy document (the class is marked experimental)

Finding LFV-1593 · Area: classification / document classifiers (SimpleNaiveBayesDocumentClassifier.getTokenArray, reached through assignClass and both getClasses overloads); the later exception is thrown in core analysis (Tokenizer.setReader on the Analyzer's reused components) · Priority: low · Impact: crash · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-1593.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-1593.html)

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

You classify documents with SimpleNaiveBayesDocumentClassifier, and one call (assignClass or getClasses) throws because analysis of that document fails, for example a text field whose Reader hits an I/O error while it is read. You expect the next document to be classified as usual, since one document was bad and nothing else. Instead the classifier has left the analyzer's token stream open (it closes the stream when analysis succeeds and not when it throws), so the next call with the same Analyzer on the same thread can throw IllegalStateException 'TokenStream contract violation: close() call missing' for a healthy document; in the runs (StandardAnalyzer with its default reuse strategy) the three later calls on that thread threw, while another thread and a new Analyzer still classified.

## Expected vs actual

- Expected: The second `assignClass` call returns a class for the healthy document `red apple` (the test asserts a result that is not null).
- Actual: The second `assignClass` call throws `java.lang.IllegalStateException: TokenStream contract violation: close() call missing` at the test's line 53, with assertions on and off.

## Files

- [src/TestSimpleNaiveBayesDocumentClassifierAfterFailedAnalysis.java](src/TestSimpleNaiveBayesDocumentClassifierAfterFailedAnalysis.java) (JUnit test)

## Run it

- Tested on Lucene main a20960887bdb (a commit of 2026-11-30): reproduced, with assertions on and off.
- Tested on Lucene main 7222b403987a (a commit of 2026-12-01): reproduced, with assertions on and off.
- Tested on Lucene branch_11x cef0e22733b2 (a commit of 2026-12-01): reproduced, with assertions on and off (11.0.0-SNAPSHOT).
- Tested on Lucene 10.6.0 (4ae946e5a9b9) (a commit of 2026-10-26): reproduced, with assertions on and off, on the 10.6.0 release jars, which are built from this commit (the tag releases/lucene/10.6.0).
- Not new in 11.0: the test fails the same way with the 10.6.0 release jars, on a build of branch_11x (cef0e22733b2) and on Lucene main (a20960887bdb and 7222b403987a), with and without assertions (runs of 2026-12-01; main a20960887bdb also on 2026-11-30). What the test does: it indexes one example (text 'red apple', class 'food'), builds a SimpleNaiveBayesDocumentClassifier over that index with a StandardAnalyzer for the field text, and calls assignClass for a document whose text field is a Reader that throws IOException('read failed') from read(); that call throws the IOException, which the test expects. It then calls assignClass for a healthy document, 'red apple', on the same thread and expects a class; the call throws java.lang.IllegalStateException: TokenStream contract violation: close() call missing, at the test's line 53. The test is plain JUnit 4 in the default package and has no random input: it uses no class of Lucene's test framework, so it does not need the test-framework, codecs and runner jars or the seed of the block below; the block ran as printed all the same. A branch_11x checkout builds 11.0.0-SNAPSHOT jars, so set V=11.0.0-SNAPSHOT there; for the release, set V=10.6.0 and put the seven 10.6.0 jars from Maven Central (org.apache.lucene: lucene-core, lucene-codecs, lucene-test-framework, lucene-analysis-common, lucene-classification, lucene-grouping, lucene-queries) at the paths that the block names. For the Gradle alternative at the end of this page the module is lucene/classification: with the test copied to lucene/classification/src/test/ it reported 1 test, 1 failure on main a20960887bdb with -Ptests.asserts=true and with -Ptests.asserts=false (2026-12-01).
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
CP=$CP:$LUCENE/lucene/classification/build/libs/lucene-classification-$V.jar
CP=$CP:$LUCENE/lucene/grouping/build/libs/lucene-grouping-$V.jar
CP=$CP:$LUCENE/lucene/queries/build/libs/lucene-queries-$V.jar
CP=$CP:randomizedtesting-runner-2.9.2.jar:junit-4.13.2.jar:hamcrest-3.0.jar   # test-framework dependencies (Maven Central)
CP=$CP:junit-platform-console-standalone-6.1.3.jar   # JUnit Platform console launcher (Maven Central)

javac -d classes -cp "$CP" $(find src -name '*.java')

# run 1: assertions on, seed 5EED0978
java -ea -esa -Xmx1g --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -XX:ActiveProcessorCount=4 -Dtests.seed=5EED0978 \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class TestSimpleNaiveBayesDocumentClassifierAfterFailedAnalysis
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Files shown on the finding page

- [TestSimpleNaiveBayesDocumentClassifierAfterFailedAnalysis.java](TestSimpleNaiveBayesDocumentClassifierAfterFailedAnalysis.java)

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
