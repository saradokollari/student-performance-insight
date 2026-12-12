import java.io.*;
import java.nio.file.*;
import java.util.Objects;

public class TrainingWorkflow {
    public record Model(RandomForest forest, PreprocessingRules rules,
                        double accuracyPercent, int evaluated) implements Serializable {
        public Category predict(Profile profile) {
            return forest.predict(rules.encodeProfile(profile));
        }
    }

    public static Model train(DatasetManager data, RandomForest forest, Path output)
            throws IOException {
        var test = data.getTestData();
        if (test.isEmpty()) throw new IllegalArgumentException("Need held-out records");
        RandomForest trained = Objects.requireNonNull(forest.train(data));
        var model = new Model(trained, data.getPreprocessingRules(),
                              trained.evaluate(test), test.size());
        Path directory = output.toAbsolutePath().getParent();
        Files.createDirectories(directory);
        Path temp = Files.createTempFile(directory, "forest-", ".tmp");
        try {
            try (var stream = new ObjectOutputStream(Files.newOutputStream(temp))) {
                stream.writeObject(model);
            }
            Files.move(temp, output, StandardCopyOption.ATOMIC_MOVE,
                       StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
        return model;
    }

    // Load only artifacts created locally by this application.
    public static Model load(Path path) throws IOException, ClassNotFoundException {
        try (var stream = new ObjectInputStream(Files.newInputStream(path))) {
            return (Model) stream.readObject();
        }
    }

    public static void main(String[] args) throws IOException {
        var data = new DatasetManager();
        data.prepareDataset(Path.of("data", "Student_Performance.csv"));
        long start = System.nanoTime();
        var result = train(data, new RandomForest(), Path.of("out","student.model"));
        System.out.printf("Evaluated %d records. Accuracy %.2f%%. Training, evaluation and save %.2f s%n",
            result.evaluated(), result.accuracyPercent(), (System.nanoTime()-start)/1e9);
    }
}
