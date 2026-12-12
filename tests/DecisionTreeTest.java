import java.util.ArrayList;
import java.util.List;

// Simple tests for DecisionTree and TreeNode. No JUnit needed.
public class DecisionTreeTest {

    private static void check(boolean condition, String testName) {
        if (!condition) {
            throw new AssertionError("FAIL: " + testName);
        }
        System.out.println("PASS: " + testName);
    }

    // Ten features, in the order used by our project.
    private static double[] student(double hours, double attendance) {
        return new double[] { hours, attendance, 1, 1, 0, 0, 16, 0, 3, 0 };
    }

    private static void testSixStudents() {
        double[][] values = {
            student(1, 60), student(2, 90), student(3, 60),
            student(4, 90), student(5, 60), student(6, 90)
        };
        Category[] labels = {
            Category.LOW, Category.LOW, Category.MEDIUM,
            Category.HIGH, Category.MEDIUM, Category.HIGH
        };

        List<TrainingExample> sample = new ArrayList<>();
        for (int i = 0; i < values.length; i++) {
            sample.add(new TrainingExample(values[i], labels[i]));
        }

        DecisionTree tree = new DecisionTree().grow(sample);
        for (int i = 0; i < values.length; i++) {
            check(tree.predict(values[i]) == labels[i],
                "Six-student example S" + (i + 1));
        }
    }

    private static void testTreeNodeBoundaries() {
        // Manually build the tree from Assignment 3.
        // Hours <= 2.5: LOW; otherwise attendance <= 75: MEDIUM; else HIGH.
        TreeNode root = new TreeNode(0, 2.5, false,
            new TreeNode(new int[] { 2, 0, 0 }),
            new TreeNode(1, 75, false,
                new TreeNode(new int[] { 0, 2, 0 }),
                new TreeNode(new int[] { 0, 0, 2 })));

        double[][] values = {
            student(2.49, 90), student(2.5, 90), student(2.51, 90),
            student(4, 74.99), student(4, 75), student(4, 75.01)
        };
        Category[] expected = {
            Category.LOW, Category.LOW, Category.HIGH,
            Category.MEDIUM, Category.MEDIUM, Category.HIGH
        };

        for (int i = 0; i < values.length; i++) {
            check(root.predict(values[i]) == expected[i],
                "TreeNode boundary " + (i + 1));
        }
    }

    private static void testAllTenFeatures() {
        // In each small test, only one feature changes between groups.
        // A working tree should learn from every numerical or categorical feature.
        double[] lowValues =  { 1, 60, 0, 1, 0, 0, 15, 0, 0, 0 };
        double[] highValues = { 6, 90, 1, 2, 1, 1, 18, 1, 1, 1 };

        for (int feature = 0; feature < 10; feature++) {
            double[] low = student(3, 80);
            double[] high = student(3, 80);
            low[feature] = lowValues[feature];
            high[feature] = highValues[feature];

            List<TrainingExample> sample = List.of(
                new TrainingExample(low, Category.LOW),
                new TrainingExample(low, Category.LOW),
                new TrainingExample(high, Category.HIGH),
                new TrainingExample(high, Category.HIGH)
            );

            DecisionTree tree = new DecisionTree().grow(sample);
            check(tree.predict(low) == Category.LOW &&
                  tree.predict(high) == Category.HIGH,
                "Learn from feature " + feature);
        }
    }

    private static void testStopping() {
        double[] same = student(3, 80);

        // All records belong to HIGH.
        DecisionTree pure = new DecisionTree().grow(List.of(
            new TrainingExample(same, Category.HIGH),
            new TrainingExample(same, Category.HIGH)
        ));
        check(pure.predict(student(6, 90)) == Category.HIGH,
            "Stop when all labels agree");

        // The two records are identical, so no split can help.
        // A tie should predict LOW before MEDIUM.
        DecisionTree noSplit = new DecisionTree().grow(List.of(
            new TrainingExample(same, Category.LOW),
            new TrainingExample(same, Category.MEDIUM)
        ));
        check(noSplit.predict(same) == Category.LOW,
            "Stop when no valid split exists");
    }

    public static void main(String[] args) {
        testSixStudents();
        testTreeNodeBoundaries();
        testAllTenFeatures();
        testStopping();
        System.out.println("All DecisionTree tests passed!");
    }
}
