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

import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.NumericDocValuesField;
import org.apache.lucene.document.StringField;
import org.apache.lucene.search.Sort;
import org.apache.lucene.search.SortField;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;
import org.apache.lucene.tests.util.LuceneTestCase;

public class TestSortingCodecReaderSoftDeletes extends LuceneTestCase {

  private static Document doc(String id, long sortValue) {
    Document doc = new Document();
    doc.add(new StringField("id", id, Field.Store.NO));
    doc.add(new NumericDocValuesField("sort", sortValue));
    return doc;
  }

  public void testResortSoftDeletesWithAddIndexes() throws Exception {
    Sort sort = new Sort(new SortField("sort", SortField.Type.LONG));
    try (Directory src = new ByteBuffersDirectory();
        Directory dst = new ByteBuffersDirectory()) {
      // NoMergePolicy keeps the soft-deleted document in the source segment
      IndexWriterConfig srcConfig =
          new IndexWriterConfig()
              .setSoftDeletesField("_soft")
              .setMergePolicy(NoMergePolicy.INSTANCE);
      try (IndexWriter w = new IndexWriter(src, srcConfig)) {
        w.addDocument(doc("a", 7));
        w.addDocument(doc("b", 3));
        w.softUpdateDocument(
            new Term("id", "a"), doc("a", 5), new NumericDocValuesField("_soft", 1));
      }
      IndexWriterConfig iwc =
          new IndexWriterConfig()
              .setSoftDeletesField("_soft")
              .setIndexSort(sort)
              .setMergeScheduler(new SerialMergeScheduler());
      try (DirectoryReader r = DirectoryReader.open(src);
          IndexWriter w = new IndexWriter(dst, iwc)) {
        // expected: the re-sort succeeds (as with -da); actual (-ea): [_soft] is not a sort field
        w.addIndexes(SortingCodecReader.wrap((CodecReader) r.leaves().get(0).reader(), sort));
      }
    }
  }
}
