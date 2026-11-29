package org.apache.lucene.index;

import java.io.IOException;
import org.apache.lucene.codecs.Codec;
import org.apache.lucene.codecs.DocValuesConsumer;
import org.apache.lucene.codecs.DocValuesFormat;
import org.apache.lucene.codecs.DocValuesProducer;
import org.apache.lucene.codecs.FilterCodec;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.NumericDocValuesField;
import org.apache.lucene.search.DocIdSetIterator;
import org.apache.lucene.search.Sort;
import org.apache.lucene.search.SortField;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;
import org.apache.lucene.tests.util.LuceneTestCase;
import org.apache.lucene.tests.util.TestUtil;
import org.apache.lucene.util.FixedBitSet;

public class TestSortedFlushIntoBitSetShortDestination extends LuceneTestCase {

  public void testIntoBitSetWithDestinationCoveringReturnedDocs() throws IOException {
    FixedBitSet bits = new FixedBitSet(1);
    DocValuesFormat in = TestUtil.getDefaultDocValuesFormat();
    DocValuesFormat format =
        new DocValuesFormat(in.getName()) {
          @Override
          public DocValuesConsumer fieldsConsumer(SegmentWriteState state) throws IOException {
            DocValuesConsumer c = in.fieldsConsumer(state);
            return new DocValuesConsumer() {
              @Override
              public void addNumericField(FieldInfo field, DocValuesProducer values)
                  throws IOException {
                NumericDocValues it = values.getNumeric(field);
                it.nextDoc();
                // expected: sets bit 0, the only doc the iterator returns; actual: throws
                it.intoBitSet(DocIdSetIterator.NO_MORE_DOCS, bits, 0);
                c.addNumericField(field, values);
              }

              @Override
              public void addBinaryField(FieldInfo f, DocValuesProducer v) throws IOException {
                c.addBinaryField(f, v);
              }

              @Override
              public void addSortedField(FieldInfo f, DocValuesProducer v) throws IOException {
                c.addSortedField(f, v);
              }

              @Override
              public void addSortedNumericField(FieldInfo f, DocValuesProducer v)
                  throws IOException {
                c.addSortedNumericField(f, v);
              }

              @Override
              public void addSortedSetField(FieldInfo f, DocValuesProducer v) throws IOException {
                c.addSortedSetField(f, v);
              }

              @Override
              public void close() throws IOException {
                c.close();
              }
            };
          }

          @Override
          public DocValuesProducer fieldsProducer(SegmentReadState state) throws IOException {
            return in.fieldsProducer(state);
          }
        };
    Codec codec =
        new FilterCodec(TestUtil.getDefaultCodec().getName(), TestUtil.getDefaultCodec()) {
          @Override
          public DocValuesFormat docValuesFormat() {
            return format;
          }
        };
    IndexWriterConfig iwc =
        new IndexWriterConfig()
            .setCodec(codec)
            .setIndexSort(new Sort(new SortField("n", SortField.Type.LONG)));
    try (Directory dir = new ByteBuffersDirectory();
        IndexWriter w = new IndexWriter(dir, iwc)) {
      w.addDocument(new Document());
      Document doc = new Document();
      doc.add(new NumericDocValuesField("n", -1));
      w.addDocument(doc);
      w.commit();
    }
    assertTrue(bits.get(0));
  }
}
