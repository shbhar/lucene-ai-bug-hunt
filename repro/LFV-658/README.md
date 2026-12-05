# Nori: user-dictionary nouns still use the context ids of mecab-ko-dic 2.0.3 after Lucene 10.0 moved to mecab-ko-dic 2.1.1, so the particle after a user noun can get the wrong part of speech (학교가: 가 becomes the verb 'go'; 학생이: 이 becomes the copula) and KoreanAnalyzer can index spurious terms such as 가 and 이: in the releases 10.0.0 to 10.6.0; on main and branch_11x until upstream's fix #17070 of 2026-11-30

Finding LFV-658 · Area: analysis / nori KoreanTokenizer user dictionary (UserDictionary right ids, UserMorphData left id vs the bundled mecab-ko-dic-2.1.1 connection costs) · Priority: medium · Impact: silent wrong results · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-658.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-658.html)

AI-assisted finding, confirmed by automated checks. Upstream status: Fixed, by mars2cbh (contributor; PR #17070, merged and cherry-picked to branch_11x by Jim Ferenczi (jimczi) on 2026-11-30) on 2026-11-30 (https://github.com/apache/lucene/pull/17070). mars2cbh fixed it in PR #17070 ('Fix Nori user dictionary connection context ids'), opened on 2026-11-24. The change sets the four context id constants of user dictionary nouns to the ids of plain common nouns in the bundled dictionary: LEFT_ID 1781 to 1780 in UserMorphData.java, and RIGHT_ID 3533 to 3532, RIGHT_ID_T 3535 to 3534 and RIGHT_ID_F 3534 to 3533 in UserDictionary.java; it adds a test method to TestUserDictionary and one to TestKoreanTokenizer. Jim Ferenczi (jimczi) merged it into main on 2026-11-30 as cebd99d6c945 and cherry-picked it to branch_11x the same day as 9ac6abeadeef; main and branch_11x have the change when read on 2026-12-02. From our runs of 2026-12-01, each with and without assertions: our repro passes on main cebd99d6c945, a20960887bdb and 7222b403987a and on branch_11x 9ac6abeadeef and cef0e22733b2, and it fails on main b2ee33a102f1 and on branch_11x 3d3919765f8e, commits from before the change, on the 10.6.0 release jars and on branch_10_6 122cc01ef00c. This site files nothing upstream.

Fixed upstream: [#17070](https://github.com/apache/lucene/pull/17070) (commit [cebd99d6c945](https://github.com/apache/lucene/commit/cebd99d6c9455d186023f1b6824028b69a355a51)), merged 2026-11-30; also on branch_11x ([9ac6abeadeef](https://github.com/apache/lucene/commit/9ac6abeadeef)).

## What it shows

You add a noun such as 학교 ('school') to a nori user dictionary, or a new word such as 깃허브, and analyze '학교가' or '깃허브가 있다' with KoreanTokenizer or KoreanAnalyzer, and expect the noun to connect to the following particle like a plain common noun (NNG) with the same final syllable, which is what the constants' own comments say ('NNG left', 'NNG right with hangul and a coda on the last char', '... no coda') and what 9.x does. Instead the four hard-coded user-noun context ids are still the numbers of mecab-ko-dic 2.0.3, while 10.0.0 switched the bundled dictionary to mecab-ko-dic 2.1.1, in which those numbers name other contexts (the coda flag is inverted and the left id is a 'state change' noun subclass), so the subject particle 가 is analyzed as the verb 가 'go' (VV) and 이 as the copula (VCP) or a complement particle, and KoreanAnalyzer indexes [학교, 가] instead of [학교] and [깃허브, 가, 있] instead of [깃허브, 있]. Setting the constants to the 2.1.1 ids (LEFT_ID 1780, RIGHT_ID 3532, RIGHT_ID_T 3534, RIGHT_ID_F 3533) restores the analysis the bundled dictionary gives the same noun. Where: every release from 10.0.0 to 10.6.0, and main and branch_11x until upstream's fix #17070 of 2026-11-30, which set the four constants to these ids; on builds of main cebd99d6c945 and of branch_11x 9ac6abeadeef the user noun 학교 gives the same terms for 학교가 as no user entry (runs of 2026-11-30 and of 2026-12-01, with assertions on and off).

The test shows that adding the plain noun `학교` to a nori user dictionary changes how `KoreanAnalyzer` analyses `학교가` on the releases from 10.0.0 to 10.6.0, and on main and branch_11x before upstream's fix #17070 of 2026-11-30, because there the user-noun context ids are those of mecab-ko-dic 2.0.3 while the bundled dictionary is 2.1.1.

## Expected vs actual

Expected `[학교]`, the terms without the user entry. Actual on a build that has the defect (run on main 645d4fe14a20 and b2ee33a102f1 and on the 10.6.0 release jars): `[학교, 가]` (`expected:<[학교]> but was:<[학교, 가]>`), with `-ea` and `-da`. On builds with upstream's fix (run on main cebd99d6c945 and on branch_11x 9ac6abeadeef) the test passes, with `-ea` and `-da`. Each of these runs was made on 2026-12-01.

## Files

- [src/org/apache/lucene/analysis/ko/TestUserNounParticle.java](src/org/apache/lucene/analysis/ko/TestUserNounParticle.java) (JUnit test)

## Run it

- Tested on Lucene main 645d4fe14a20 (a commit of 2026-10-28): reproduced, with assertions on and off (V as printed; runs of 2026-10-29 and of 2026-12-01).
- Tested on Lucene main b2ee33a102f1 (a commit of 2026-11-30): reproduced, with assertions on and off (run on 2026-12-01; set V=12.0.0-SNAPSHOT): a commit of main from before upstream's fix.
- Tested on Lucene main cebd99d6c945 (a commit of 2026-11-30): the test passes, with assertions on and off (run on 2026-12-01; set V=12.0.0-SNAPSHOT): this commit is upstream's fix #17070.
- Tested on Lucene branch_11x 9ac6abeadeef (a commit of 2026-11-30): the test passes, with assertions on and off (run on 2026-12-01; V as printed): the cherry-pick of the fix to branch_11x.
- Recorded outcome of run 1 on Lucene main 645d4fe14a20: 1 test(s) run, 1 failed.
- Upstream fixed this finding: #17070 was merged into main on 2026-11-30 as cebd99d6c945 and cherry-picked to branch_11x the same day as 9ac6abeadeef (see Fixed upstream above). On builds with the fix the test passes: on builds of main cebd99d6c945 (set V=12.0.0-SNAPSHOT) and of branch_11x 9ac6abeadeef (V as printed) the class reports 1 test found and 1 successful. To see the finding, run the commands on a build without the fix: on a build of main b2ee33a102f1 (V=12.0.0-SNAPSHOT), a commit from before the fix, the class reports 1 test found and 1 failed, with 'expected:&lt;[학교]&gt; but was:&lt;[학교, 가]&gt;'. Without a build: put lucene-core-10.6.0.jar, lucene-codecs-10.6.0.jar, lucene-test-framework-10.6.0.jar, lucene-analysis-common-10.6.0.jar and lucene-analysis-nori-10.6.0.jar (Maven Central, org.apache.lucene) in place of the five $LUCENE jars and set V=10.6.0; the 10.6.0 release fails the test with the same message. Each of these runs, made on 2026-12-01, gave the same result with and without assertions. Not new in 11.0: the releases from 10.0.0 to 10.6.0 have the finding (the Affected text of the finding names the runs).
- This finding was re-run on Lucene main 141dd7d501be on 2026-12-03: it no longer reproduces there; in the commands below, V=12.0.0-SNAPSHOT on a build of main 141dd7d501be.
- How to read the outcome: a failing test is the finding reproducing: the test ends with java.lang.AssertionError: expected:&lt;[학교]&gt; but was:&lt;[학교, 가]&gt;; on the builds with upstream's fix that the note names, the test passes.
- Seeds: a rerun with the same seed replays the same random choices. Assertions off (-da -dsa -Dtests.asserts=false) is the production-like setting.

```bash
# Lucene checkout at the tested commit, built with: ./gradlew --no-daemon assemble   (JDK 25)
LUCENE=/path/to/lucene; V=11.0.0-SNAPSHOT
CP=$LUCENE/lucene/core/build/libs/lucene-core-$V.jar
CP=$CP:$LUCENE/lucene/codecs/build/libs/lucene-codecs-$V.jar
CP=$CP:$LUCENE/lucene/test-framework/build/libs/lucene-test-framework-$V.jar
CP=$CP:$LUCENE/lucene/analysis/common/build/libs/lucene-analysis-common-$V.jar
CP=$CP:$LUCENE/lucene/analysis/nori/build/libs/lucene-analysis-nori-$V.jar
CP=$CP:randomizedtesting-runner-2.9.2.jar:junit-4.13.2.jar:hamcrest-3.0.jar   # test-framework dependencies (Maven Central)
CP=$CP:junit-platform-console-standalone-6.1.3.jar   # JUnit Platform console launcher (Maven Central)

javac -d classes -cp "$CP" $(find src -name '*.java')

# run 1: assertions on, seed DEADBEEF
java -ea -esa --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -Dtests.seed=DEADBEEF \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.analysis.ko.TestUserNounParticle
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
