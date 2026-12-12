
import java.io.Serializable;

public class TreeNode implements Serializable {

    private static final long serialVersionUID = 1L;

    int featureIndex;
    double threshold;
    boolean categorical;

    Category prediction;

    TreeNode left;
    TreeNode right;

    // Final prediction
    public TreeNode(Category prediction) {
        this.prediction = prediction;
    }

    // Create a decision node
    public TreeNode(int featureIndex, double threshold,
                    boolean categorical,
                    TreeNode left, TreeNode right) {

        this.featureIndex = featureIndex;
        this.threshold = threshold;
        this.categorical = categorical;
        this.left = left;
        this.right = right;
    }

    // Check if this is a final prediction
    public boolean isLeaf() {
        return left == null && right == null;
    }

    // Predict student performance
    public Category predict(double[] features) {

        if (isLeaf()) {
            return prediction;
        }

        boolean goLeft;

        if (categorical) {
            goLeft = features[featureIndex] == threshold;
        } else {
            goLeft = features[featureIndex] <= threshold;
        }

        if (goLeft) {
            return left.predict(features);
        } else {
            return right.predict(features);
        }
    }
}
