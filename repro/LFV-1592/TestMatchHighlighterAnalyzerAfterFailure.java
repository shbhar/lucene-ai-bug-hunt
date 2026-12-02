/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.lucene.search.matchhighlight;

import java.util.List;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.custom.CustomAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.StringField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.index.Term;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.TermQuery;
import org.apache.lucene.store.Directory;
import org.apache.lucene.tests.util.LuceneTestCase;

public class TestMatchHighlighterAnalyzerAfterFailure extends LuceneTestCase {

  public void testAnalyzerUsableAfterFailedHighlight() throws Exception {
    Analyzer analyzer =
        CustomAnalyzer.builder()
            .withTokenizer("whitespace")
            .addTokenFilter("delimitedTermFrequency")
            .build();
    try (Directory dir = newDirectory()) {
      try (IndexWriter writer = new IndexWriter(dir, new IndexWriterConfig())) {
        for (String tag : new String[] {"new|york", "boston"}) {
          Document doc = new Document();
          doc.add(new StringField("tag", tag, Field.Store.YES));
          writer.addDocument(doc);
        }
      }
      try (DirectoryReader reader = DirectoryReader.open(dir)) {
        IndexSearcher searcher = new IndexSearcher(reader);
        MatchHighlighter highlighter =
            new MatchHighlighter(searcher, analyzer)
                .appendFieldHighlighter(
                    FieldValueHighlighters.highlighted(
                        100, 1, new PassageFormatter("...", ">", "<"), "tag"::equals));
        Query refused = new TermQuery(new Term("tag", "new|york"));
        expectThrows(
            Exception.class, () -> highlighter.highlight(searcher.search(refused, 1), refused));
        Query healthy = new TermQuery(new Term("tag", "boston"));
        // expected [>boston<]; actual IllegalStateException "... close() call missing"
        assertEquals(
            List.of(">boston<"),
            highlighter
                .highlight(searcher.search(healthy, 1), healthy)
                .findFirst()
                .orElseThrow()
                .fields
                .get("tag"));
      }
    }
  }
}
