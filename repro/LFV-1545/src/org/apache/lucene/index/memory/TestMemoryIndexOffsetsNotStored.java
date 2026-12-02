package org.apache.lucene.index.memory;

import org.apache.lucene.index.LeafReader;
import org.apache.lucene.index.PostingsEnum;
import org.apache.lucene.index.Term;
import org.apache.lucene.tests.analysis.MockAnalyzer;
import org.apache.lucene.tests.util.LuceneTestCase;

public class TestMemoryIndexOffsetsNotStored extends LuceneTestCase {

  public void testOffsetGettersWithoutStoredOffsets() throws Exception {
    MemoryIndex mi = new MemoryIndex();
    mi.addField("f", "alpha beta", new MockAnalyzer(random()));
    LeafReader reader = (LeafReader) mi.createSearcher().getIndexReader();
    PostingsEnum postings = reader.postings(new Term("f", "beta"), PostingsEnum.OFFSETS);
    assertEquals(0, postings.nextDoc());
    assertEquals(1, postings.nextPosition());
    // expected -1 and -1 (PostingsEnum: "or -1 if offsets were not indexed"); actual 0 and 0
    assertEquals(
        "startOffset=-1 endOffset=-1",
        "startOffset=" + postings.startOffset() + " endOffset=" + postings.endOffset());
  }
}
