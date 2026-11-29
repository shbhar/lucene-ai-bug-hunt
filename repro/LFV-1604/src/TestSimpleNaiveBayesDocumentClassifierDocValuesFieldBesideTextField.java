import static org.junit.Assert.assertEquals;

import java.util.Map;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.classification.document.SimpleNaiveBayesDocumentClassifier;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.SortedDocValuesField;
import org.apache.lucene.document.StringField;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;
import org.apache.lucene.util.BytesRef;
import org.junit.Test;

public class TestSimpleNaiveBayesDocumentClassifierDocValuesFieldBesideTextField {

  @Test
  public void testDocValuesFieldOfTheSameNameBesideIndexedTextField() throws Exception {
    try (Directory dir = new ByteBuffersDirectory();
        Analyzer analyzer = new StandardAnalyzer()) {
      try (IndexWriter writer = new IndexWriter(dir, new IndexWriterConfig(analyzer))) {
        Document example = new Document();
        example.add(new TextField("text", "blue sky", Field.Store.NO));
        example.add(new StringField("class", "nature", Field.Store.NO));
        writer.addDocument(example);
      }
      try (DirectoryReader reader = DirectoryReader.open(dir)) {
        SimpleNaiveBayesDocumentClassifier classifier =
            new SimpleNaiveBayesDocumentClassifier(
                reader, null, "class", Map.of("text", analyzer), "text");
        Document doc = new Document();
        doc.add(new TextField("text", "blue sky", Field.Store.NO));
        doc.add(new SortedDocValuesField("text", new BytesRef("blue sky")));
        // Expected: the class "nature". Actual: NullPointerException in getTokenArray.
        assertEquals("nature", classifier.assignClass(doc).assignedClass().utf8ToString());
      }
    }
  }
}
