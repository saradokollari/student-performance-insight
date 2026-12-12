
import java.io.Serializable;

public class TreeNode implements Serializable {

    private static final long serialVersionUID = 1L;

    int featureIndex;
    double threshold;
    boolean categorical;

    TreeNode left;
    TreeNode right;

    // Counts of Low, Medium, and High students
    int[] categoryCounts;

    // Create a leaf node with category counts
    public TreeNode(int[] counts) {
        categoryCounts = counts.clone();
    }

    // Keep compatibility with our earlier code
    public TreeNode(Category prediction) {
        categoryCounts = new int[3];
        categoryCounts[prediction.ordinal()] = 1;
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

    // Check if this is a leaf node
    public boolean isLeaf() {
        return left == null && right == null;
    }

    // Predict a student's category
    public Category predict(double[] features) {

        if (isLeaf()) {

            // Find the category with the highest count
            int winner = 0;

            for (int i = 1; i < 3; i++) {
                if (categoryCounts[i] > categoryCounts[winner]) {
                    winner = i;
                }
            }

            return Category.values()[winner];
        }

        // Choose which branch to follow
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

}
