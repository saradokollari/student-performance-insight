
import java.io.Serializable;
import java.util.List;
import java.util.Random;

public class RandomForest implements Serializable {

    private static final long serialVersionUID = 1L;

    // Our Random Forest uses 5 decision trees
    private DecisionTree[] trees = new DecisionTree[5];

    // Train using the team's DatasetManager
    public RandomForest train(DatasetManager manager) {

        if (manager == null) {
            throw new IllegalArgumentException("DatasetManager is missing");
        }

        Random random = new Random(42);

        // Train each decision tree
        for (int i = 0; i < trees.length; i++) {

            // Get a bootstrap sample from DatasetManager
            List<TrainingExample> sample =
                manager.bootstrapTrainingData();

            // Create a new decision tree
            trees[i] = new DecisionTree();

            // Select random features at each split
            trees[i].enableRandomFeatures(random.nextLong());

            // Train the tree
            trees[i].grow(sample);
        }

        return this;
    }

    // Predict a student's performance
    public Category predict(double[] features) {

        Category[] votes = new Category[trees.length];

        // Ask each tree for its prediction
        for (int i = 0; i < trees.length; i++) {

            if (trees[i] == null) {
                throw new IllegalStateException("Train the forest first");
            }

            votes[i] = trees[i].predict(features);
        }

        return majorityVote(votes);
    }

    // Count votes from the decision trees
    public Category majorityVote(Category[] votes) {

        if (votes == null || votes.length == 0) {
            throw new IllegalArgumentException("No votes provided");
        }

        int low = 0;
        int medium = 0;
        int high = 0;

        for (Category vote : votes) {

            if (vote == Category.LOW) {
                low++;
            } else if (vote == Category.MEDIUM) {
                medium++;
            } else if (vote == Category.HIGH) {
                high++;
            } else {
                throw new IllegalArgumentException("Invalid vote");
            }
        }

        // Tie order: LOW, MEDIUM, HIGH
        if (low >= medium && low >= high) {
            return Category.LOW;
        } else if (medium >= high) {
            return Category.MEDIUM;
        } else {
            return Category.HIGH;
        }
    }

    // Calculate accuracy on testing data
    public double evaluate(List<TrainingExample> testData) {

        if (testData == null || testData.isEmpty()) {
            throw new IllegalArgumentException("Test data is empty");
        }

        int correct = 0;

        // Compare predictions with actual grades
        for (TrainingExample student : testData) {

            Category prediction = predict(student.features());

            if (prediction == student.label()) {
                correct++;
            }
        }

        // Return accuracy as a percentage
        return (double) correct / testData.size() * 100;
    }
}
