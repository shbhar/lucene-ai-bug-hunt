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
package org.apache.lucene.index;

import java.io.IOException;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.StringField;
import org.apache.lucene.store.Directory;
import org.apache.lucene.tests.util.LuceneTestCase;

public class TestAddIndexesPostingsReadIOException extends LuceneTestCase {

  public void testPostingsReadFailureSurfacesAsIOException() throws IOException {
    try (Directory source = newDirectory();
        Directory target = newDirectory()) {
      try (IndexWriter w = new IndexWriter(source, new IndexWriterConfig())) {
        Document doc = new Document();
        doc.add(new StringField("f", "a", Field.Store.NO));
        w.addDocument(doc);
      }
      try (DirectoryReader reader = DirectoryReader.open(source);
          IndexWriter w =
              new IndexWriter(
                  target, new IndexWriterConfig().setMergeScheduler(new SerialMergeScheduler()))) {
        LeafReader leaf = getOnlyLeafReader(reader);
        Terms terms = leaf.terms("f");
        LeafReader failing =
            new FilterLeafReader(leaf) {
              @Override
              public Terms terms(String field) {
                return new FilterTerms(terms) {
                  @Override
                  public TermsEnum iterator() throws IOException {
                    return new FilterTermsEnum(super.iterator()) {
                      @Override
                      public PostingsEnum postings(PostingsEnum reuse, int flags)
                          throws IOException {
                        return new FilterPostingsEnum(super.postings(null, flags)) {
                          @Override
                          public int nextDoc() throws IOException {
                            throw new IOException("simulated read failure");
                          }
                        };
                      }
                    };
                  }
                };
              }

              @Override
              public CacheHelper getCoreCacheHelper() {
                return null;
              }

              @Override
              public CacheHelper getReaderCacheHelper() {
                return null;
              }
            };
        // expected: the declared IOException; actual: a RuntimeException wrapping it
        expectThrows(IOException.class, () -> w.addIndexes(SlowCodecReaderWrapper.wrap(failing)));
      }
    }
  }
}
