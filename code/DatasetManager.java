import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public class DatasetManager {
    private static final List<String> REQUIRED = List.of(
        "student_id","study_hours","attendance_percentage","internet_access","travel_time",
        "extra_activities","study_method","age","school_type","parent_education","gender","final_grade");
    private List<StudentRecord> records = List.of();
    private List<TrainingExample> training = List.of();
    private List<TrainingExample> test = List.of();
    private PreprocessingRules rules;
    private Random sampler;

    public List<StudentRecord> loadRecords(Path path) throws IOException {
        var records = new ArrayList<StudentRecord>();
        Set<String> seen = new HashSet<>();
        try (var reader = Files.newBufferedReader(path)) {
            String header = reader.readLine();
            if (header == null) throw new IllegalArgumentException("Empty CSV");
            List<String> names = fields(header.replace("\uFEFF",""));
            for (String name : REQUIRED) {
                if (!names.contains(name)) throw new IllegalArgumentException("Missing column: " + name);
            }
            int lineNumber = 1;
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank() || !seen.add(line)) continue;
                var values = fields(line);
                if (values.size() != names.size())
                    throw new IllegalArgumentException("Wrong column count on line " + lineNumber);
                Map<String,String> row = new HashMap<>();
                for (int i = 0; i < names.size(); i++) row.put(names.get(i), values.get(i));
                Category label = switch (row.get("final_grade")) {
                    case "a","b" -> Category.HIGH;
                    case "c","d" -> Category.MEDIUM;
                    case "e","f" -> Category.LOW;
                    default -> null;
                };
                if (label == null) continue;
                int id = Integer.parseInt(row.get("student_id"));
                records.add(new StudentRecord(id, profile(row), label));
            }
        }
        if (records.isEmpty()) throw new IllegalArgumentException("No usable training records");
        return List.copyOf(records);
    }

    // The course CSV uses one line per record and no embedded commas.
    private static List<String> fields(String line) {
        return Arrays.stream(line.split(",", -1)).map(String::strip)
            .map(value -> value.toLowerCase(Locale.ROOT)).toList();
    }

    private static Profile profile(Map<String,String> row) {
        Double age = number(row.get("age"),14,19);
        return new Profile(
            number(row.get("study_hours"),0.5,8),
            number(row.get("attendance_percentage"),0,100),
            yesNo(row.get("internet_access")),
            allowed(row.get("travel_time"), PreprocessingRules.TRAVEL),
            yesNo(row.get("extra_activities")),
            allowed(row.get("study_method"), PreprocessingRules.METHODS),
            age != null && age == Math.rint(age) ? age.intValue() : null,
            allowed(row.get("school_type"), PreprocessingRules.SCHOOLS),
            allowed(row.get("parent_education"), PreprocessingRules.EDUCATION),
            allowed(row.get("gender"), PreprocessingRules.GENDERS));
    }

    private static String allowed(String value, List<String> options) {
        return options.contains(value) ? value : null;
    }

    private static Boolean yesNo(String value) {
        return switch (value) {
            case "yes" -> true;
            case "no" -> false;
            default -> null;
        };
    }

    private static Double number(String input, double min, double max) {
        try {
            double value = Double.parseDouble(input);
            return value >= min && value <= max ? value : null;
        } catch (NumberFormatException invalid) {
            return null;
        }
    }

    public void prepareDataset(Path path) throws IOException {
        var rows = loadRecords(path);
        var split = TrainingSplit.from(rows);
        var fitted = PreprocessingRules.fit(split.training());
        var preparedTrain = examples(split.training(), fitted);
        var preparedTest = examples(split.test(), fitted);
        records = rows.stream().map(fitted::fill).toList();
        training = preparedTrain;
        test = preparedTest;
        rules = fitted;
        sampler = new Random(42);
    }

    private static List<TrainingExample> examples(List<StudentRecord> rows, PreprocessingRules fitted) {
        return rows.stream().map(fitted::fill)
            .map(row -> new TrainingExample(fitted.encodeProfile(row.profile()), row.observedCategory()))
            .toList();
    }

    public PreprocessingRules getPreprocessingRules() {
        if (rules == null) throw new IllegalStateException("Call prepareDataset first");
        return rules;
    }

    public double[] encodeProfile(Profile profile) {
        return getPreprocessingRules().encodeProfile(profile);
    }

    public List<TrainingExample> getTestData() {
        getPreprocessingRules();
        return test;
    }

    public List<TrainingExample> bootstrapTrainingData() {
        getPreprocessingRules();
        return sample(training, sampler);
    }

    static List<TrainingExample> sample(List<TrainingExample> source, Random random) {
        var sample = new ArrayList<TrainingExample>();
        for (int i = 0; i < source.size(); i++) {
            sample.add(source.get(random.nextInt(source.size())));
        }
        return List.copyOf(sample);
    }

    public static void main(String[] args) throws IOException {
        var manager = new DatasetManager();
        manager.prepareDataset(Path.of("data","Student_Performance.csv"));
        System.out.println("Student records loaded: " + manager.records.size());
        for (Category category : Category.values()) {
            long count = manager.records.stream().filter(r -> r.observedCategory() == category).count();
            long heldOut = manager.test.stream().filter(r -> r.label() == category).count();
            System.out.println(category + ": " + count + " (test: " + heldOut + ")");
        }
        System.out.println("Training records: " + manager.training.size());
        System.out.println("Test records: " + manager.test.size());
        System.out.println("Bootstrap sample: " + manager.bootstrapTrainingData().size());
    }

    public record Match(StudentRecord student, double distance, String differences) {}
    // Null support means the group has no records. Values are percentages.
    public record Pattern(String items, Double low, Double medium, Double high) {}

    public List<Match> compareHigher(Profile profile, Category predictedCategory) {
        if (predictedCategory == Category.HIGH) return List.of();
        return rank(records, profile, predictedCategory);
    }

    static List<Match> rank(List<StudentRecord> rows, Profile profile, Category predictedCategory) {
        // TODO: Filter strictly higher observed categories, rank by mean distance
        // then ascending studentId. Return at most five matches. See TEAM.md.
        throw new UnsupportedOperationException("Similarity ranking is pending.");
    }

    public List<Pattern> findPatterns(Profile profile, double minSupport) {
        if (!(minSupport > 0 && minSupport <= 100))
            throw new IllegalArgumentException("Enter a percentage above 0 and up to 100.");
        return apriori(records, profile, minSupport);
    }

    static List<Pattern> apriori(List<StudentRecord> rows, Profile profile, double minSupport) {
        // TODO: Generate and prune profile-matching candidates per category.
        // Union qualifying sets and report support in every group.
        throw new UnsupportedOperationException("Personalized Apriori is pending.");
    }
}
