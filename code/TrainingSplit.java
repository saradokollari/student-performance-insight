import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public record TrainingSplit(List<StudentRecord> training, List<StudentRecord> test) {
    public TrainingSplit {
        training = List.copyOf(training);
        test = List.copyOf(test);
    }

    public static TrainingSplit from(List<StudentRecord> records) {
        Map<Category, List<StudentRecord>> groups = new EnumMap<>(Category.class);
        for (Category category : Category.values()) {
            groups.put(category, new ArrayList<>());
        }

        for (StudentRecord record : records) {
            groups.get(record.observedCategory()).add(record);
        }

        Random random = new Random(42);
        List<StudentRecord> training = new ArrayList<>();
        List<StudentRecord> test = new ArrayList<>();
        int recordsSeen = 0;

        for (List<StudentRecord> group : groups.values()) {
            Collections.shuffle(group, random);

            // Round the running total so the full test set is 20%.
            int previousTestTarget = (int) Math.round(recordsSeen * 0.20);
            recordsSeen += group.size();
            int currentTestTarget = (int) Math.round(recordsSeen * 0.20);
            int testCount = currentTestTarget - previousTestTarget;

            test.addAll(group.subList(0, testCount));
            training.addAll(group.subList(testCount, group.size()));
        }

        Collections.shuffle(training, random);
        Collections.shuffle(test, random);
        return new TrainingSplit(training, test);
    }

    public static void main(String[] args) throws IOException {
        DatasetManager manager = new DatasetManager();
        List<StudentRecord> records = manager.loadRecords(
            Path.of("data", "Student_Performance.csv")
        );
        TrainingSplit split = TrainingSplit.from(records);

        Set<Integer> trainingIds = new HashSet<>();
        for (StudentRecord record : split.training()) {
            trainingIds.add(record.studentId());
        }
        long overlap = split.test().stream()
            .filter(record -> trainingIds.contains(record.studentId()))
            .count();

        System.out.println("Training records: " + split.training().size());
        System.out.println("Test records: " + split.test().size());
        System.out.println("Student IDs in both sets: " + overlap);

        for (Category category : Category.values()) {
            long testCount = split.test().stream()
                .filter(record -> record.observedCategory() == category)
                .count();
            System.out.println("Test " + category + ": " + testCount);
        }
    }
}