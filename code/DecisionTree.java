import java.io.Serializable;
import java.util.List;

public class DecisionTree implements Serializable {
    private static final long serialVersionUID = 1L;
    private TreeNode root;

    public DecisionTree grow(List<TrainingExample> sample) {
        // TODO: Build root recursively using the current subset, random candidate
        // features and weighted Gini. Stop at pure nodes or no positive gain.
        throw new UnsupportedOperationException("Tree construction still needs implementation");
    }

    public Category predict(double[] features) {
        if (root == null) throw new IllegalStateException("Train the tree first");
        return root.predict(features);
    }
}
