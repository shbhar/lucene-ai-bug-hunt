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
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FilterDirectory;
import org.apache.lucene.store.IOContext;
import org.apache.lucene.store.IndexInput;
import org.apache.lucene.tests.util.LuceneTestCase;

public class TestIndexWriterFromReaderCommitReadFailure extends LuceneTestCase {

  public void testReadFailureOfReadersCommitIsIOException() throws IOException {
    AtomicBoolean fail = new AtomicBoolean();
    try (Directory dir =
        new FilterDirectory(new ByteBuffersDirectory()) {
          @Override
          public IndexInput openInput(String name, IOContext context) throws IOException {
            if (fail.get() && name.startsWith(IndexFileNames.SEGMENTS)) {
              throw new IOException("simulated I/O error on " + name);
            }
            return in.openInput(name, context);
          }
        }) {
      new IndexWriter(dir, new IndexWriterConfig()).close();
      try (DirectoryReader reader = DirectoryReader.open(dir)) {
        IndexWriterConfig config = new IndexWriterConfig().setIndexCommit(reader.getIndexCommit());
        fail.set(true);
        // expected: IOException; actual: IllegalArgumentException "the provided reader is stale"
        expectThrows(IOException.class, () -> new IndexWriter(dir, config));
      }
    }
  }
}
