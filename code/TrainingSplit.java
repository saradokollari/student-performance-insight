import java.util.*;

public record TrainingSplit(List<StudentRecord> training, List<StudentRecord> test) {
    public TrainingSplit {
        training = List.copyOf(training);
        test = List.copyOf(test);
    }

    public static TrainingSplit from(List<StudentRecord> rows) {
        var groups = new EnumMap<Category, List<StudentRecord>>(Category.class);
        for (Category category : Category.values()) groups.put(category, new ArrayList<>());
        Set<Integer> ids = new HashSet<>();
        for (var row : rows) {
            if (!ids.add(row.studentId()))
                throw new IllegalArgumentException("Conflicting rows for ID " + row.studentId());
            groups.get(row.observedCategory()).add(row);
        }
        var train = new ArrayList<StudentRecord>();
        var test = new ArrayList<StudentRecord>();
        Random random = new Random(42);
        int seen = 0;
        for (var group : groups.values()) {
            Collections.shuffle(group, random);
            seen += group.size();
            int count = (int) Math.round(seen * 0.20) - test.size();
            test.addAll(group.subList(0, count));
            train.addAll(group.subList(count, group.size()));
        }
        Collections.shuffle(train, random);
        Collections.shuffle(test, random);
        return new TrainingSplit(train, test);
    }

    public static void main(String[] args) throws Exception {
        DatasetManager.main(args);
    }
}
