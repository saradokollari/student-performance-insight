
import java.io.Serializable;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class DecisionTree implements Serializable {

    private static final long serialVersionUID = 1L;

    private TreeNode root;
    private int maxDepth = 10;

    private boolean randomFeatures = false;
    private Random random = new Random(42);

    // Random Forest can turn on random feature selection
    public void enableRandomFeatures(long seed) {
        randomFeatures = true;
        random = new Random(seed);
    }

    // Train using the team's TrainingExample records
    public DecisionTree grow(List<TrainingExample> sample) {

        if (sample == null || sample.isEmpty()) {
            throw new IllegalArgumentException("Training data is empty");
        }

        double[][] students = new double[sample.size()][];
        Category[] grades = new Category[sample.size()];

        for (int i = 0; i < sample.size(); i++) {
            students[i] = sample.get(i).features();
            grades[i] = sample.get(i).label();
        }

        root = build(students, grades, 0);
        return this;
    }

    // Predict the student's category
    public Category predict(double[] features) {

        if (root == null) {
            throw new IllegalStateException("Train the tree first");
        }

        return root.predict(features);
    }

    // Gini tells us how mixed the categories are
    private double gini(int[] counts, int total) {

        if (total == 0) return 0;

        double result = 1;

        for (int count : counts) {
            double fraction = (double) count / total;
            result -= fraction * fraction;
        }

        return result;
    }

    private double calculateGini(Category[] grades) {

        int[] counts = new int[3];

        for (Category grade : grades) {
            counts[grade.ordinal()]++;
        }

        return gini(counts, grades.length);
    }

    // In a tie, use LOW before MEDIUM before HIGH
    private Category mostCommon(Category[] grades) {

        int[] counts = new int[3];

        for (Category grade : grades) {
            counts[grade.ordinal()]++;
        }

        int winner = 0;

        for (int i = 1; i < counts.length; i++) {
            if (counts[i] > counts[winner]) {
                winner = i;
            }
        }

        return Category.values()[winner];
    }

    // Indices follow the team's ten-feature order
    private boolean isCategorical(int feature) {

        return feature == 2 || feature == 3 ||
               feature == 4 || feature == 5 ||
               feature == 7 || feature == 8 ||
               feature == 9;
    }

    // Decide which branch the student follows
    private boolean goesLeft(double[] student, int feature,
                             double threshold, boolean categorical) {

        if (categorical) {
            return student[feature] == threshold;
        }

        return student[feature] <= threshold;
    }

    // Build the tree automatically
    private TreeNode build(double[][] students,
                           Category[] grades, int depth) {

        Category prediction = mostCommon(grades);

        // Stop if grades match or the tree is too deep
        if (calculateGini(grades) == 0 ||
            depth >= maxDepth || grades.length < 2) {

            return new TreeNode(prediction);
        }

        int total = grades.length;

        int bestFeature = -1;
        double bestThreshold = 0;
        boolean bestCategorical = false;
        double bestGini = calculateGini(grades);

        // Choose random features for Random Forest trees
        boolean[] chosen = new boolean[students[0].length];

        if (randomFeatures) {

            int amount = Math.max(1,
                (int) Math.sqrt(chosen.length));

            int selected = 0;

            while (selected < amount) {

                int feature = random.nextInt(chosen.length);

                if (!chosen[feature]) {
                    chosen[feature] = true;
                    selected++;
                }
            }

        } else {
            Arrays.fill(chosen, true);
        }

        // Check each selected characteristic
        for (int feature = 0; feature < chosen.length; feature++) {

            if (!chosen[feature]) continue;

            double[][] sorted = new double[total][2];

            int[] leftCounts = new int[3];
            int[] rightCounts = new int[3];

            for (int i = 0; i < total; i++) {

                sorted[i][0] = students[i][feature];
                sorted[i][1] = grades[i].ordinal();

                rightCounts[grades[i].ordinal()]++;
            }

            // Sort students by the current characteristic
            Arrays.sort(sorted,
                (a, b) -> Double.compare(a[0], b[0]));

            // Handle categorical characteristics
            if (isCategorical(feature)) {

                for (int i = 0; i < total; i++) {

                    double value = sorted[i][0];

                    // Skip categories already checked
                    if (i > 0 && value == sorted[i - 1][0]) {
                        continue;
                    }

                    int[] matches = new int[3];
                    int[] others = new int[3];

                    int matchSize = 0;

                    for (int j = 0; j < total; j++) {

                        int grade = (int) sorted[j][1];

                        if (sorted[j][0] == value) {
                            matches[grade]++;
                            matchSize++;
                        } else {
                            others[grade]++;
                        }
                    }

                    if (matchSize == total) continue;

                    // Calculate Gini for the category split
                    double score = (
                        matchSize * gini(matches, matchSize)
                        + (total - matchSize)
                        * gini(others, total - matchSize)
                    ) / total;

                    if (score < bestGini - 0.0000001) {

                        bestGini = score;
                        bestFeature = feature;
                        bestThreshold = value;
                        bestCategorical = true;
                    }
                }

            } else {

                // Handle numerical characteristics
                for (int i = 0; i < total - 1; i++) {

                    int grade = (int) sorted[i][1];

                    leftCounts[grade]++;
                    rightCounts[grade]--;

                    if (sorted[i][0] == sorted[i + 1][0]) {
                        continue;
                    }

                    int leftSize = i + 1;
                    int rightSize = total - leftSize;

                    double score = (
                        leftSize * gini(leftCounts, leftSize)
                        + rightSize * gini(rightCounts, rightSize)
                    ) / total;

                    // Remember the best split
                    if (score < bestGini - 0.0000001) {

                        bestGini = score;
                        bestFeature = feature;

                        bestThreshold =
                            (sorted[i][0] + sorted[i + 1][0]) / 2;

                        bestCategorical = false;
                    }
                }
            }
        }

        // Stop if no better split exists
        if (bestFeature == -1) {
            return new TreeNode(prediction);
        }

        // Count students going left
        int leftSize = 0;

        for (double[] student : students) {

            if (goesLeft(student, bestFeature,
                         bestThreshold, bestCategorical)) {

                leftSize++;
            }
        }

        // Create the two groups
        double[][] leftStudents = new double[leftSize][];
        double[][] rightStudents = new double[total - leftSize][];

        Category[] leftGrades = new Category[leftSize];
        Category[] rightGrades = new Category[total - leftSize];

        int left = 0;
        int right = 0;

        // Separate the students into two groups
        for (int i = 0; i < total; i++) {

            if (goesLeft(students[i], bestFeature,
                         bestThreshold, bestCategorical)) {

                leftStudents[left] = students[i];
                leftGrades[left] = grades[i];
                left++;

            } else {

                rightStudents[right] = students[i];
                rightGrades[right] = grades[i];
                right++;
            }
        }

        // Build the left and right branches
        return new TreeNode(
            bestFeature,
            bestThreshold,
            bestCategorical,
            build(leftStudents, leftGrades, depth + 1),
            build(rightStudents, rightGrades, depth + 1)
        );
    }
}
