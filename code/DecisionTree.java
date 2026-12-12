
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class DecisionTree implements Serializable {

    private static final long serialVersionUID = 1L;

    private TreeNode root;
    private int maxDepth = 10;

    private boolean randomFeatures = false;
    private Random random = new Random(42);

    // Random Forest uses random features when training
    public void enableRandomFeatures(long seed) {
        randomFeatures = true;
        random = new Random(seed);
    }

    // Train the tree using student examples
    public DecisionTree grow(List<TrainingExample> sample) {

        if (sample == null || sample.isEmpty()) {
            throw new IllegalArgumentException("Training data is empty");
        }

        root = buildNode(sample, 0);
        return this;
    }

    // Predict a student's performance
    public Category predict(double[] features) {

        if (root == null) {
            throw new IllegalStateException("Train the tree first");
        }

        return root.predict(features);
    }

    // Count the LOW, MEDIUM, and HIGH students
    private int[] countCategories(List<TrainingExample> rows) {

        int[] counts = new int[3];

        for (TrainingExample row : rows) {
            counts[row.label().ordinal()]++;
        }

        return counts;
    }

    // Calculate how mixed the categories are
    private double calculateGini(int[] counts, int total) {

        if (total == 0) return 0;

        double result = 1;

        for (int count : counts) {
            double fraction = (double) count / total;
            result -= fraction * fraction;
        }

        return result;
    }

    // Check if a characteristic is categorical
    private boolean isCategorical(int feature) {

        return feature == 2 || feature == 3 ||
               feature == 4 || feature == 5 ||
               feature == 7 || feature == 8 ||
               feature == 9;
    }

    // Remember information about the best split
    private static class Split {

        int feature;
        double threshold;
        boolean categorical;

        Split(int feature, double threshold, boolean categorical) {
            this.feature = feature;
            this.threshold = threshold;
            this.categorical = categorical;
        }
    }

    // Find the best way to divide the students
    private Split selectBestSplit(List<TrainingExample> rows) {

        int total = rows.size();
        int[] allCounts = countCategories(rows);

        double bestScore = calculateGini(allCounts, total);
        Split best = null;

        // Create a list of available characteristics
        int featureCount = rows.get(0).features().length;

        List<Integer> features = new ArrayList<>();

        for (int i = 0; i < featureCount; i++) {
            features.add(i);
        }

        // Randomly choose characteristics for Random Forest
        if (randomFeatures) {
            Collections.shuffle(features, random);
        }

        int amount = randomFeatures
            ? Math.max(1, (int) Math.sqrt(featureCount))
            : featureCount;

        // Check the selected characteristics
        for (int k = 0; k < amount; k++) {

            int feature = features.get(k);

            List<TrainingExample> sorted = new ArrayList<>(rows);

            sorted.sort((a, b) ->
                Double.compare(a.feature(feature), b.feature(feature)));

            // Handle categorical characteristics
            if (isCategorical(feature)) {

                int start = 0;

                while (start < total) {

                    double value = sorted.get(start).feature(feature);
                    int[] matches = new int[3];
                    int end = start;

                    // Count students with this category
                    while (end < total &&
                           sorted.get(end).feature(feature) == value) {

                        matches[sorted.get(end).label().ordinal()]++;
                        end++;
                    }

                    int matchSize = end - start;

                    if (matchSize < total) {

                        int[] others = new int[3];

                        for (int c = 0; c < 3; c++) {
                            others[c] = allCounts[c] - matches[c];
                        }

                        // Calculate weighted Gini
                        double score = (
                            matchSize * calculateGini(matches, matchSize)
                            + (total - matchSize)
                            * calculateGini(others, total - matchSize)
                        ) / total;

                        if (score < bestScore - 0.0000001) {

                            bestScore = score;
                            best = new Split(feature, value, true);
                        }
                    }

                    start = end;
                }

            } else {

                // Handle numerical characteristics
                int[] leftCounts = new int[3];
                int[] rightCounts = allCounts.clone();

                for (int i = 0; i < total - 1; i++) {

                    int category = sorted.get(i).label().ordinal();

                    leftCounts[category]++;
                    rightCounts[category]--;

                    double current = sorted.get(i).feature(feature);
                    double next = sorted.get(i + 1).feature(feature);

                    // Skip identical values
                    if (current == next) {
                        continue;
                    }

                    int leftSize = i + 1;
                    int rightSize = total - leftSize;

                    // Calculate weighted Gini
                    double score = (
                        leftSize * calculateGini(leftCounts, leftSize)
                        + rightSize * calculateGini(rightCounts, rightSize)
                    ) / total;

                    // Keep the best split
                    if (score < bestScore - 0.0000001) {

                        bestScore = score;

                        best = new Split(
                            feature,
                            (current + next) / 2,
                            false
                        );
                    }
                }
            }
        }

        return best;
    }

    // Build the Decision Tree recursively
    private TreeNode buildNode(List<TrainingExample> rows, int depth) {

        int[] counts = countCategories(rows);

        // Stop if the categories match or tree is too deep
        if (depth >= maxDepth || rows.size() < 2 ||
            calculateGini(counts, rows.size()) == 0) {

            return new TreeNode(counts);
        }

        // Find the best split for these students
        Split split = selectBestSplit(rows);

        // Stop if no better split was found
        if (split == null) {
            return new TreeNode(counts);
        }

        List<TrainingExample> left = new ArrayList<>();
        List<TrainingExample> right = new ArrayList<>();

        // Separate students into two groups
        for (TrainingExample row : rows) {

            double value = row.feature(split.feature);

            boolean goLeft = split.categorical
                ? value == split.threshold
                : value <= split.threshold;

            if (goLeft) {
                left.add(row);
            } else {
                right.add(row);
            }
        }

        // Stop if either group is empty
        if (left.isEmpty() || right.isEmpty()) {
            return new TreeNode(counts);
        }

        // Create the branches
        return new TreeNode(
            split.feature,
            split.threshold,
            split.categorical,
            buildNode(left, depth + 1),
            buildNode(right, depth + 1)
        );
    }
}

