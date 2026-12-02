import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;

import java.io.IOException;
import java.io.Reader;
import java.util.Map;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.classification.document.SimpleNaiveBayesDocumentClassifier;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;
import org.junit.Test;

public class TestSimpleNaiveBayesDocumentClassifierAfterFailedAnalysis {

  @Test
  public void testClassifiesAfterFailedAnalysis() throws Exception {
    Analyzer analyzer = new StandardAnalyzer();
    Directory dir = new ByteBuffersDirectory();
    try (IndexWriter writer = new IndexWriter(dir, new IndexWriterConfig(analyzer))) {
      Document example = new Document();
      example.add(new TextField("text", "red apple", Field.Store.NO));
      example.add(new TextField("cat", "food", Field.Store.NO));
      writer.addDocument(example);
    }
    try (DirectoryReader reader = DirectoryReader.open(dir)) {
      SimpleNaiveBayesDocumentClassifier classifier =
          new SimpleNaiveBayesDocumentClassifier(
              reader, null, "cat", Map.of("text", analyzer), "text");
      Reader failing =
          new Reader() {
            @Override
            public int read(char[] cbuf, int off, int len) throws IOException {
              throw new IOException("read failed");
            }

            @Override
            public void close() {}
          };
      Document unreadable = new Document();
      unreadable.add(new TextField("text", failing));
      assertThrows(IOException.class, () -> classifier.assignClass(unreadable));

      Document healthy = new Document();
      healthy.add(new TextField("text", "red apple", Field.Store.NO));
      // expected: a class; actual: IllegalStateException "... close() call missing"
      assertNotNull(classifier.assignClass(healthy));
    }
  }
}
