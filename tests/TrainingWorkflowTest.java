import java.nio.file.*;
import java.util.List;

public class TrainingWorkflowTest {
    // Test double only. Predicts a constant to make the evaluation count known.
    private static class TestForest extends RandomForest {
        private static final long serialVersionUID = 1L;
        int calls;

        @Override
        public RandomForest train(DatasetManager data) {
            calls++;
            check(data.bootstrapTrainingData().size() == 12000, "Training sample size");
            return this;
        }

        @Override
        public Category predict(double[] features) {
            if (calls != 1 || features.length != 10) throw new AssertionError("Unexpected input");
            return Category.MEDIUM;
        }
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
        System.out.println("PASS " + description);
    }

    public static void main(String[] args) throws Exception {
        var data = new DatasetManager();
        data.prepareDataset(Path.of("data","Student_Performance.csv"));
        Path file = Files.createTempFile("workflow-test", ".model");
        try {
            var model = TrainingWorkflow.train(data, new TestForest(), file);
            check(model.evaluated() == 3000, "Held-out count");
            check(Math.abs(model.accuracyPercent() - 100.0*1493/3000) < 1e-8, "Evaluation math");
            var profile = new Profile(3.0,60.0,true,"<15 min",false,"notes",16,"public","graduate","female");
            Category before = model.predict(profile);
            var restored = TrainingWorkflow.load(file);
            check(restored.rules().equals(model.rules()), "Saved preprocessing rules");
            check(before == Category.MEDIUM && restored.predict(profile) == before
                && ((TestForest) restored.forest()).calls == 1, "Reload and predict without retraining");
            RandomForest stub = new RandomForest() {
                @Override public Category predict(double[] x) {
                    return Category.values()[(int)x[0]];
                }
            };
            var labels = List.of(Category.LOW, Category.MEDIUM, Category.HIGH, Category.LOW, Category.HIGH);
            int[] predictions = {0,2,2,0,1};
            var examples = new java.util.ArrayList<TrainingExample>();
            for (int i = 0; i < labels.size(); i++)
                examples.add(new TrainingExample(new double[]{predictions[i]},labels.get(i)));
            check(stub.evaluate(examples) == 60.0, "Assignment 3 case 2.17");
            System.out.println("Workflow checks passed with test doubles. Real training pending.");
        } finally {
            Files.deleteIfExists(file);
        }
    }
}
