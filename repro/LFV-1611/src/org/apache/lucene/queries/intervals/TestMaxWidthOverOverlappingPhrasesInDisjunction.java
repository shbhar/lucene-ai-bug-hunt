package org.apache.lucene.queries.intervals;

import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.tests.util.LuceneTestCase;

public class TestMaxWidthOverOverlappingPhrasesInDisjunction extends LuceneTestCase {

  public void testContainedByPhraseBesideMaxWidthOverOverlappingPhrases() throws Exception {
    try (ByteBuffersDirectory dir = new ByteBuffersDirectory();
        IndexWriter w = new IndexWriter(dir, new IndexWriterConfig())) {
      Document doc = new Document();
      doc.add(new TextField("f", "a b c x", Field.Store.NO));
      w.addDocument(doc);
      try (DirectoryReader r = DirectoryReader.open(w)) {
        IndexSearcher searcher = new IndexSearcher(r);
        IntervalsSource abc =
            Intervals.maxwidth(
                4, Intervals.unordered(Intervals.phrase("a", "b"), Intervals.phrase("b", "c")));
        IntervalsSource abcx = Intervals.phrase("a", "b", "c", "x");
        IntervalsSource source =
            Intervals.containedBy(Intervals.term("x"), Intervals.or(abc, abcx));
        // expected 1 (x is inside the phrase "a b c x", one of the two alternatives); actual 0
        assertEquals(source.toString(), 1, searcher.count(new IntervalQuery("f", source)));
      }
    }
  }
}
