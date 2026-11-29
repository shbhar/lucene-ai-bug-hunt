package org.apache.lucene.index;

import java.io.IOException;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.NumericDocValuesField;
import org.apache.lucene.document.StringField;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.apache.lucene.store.FilterDirectory;
import org.apache.lucene.store.IOContext;
import org.apache.lucene.store.IndexInput;
import org.apache.lucene.tests.util.LuceneTestCase;

public class TestIndexOpensAfterFailedReopen extends LuceneTestCase {

  public void testIndexOpensAfterFailedReopen() throws Exception {
    Directory dir =
        new FilterDirectory(FSDirectory.open(createTempDir())) {
          boolean failed;

          @Override
          public IndexInput openInput(String name, IOContext context) throws IOException {
            // The one injected IOException of this test is thrown the first time that a file whose
            // name starts with _0_2 (the second update's write makes these files) is opened.
            if (failed == false && name.startsWith("_0_2")) {
              failed = true;
              throw new IOException("simulated: cannot open " + name);
            }
            return super.openInput(name, context);
          }
        };
    IndexWriter w = new IndexWriter(dir, new IndexWriterConfig());
    Document doc = new Document();
    doc.add(new StringField("id", "a", Field.Store.NO));
    doc.add(new NumericDocValuesField("f", 1));
    w.addDocument(doc);
    w.updateNumericDocValue(new Term("id", "a"), "f", 2);
    w.commit();

    // An update that removes the value: its write rewrites the whole column (the _0_2 files).
    w.updateDocValues(new Term("id", "a"), new NumericDocValuesField("f", (Long) null));
    expectThrows(IOException.class, w::commit);
    assertNull(w.getTragicException());

    // One more update that sets the field, then commit() and close().
    w.updateNumericDocValue(new Term("id", "a"), "f", 3);
    w.commit();
    w.close();

    // The test expects the index to open and the document to have the value 3.
    try (DirectoryReader r = DirectoryReader.open(dir)) {
      NumericDocValues values = r.leaves().get(0).reader().getNumericDocValues("f");
      assertTrue(values.advanceExact(0));
      assertEquals(3, values.longValue());
    }
    dir.close();
  }
}
