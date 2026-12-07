# SimpleNaiveBayesDocumentClassifier throws NullPointerException for a document in which a configured input field has, beside its indexed instance, a doc-values-only or stored-only instance of the same name (run with a SortedDocValuesField, three other doc-values field types and a StoredField, in both orders)

Finding LFV-1604 · Area: classification / document classifiers (SimpleNaiveBayesDocumentClassifier.analyzeSeedDocument and getTokenArray, reached through assignClass(Document) and both getClasses overloads) · Priority: low · Impact: crash · Novelty: known upstream

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

You classify a Document with SimpleNaiveBayesDocumentClassifier, and one of the fields that you configured as its inputs is in the document twice: as indexed text and as a second instance of the same name that is not indexed, such as a SortedDocValuesField for sorting or a StoredField. You expect a class, as the same classifier returns for the indexed instance alone, or an error that names the field; no javadoc sentence says which kinds of field instance a classified document may hold. Instead the call throws a NullPointerException that names no field, because the classifier asks every instance of the name for its token stream and uses the answer without a null check, and Field.tokenStream returns null for an instance that is not indexed: the test (a training index of one labelled document; it classifies a document with an indexed TextField and a SortedDocValuesField of the same name) fails with and without assertions on the 10.6.0 release and on main 9e9140c43b08 and branch_11x bc20ad4e7963, both unreleased (run on 2026-11-28).

## Expected vs actual

- Expected: You expect a class, as the same classifier returns for the indexed instance alone, or an error that names the field; no javadoc sentence says which kinds of field instance a classified document may hold.
- Actual: The call throws a NullPointerException that names no field, because the classifier asks every instance of the name for its token stream and uses the answer without a null check, and Field.tokenStream returns null for an instance that is not indexed: the test (a training index of one labelled document; it classifies a document with an indexed TextField and a SortedDocValuesField of the same name) fails with and without assertions on the 10.6.0 release and on main 9e9140c43b08 and branch_11x bc20ad4e7963, both unreleased (run on 2026-11-28).

## Files

- [src/TestSimpleNaiveBayesDocumentClassifierDocValuesFieldBesideTextField.java](src/TestSimpleNaiveBayesDocumentClassifierDocValuesFieldBesideTextField.java) (JUnit test)

## Run it

- Tested on Lucene main 9e9140c43b08 (a commit of 2026-11-27): reproduced, with assertions on and off.
- Tested on Lucene main e2c77b9b60ff (a commit of 2026-11-26): reproduced, with assertions on and off.
- Tested on Lucene branch_11x bc20ad4e7963 (a commit of 2026-11-27): reproduced, with assertions on and off (11.0.0-SNAPSHOT).
- Tested on Lucene 10.6.0 (4ae946e5a9b9) (a commit of 2026-10-26): reproduced, with assertions on and off, on the 10.6.0 release jars, which are built from this commit (the tag releases/lucene/10.6.0).
- Not new in 11.0: the test fails the same way with the 10.6.0 release jars, on a build of branch_11x (bc20ad4e7963) and on a build of Lucene main (9e9140c43b08), with and without assertions. What the test does: it indexes one training document with StandardAnalyzer (the text 'blue sky' with the class nature), builds a SimpleNaiveBayesDocumentClassifier over the field 'text', and classifies a document that has the text 'blue sky' twice under that name: as an indexed TextField and as a SortedDocValuesField. It expects the class nature, as the classifier returns for the TextField alone; the call throws java.lang.NullPointerException: Cannot invoke "org.apache.lucene.analysis.TokenStream.addAttribute(java.lang.Class)" because "tokenizedText" is null, at SimpleNaiveBayesDocumentClassifier.getTokenArray, so the test's own assertion is not reached. The test is plain JUnit 4 with no randomness; the seed in the command is not read. On the older releases a main() program ran in its place (the same pair of field instances over two training documents): it printed the class nature for the TextField alone and the NullPointerException for the pair on each of the 93 releases from 6.0.0, the first with the class, to 10.6.0, without assertions. A branch_11x checkout builds 11.0.0-SNAPSHOT jars, so set V=11.0.0-SNAPSHOT there; for the release, set V=10.6.0 and use the seven 10.6.0 jars from Maven Central (org.apache.lucene: lucene-core, lucene-codecs, lucene-test-framework, lucene-analysis-common, lucene-classification, lucene-grouping, lucene-queries) in place of the seven $LUCENE jars. For the Gradle alternative at the end of this page the module is lucene/classification: with the test copied to lucene/classification/src/test/ it reports 1 test completed, 1 failed, with the same exception, on main 9e9140c43b08, with -Ptests.asserts=true and with -Ptests.asserts=false (run on 2026-11-28).
- This finding was re-run on Lucene main 5371f3ea2d84 on 2026-12-06: still reproduces.
- How to read the outcome: a failing test is the finding reproducing: the run reports 1 test found and 1 test failed, with java.lang.NullPointerException: Cannot invoke "org.apache.lucene.analysis.TokenStream.addAttribute(java.lang.Class)" because "tokenizedText" is null, thrown in SimpleNaiveBayesDocumentClassifier.getTokenArray under the test's assignClass call.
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

# run 1: assertions on, seed 5EED1000
java -ea -esa -Xmx1g --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -XX:ActiveProcessorCount=4 -Dtests.seed=5EED1000 \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class TestSimpleNaiveBayesDocumentClassifierDocValuesFieldBesideTextField
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
