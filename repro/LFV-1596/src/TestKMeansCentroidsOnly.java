import java.util.List;
import org.apache.lucene.index.FloatVectorValues;
import org.apache.lucene.sandbox.codecs.quantization.KMeans;
import org.apache.lucene.tests.util.LuceneTestCase;

public class TestKMeansCentroidsOnly extends LuceneTestCase {

  // expected: one cluster of (1,2) and (3,4) has the centroid (2,3); actual: (0,0)
  public void testOneClusterWithoutAssignment() throws Exception {
    FloatVectorValues vectors =
        FloatVectorValues.fromFloats(List.of(new float[] {1, 2}, new float[] {3, 4}), 2);
    int numClusters = 1;
    boolean assignCentroidsToVectors = false;
    KMeans.Results results =
        KMeans.cluster(
            vectors,
            numClusters,
            assignCentroidsToVectors,
            42L,
            KMeans.KmeansInitializationMethod.PLUS_PLUS,
            false,
            KMeans.DEFAULT_RESTARTS,
            KMeans.DEFAULT_ITRS,
            KMeans.DEFAULT_SAMPLE_SIZE);
    assertArrayEquals(new float[] {2, 3}, results.centroids()[0], 0f);
  }
}
