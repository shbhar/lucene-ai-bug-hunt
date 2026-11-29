package org.apache.lucene.sandbox.codecs.idversion;

import java.util.Locale;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.FieldType;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexOptions;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.index.PostingsEnum;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;
import org.apache.lucene.tests.analysis.CannedTokenStream;
import org.apache.lucene.tests.analysis.Token;
import org.apache.lucene.tests.util.LuceneTestCase;
import org.apache.lucene.tests.util.TestUtil;
import org.apache.lucene.util.BytesRef;

public class TestIDVersionSeekExactAfterFastVersionMiss extends LuceneTestCase {

  public void testSeekExactAfterAVersionMissOnAnotherId() throws Exception {
    try (Directory dir = new ByteBuffersDirectory();
        IndexWriter w =
            new IndexWriter(
                dir,
                new IndexWriterConfig()
                    .setCodec(TestUtil.alwaysPostingsFormat(new IDVersionPostingsFormat())))) {
      w.addDocument(doc("zz", 7));
      for (int i = 0; i < 25; i++) {
        w.addDocument(doc(String.format(Locale.ROOT, "id%02d", i), 7));
      }
      try (DirectoryReader r = DirectoryReader.open(w)) {
        IDVersionSegmentTermsEnum termsEnum =
            (IDVersionSegmentTermsEnum) getOnlyLeafReader(r).terms("id").iterator();
        assertEquals(new BytesRef("id00"), termsEnum.next());
        assertFalse(termsEnum.seekExact(new BytesRef("id01"), 8));
        assertTrue(termsEnum.seekExact(new BytesRef("id00")));
        // expected: 1, the document of "id00"; actual: 0 (with assertions on, the seek above throws)
        assertEquals(1, termsEnum.postings(null, PostingsEnum.NONE).nextDoc());
      }
    }
  }

  private static Document doc(String id, long version) {
    BytesRef payload = new BytesRef(8);
    IDVersionPostingsFormat.longToBytes(version, payload);
    Token token = new Token(id, 0, id.length());
    token.setPayload(payload);
    FieldType type = new FieldType();
    type.setIndexOptions(IndexOptions.DOCS_AND_FREQS_AND_POSITIONS);
    Document doc = new Document();
    doc.add(new Field("id", new CannedTokenStream(token), type));
    return doc;
  }
}
