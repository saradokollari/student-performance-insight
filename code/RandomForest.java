import java.io.Serializable;
import java.util.List;

public class RandomForest implements Serializable {
    private static final long serialVersionUID = 1L;

    public RandomForest train(DatasetManager manager) {
        // TODO: Retain one new DecisionTree per manager.bootstrapTrainingData() call.
        // Return this after growing all trees. Keep the manager out of saved state.
        throw new UnsupportedOperationException("Forest training still needs implementation");
    }

    public Category predict(double[] features) {
        // TODO: Count one vote per tree. Break ties LOW, MEDIUM, HIGH.
        throw new UnsupportedOperationException("Forest voting still needs implementation");
    }

    public double evaluate(List<TrainingExample> testData) {
        if (testData.isEmpty()) throw new IllegalArgumentException("Empty evaluation set");
        long correct = testData.stream()
            .filter(row -> predict(row.features()) == row.label()).count();
        return 100.0 * correct / testData.size();
    }
}
