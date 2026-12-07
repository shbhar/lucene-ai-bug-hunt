# SimplePatternTokenizer's String constructors do not determinize the regexp (and ignore determinizeWorkLimit), so valid patterns such as ab|ac or http|https throw 'please determinize the incoming automaton first': in the releases 10.0.0 to 10.6.0; on main until upstream's fix #17001 of 2026-11-30

Finding LFV-526 · Area: analysis-common / pattern tokenizers (SimplePatternTokenizer String constructors) · Priority: medium · Impact: crash · Novelty: known outside Lucene

AI-assisted finding, confirmed by automated checks. Upstream status: Fixed, by John Wagster (john-wagster; issue #16999 and PR #17001, approved by rmuir on 2026-11-16 and merged by rmuir on 2026-11-30) on 2026-11-30 (https://github.com/apache/lucene/pull/17001). John Wagster (john-wagster) fixed it in PR #17001 ('Remove implicit determinization from SimplePatternTokenizer and SimplePatternSplitTokenizer'), opened on 2026-11-06, the day of their issue #16999, which reports this defect and says that it surfaced in a downstream project's simple_pattern tokenizer (elastic/elasticsearch#164857). The change lets both tokenizers run an automaton that is not deterministic (a deterministic one runs as before, another is determinized lazily while matching) and removes the check that threw 'please determinize the incoming automaton first', the constructor (AttributeFactory, String, int determinizeWorkLimit) of both tokenizers and the determinizeWorkLimit argument of their two factories. rmuir approved it on 2026-11-16 and merged it into main on 2026-11-30 as a20960887bdb, and the issue was closed as completed the same day; main has the change when read on 2026-12-02. From our runs of 2026-12-01, each with and without assertions: the recorded repro does not compile on main a20960887bdb or 7222b403987a, because its second test calls the removed three-argument constructor; with that one call replaced by the one-argument String constructor and the same pattern, both tests pass there. Unchanged, the recorded repro fails 2 of 2 on main cebd99d6c945, the commit before the merge, on branch_11x cef0e22733b2, on branch_10_6 122cc01ef00c and on the 10.6.0 release jars, and so does the changed copy. The change was picked onto branch_11x on 2026-12-06 as 869c7491cff1; from our runs of that day, each with and without assertions: on a build of that commit the recorded repro does not compile and the changed copy passes 2 of 2. This site files nothing upstream.

Fixed upstream: [#17001](https://github.com/apache/lucene/pull/17001) (commit [a20960887bdb](https://github.com/apache/lucene/commit/a20960887bdb3fd760e04e7d60da5ce18251ae9a)), merged 2026-11-30; also on branch_11x ([869c7491cff1](https://github.com/apache/lucene/commit/869c7491cff1)).

## What it shows

You build a tokenizer with new SimplePatternTokenizer("ab|ac") (or the three-argument String constructor with a determinizeWorkLimit) and expect a working tokenizer for any valid RegExp, as the constructors' javadoc ('See RegExp for the accepted syntax'), the sibling SimplePatternSplitTokenizer and both factories give you. Instead the constructor throws IllegalArgumentException('please determinize the incoming automaton first'): it passes new RegExp(regexp).toAutomaton() unchanged to the Automaton constructor, which rejects non-deterministic automata, and since Lucene 10.0 (LUCENE-10010) RegExp no longer determinizes its result. The determinizeWorkLimit argument is never used. Where: every release from 10.0.0 to 10.6.0, and main until upstream's fix #17001 of 2026-11-30, which removed that rejection and the three-argument constructor; on a build of main a20960887bdb both patterns of the repro give their tokens through the one-argument constructor, and builds of branch_11x cef0e22733b2 and of branch_10_6 122cc01ef00c throw as described (runs of 2026-12-01, with assertions on and off). That fix was picked onto branch_11x on 2026-12-06 as 869c7491cff1, and on a build of that commit both patterns give their tokens through the one-argument constructor too (run on 2026-12-06, with assertions on and off).

## Expected vs actual

- Expected: The test passes: it asserts the documented behaviour.
- Actual: The constructor throws IllegalArgumentException('please determinize the incoming automaton first'): it passes new RegExp(regexp).toAutomaton() unchanged to the Automaton constructor, which rejects non-deterministic automata, and since Lucene 10.0 (LUCENE-10010) RegExp no longer determinizes its result.

## Files

- [src/org/apache/lucene/analysis/pattern/TestSimplePatternTokenizerStringCtor.java](src/org/apache/lucene/analysis/pattern/TestSimplePatternTokenizerStringCtor.java) (JUnit test)

## Run it

- Tested on Lucene branch_11x cef0e22733b2 (a commit of 2026-12-01): reproduced, with assertions on and off (run on 2026-12-01; V as printed).
- Tested on Lucene branch_11x 869c7491cff1 (a commit of 2026-12-06): this commit is the pick of upstream's fix #17001: the test as shipped does not compile here; with the one change that the note names, both tests pass, with assertions on and off (run on 2026-12-06; V as printed).
- Tested on Lucene main cebd99d6c945 (a commit of 2026-11-30): reproduced, with assertions on and off (run on 2026-12-01; set V=12.0.0-SNAPSHOT): the commit before upstream's fix.
- Tested on Lucene main a20960887bdb (a commit of 2026-11-30): this commit is upstream's fix #17001: the test as shipped does not compile here; with the one change that the note names, both tests pass, with assertions on and off (run on 2026-12-01; set V=12.0.0-SNAPSHOT).
- Tested on Lucene main ea57360912ed (a commit of 2026-10-24): reproduced, with assertions on and off (runs of 2026-10-26, the day the finding was found).
- Upstream fixed this finding: #17001 was merged into main on 2026-11-30 as a20960887bdb and picked onto branch_11x on 2026-12-06 as 869c7491cff1 (see Fixed upstream above). The merged change removed the constructor SimplePatternTokenizer(AttributeFactory, String, int) that the second test, testRealisticPattern, calls, so on a build of main from the commit a20960887bdb on the test as shipped does not compile (javac: no suitable constructor found for SimplePatternTokenizer(AttributeFactory,String,int)). To run it there, replace, in testRealisticPattern, the statement Tokenizer t = new SimplePatternTokenizer(Tokenizer.DEFAULT_TOKEN_ATTRIBUTE_FACTORY, "[a-z]+|[a-z]+[0-9]+", Operations.DEFAULT_DETERMINIZE_WORK_LIMIT); (five lines of the file) with the one line Tokenizer t = new SimplePatternTokenizer("[a-z]+|[a-z]+[0-9]+"); and set V=12.0.0-SNAPSHOT: both tests then pass, because the defect is repaired there. That line is the one-argument String constructor with the same pattern; before the fix (one file from the 10.0.0 release to main cebd99d6c945) its body is the call of the three-argument constructor with these arguments. To see the finding, run the commands on a build that has it. As printed (V=11.0.0-SNAPSHOT) they fit a build of branch_11x cef0e22733b2 (a commit from before the pick 869c7491cff1), where both tests fail with java.lang.IllegalArgumentException: please determinize the incoming automaton first; with V=12.0.0-SNAPSHOT they fail in the same way on a build of main cebd99d6c945, the commit before the fix. Without a build: put lucene-core-10.6.0.jar, lucene-codecs-10.6.0.jar, lucene-test-framework-10.6.0.jar and lucene-analysis-common-10.6.0.jar (Maven Central, org.apache.lucene) in place of the four $LUCENE jars and set V=10.6.0; the 10.6.0 release fails both tests in the same way. With the one line changed the test still fails on these three builds. Each of these runs was made on 2026-12-01, on builds of main a20960887bdb and 7222b403987a for the fix, with and without assertions; with the one line changed both tests pass on a build of main 5371f3ea2d84 as well (run on 2026-12-06, with and without assertions). On a build of branch_11x 869c7491cff1 the test as shipped does not compile either (the same javac error), and with the one line changed and V left as printed both tests pass (runs of 2026-12-06, with and without assertions). Not new in 11.0: the releases from 10.0.0 to 10.6.0 have the finding (the Affected text of the finding names the runs).
- How to read the outcome: a failing test is the finding reproducing: both tests end with java.lang.IllegalArgumentException: please determinize the incoming automaton first; on a build with upstream's fix the test as shipped does not compile (javac prints 1 error, and the launcher then finds no test), and with the change that the note names it passes.
- Seeds: a rerun with the same seed replays the same random choices. Assertions off (-da -dsa -Dtests.asserts=false) is the production-like setting.

```bash
# Lucene checkout at the tested commit, built with: ./gradlew --no-daemon assemble   (JDK 25)
LUCENE=/path/to/lucene; V=11.0.0-SNAPSHOT
CP=$LUCENE/lucene/core/build/libs/lucene-core-$V.jar
CP=$CP:$LUCENE/lucene/codecs/build/libs/lucene-codecs-$V.jar
CP=$CP:$LUCENE/lucene/test-framework/build/libs/lucene-test-framework-$V.jar
CP=$CP:$LUCENE/lucene/analysis/common/build/libs/lucene-analysis-common-$V.jar
CP=$CP:randomizedtesting-runner-2.9.2.jar:junit-4.13.2.jar:hamcrest-3.0.jar   # test-framework dependencies (Maven Central)
CP=$CP:junit-platform-console-standalone-6.1.3.jar   # JUnit Platform console launcher (Maven Central)

javac -d classes -cp "$CP" $(find src -name '*.java')

# run 1: assertions on, seed DEADBEEF
java -ea -esa --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -Dtests.seed=DEADBEEF \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.analysis.pattern.TestSimplePatternTokenizerStringCtor
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
