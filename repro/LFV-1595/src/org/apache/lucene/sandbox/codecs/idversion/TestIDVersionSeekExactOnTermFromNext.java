package org.apache.lucene.sandbox.codecs.idversion;

import java.util.Locale;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.store.Directory;
import org.apache.lucene.tests.analysis.CannedTokenStream;
import org.apache.lucene.tests.analysis.Token;
import org.apache.lucene.tests.util.LuceneTestCase;
import org.apache.lucene.tests.util.TestUtil;
import org.apache.lucene.util.BytesRef;

public class TestIDVersionSeekExactOnTermFromNext extends LuceneTestCase {

  public void testSeekExactWithVersionOnTheTermThatNextReturned() throws Exception {
    BytesRef version7 = new BytesRef(8);
    IDVersionPostingsFormat.longToBytes(7, version7);
    try (Directory dir = newDirectory();
        IndexWriter w =
            new IndexWriter(
                dir,
                new IndexWriterConfig()
                    .setCodec(TestUtil.alwaysPostingsFormat(new IDVersionPostingsFormat())))) {
      for (int i = 0; i < 26; i++) {
        String id = i < 25 ? String.format(Locale.ROOT, "a%02d", i) : "b";
        Token token = new Token(id, 0, id.length());
        token.setPayload(version7);
        Document doc = new Document();
        doc.add(new TextField("id", new CannedTokenStream(token)));
        w.addDocument(doc);
      }
      try (DirectoryReader r = DirectoryReader.open(w)) {
        IDVersionSegmentTermsEnum termsEnum =
            (IDVersionSegmentTermsEnum) getOnlyLeafReader(r).terms("id").iterator();
        assertEquals(new BytesRef("a00"), termsEnum.next());
        // expected: true ("a00" is indexed with version 7, above the bound 6); actual: false
        assertTrue(termsEnum.seekExact(new BytesRef("a00"), 6));
      }
    }
  }
}
