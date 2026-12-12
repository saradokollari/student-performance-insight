import java.nio.file.Path;
import java.util.List;

// Simple tests for RandomForest. No JUnit needed.
public class RandomForestTest {

    private static void check(boolean condition, String testName) {
        if (!condition) {
            throw new AssertionError("FAIL: " + testName);
        }
        System.out.println("PASS: " + testName);
    }

    private static void testVoting() {
        RandomForest forest = new RandomForest();

        check(forest.majorityVote(new Category[] {
            Category.HIGH, Category.HIGH, Category.MEDIUM,
            Category.LOW, Category.HIGH
        }) == Category.HIGH, "Majority vote: HIGH");

        check(forest.majorityVote(new Category[] {
            Category.LOW, Category.MEDIUM, Category.MEDIUM,
            Category.LOW, Category.HIGH
        }) == Category.LOW, "Tie: LOW before MEDIUM");

        check(forest.majorityVote(new Category[] {
            Category.MEDIUM, Category.HIGH, Category.HIGH,
            Category.MEDIUM, Category.LOW
        }) == Category.MEDIUM, "Tie: MEDIUM before HIGH");

        check(forest.majorityVote(new Category[] {
            Category.LOW, Category.MEDIUM, Category.HIGH
        }) == Category.LOW, "Three-way tie: LOW wins");
    }

    // A fake forest lets us test the accuracy calculation with known answers.
    private static class FixedForest extends RandomForest {
        private final Category[] answers = {
            Category.LOW, Category.HIGH, Category.HIGH,
            Category.LOW, Category.MEDIUM
        };

        @Override
        public Category predict(double[] features) {
            return answers[(int) features[0]];
        }
    }

    private static void testAccuracyCalculation() {
        List<TrainingExample> test = List.of(
            new TrainingExample(new double[] { 0 }, Category.LOW),
            new TrainingExample(new double[] { 1 }, Category.MEDIUM),
            new TrainingExample(new double[] { 2 }, Category.HIGH),
            new TrainingExample(new double[] { 3 }, Category.LOW),
            new TrainingExample(new double[] { 4 }, Category.HIGH)
        );

        double accuracy = new FixedForest().evaluate(test);
        check(Math.abs(accuracy - 60.0) < 0.000001,
            "Assignment 3 case 2.17: 3 out of 5 = 60%");
    }

    // Count how many bootstrap samples the forest requests.
    private static class CountingManager extends DatasetManager {
        int sampleCalls = 0;

        @Override
        public List<TrainingExample> bootstrapTrainingData() {
            sampleCalls++;
            return super.bootstrapTrainingData();
        }
    }

    private static void testRealTraining() throws Exception {
        CountingManager manager = new CountingManager();
        manager.prepareDataset(Path.of("data", "Student_Performance.csv"));

        RandomForest forest = new RandomForest();
        forest.train(manager);

        check(manager.sampleCalls == 5,
            "Forest requests one bootstrap sample per tree");

        double accuracy = forest.evaluate(manager.getTestData());
        System.out.printf("Held-out accuracy: %.2f%%%n", accuracy);
        check(accuracy >= 70.0,
            "Real-data accuracy meets 70% requirement");
    }

    public static void main(String[] args) throws Exception {
        testVoting();
        testAccuracyCalculation();
        testRealTraining();
        System.out.println("All RandomForest tests passed!");
    }
}
