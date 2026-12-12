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
        List<Match> matches = new ArrayList<>();
        for (StudentRecord student : rows) {
            if (student.observedCategory().ordinal() > predictedCategory.ordinal()) {
                Profile other = student.profile();
                matches.add(new Match(student, distance(profile, other), differences(profile, other)));
            }
        }
        matches.sort(Comparator.comparingDouble(Match::distance)
            .thenComparingInt(m -> m.student().studentId()));
        return List.copyOf(matches.subList(0, Math.min(5, matches.size())));
    }

    private static double distance(Profile a, Profile b) {
        double sum = Math.abs(a.studyHours() - b.studyHours()) / 7.5;
        sum += Math.abs(a.attendancePercentage() - b.attendancePercentage()) / 100.0;
        sum += Math.abs(a.age() - b.age()) / 5.0;
        sum += mismatch(a.internetAccess(), b.internetAccess());
        sum += mismatch(a.travelTime(), b.travelTime());
        sum += mismatch(a.extraActivities(), b.extraActivities());
        sum += mismatch(a.studyMethod(), b.studyMethod());
        sum += mismatch(a.schoolType(), b.schoolType());
        sum += mismatch(a.parentEducation(), b.parentEducation());
        sum += mismatch(a.gender(), b.gender());
        // Remove tiny floating-point differences before comparing tied distances.
        return Math.round((sum / 10.0) * 1e12) / 1e12;
    }

    private static int mismatch(Object a, Object b) {
        return Objects.equals(a, b) ? 0 : 1;
    }

    private static String differences(Profile a, Profile b) {
        List<String> result = new ArrayList<>();
        addDifference(result, "Study hours", a.studyHours(), b.studyHours());
        addDifference(result, "Attendance", a.attendancePercentage(), b.attendancePercentage());
        addDifference(result, "Internet access", yesNoText(a.internetAccess()), yesNoText(b.internetAccess()));
        addDifference(result, "Travel time", a.travelTime(), b.travelTime());
        addDifference(result, "Extra activities", yesNoText(a.extraActivities()), yesNoText(b.extraActivities()));
        addDifference(result, "Study method", a.studyMethod(), b.studyMethod());
        addDifference(result, "Age", a.age(), b.age());
        addDifference(result, "School type", a.schoolType(), b.schoolType());
        addDifference(result, "Parent education", a.parentEducation(), b.parentEducation());
        addDifference(result, "Gender", a.gender(), b.gender());
        return result.isEmpty() ? "No differences" : String.join("; ", result);
    }

    private static void addDifference(List<String> result, String field, Object a, Object b) {
        if (!Objects.equals(a, b)) result.add(field + ": " + a + " -> " + b);
    }

    private static String yesNoText(boolean value) {
        return value ? "yes" : "no";
    }

    public List<Pattern> findPatterns(Profile profile, double minSupport) {
        if (!(minSupport > 0 && minSupport <= 100))
            throw new IllegalArgumentException("Enter a percentage above 0 and up to 100.");
        return apriori(records, profile, minSupport);
    }

    static List<Pattern> apriori(List<StudentRecord> rows, Profile profile, double minSupport) {
        if (!(minSupport > 0 && minSupport <= 100))
            throw new IllegalArgumentException("Enter a percentage above 0 and up to 100.");

        Map<Category, List<Set<String>>> groups = new EnumMap<>(Category.class);
        for (Category category : Category.values()) groups.put(category, new ArrayList<>());
        for (StudentRecord student : rows)
            groups.get(student.observedCategory()).add(toItems(student.profile()));

        Set<String> userItems = toItems(profile);
        Set<Set<String>> qualifying = new LinkedHashSet<>();
        for (Category category : Category.values()) {
            List<Set<String>> group = groups.get(category);
            if (!group.isEmpty()) qualifying.addAll(frequentPatterns(userItems, group, minSupport));
        }

        // Sort by combination size, then alphabetically for consistent results.
        List<Set<String>> ordered = new ArrayList<>(qualifying);
        ordered.sort(Comparator.comparingInt((Set<String> items) -> items.size())
            .thenComparing(items -> String.join(", ", items)));
        List<Pattern> result = new ArrayList<>();
        for (Set<String> items : ordered) {
            result.add(new Pattern(String.join(", ", items),
                support(items, groups.get(Category.LOW)),
                support(items, groups.get(Category.MEDIUM)),
                support(items, groups.get(Category.HIGH))));
        }
        return result;
    }

    private static Set<Set<String>> frequentPatterns(Set<String> userItems,
            List<Set<String>> group, double minSupport) {
        Set<Set<String>> frequent = new LinkedHashSet<>();
        Set<Set<String>> result = new LinkedHashSet<>();
        // Start with frequent single items that match the user's profile.
        for (String item : userItems) {
            Set<String> single = Set.of(item);
            if (support(single, group) >= minSupport) frequent.add(single);
        }
        while (!frequent.isEmpty()) {
            Set<Set<String>> candidates = new LinkedHashSet<>();
            for (Set<String> items : frequent) {
                for (String item : userItems) {
                    if (items.contains(item)) continue;
                    Set<String> candidate = new TreeSet<>(items);
                    candidate.add(item);
                    // Apriori: a candidate is possible only if every smaller subset is frequent.
                    if (allSubsetsFrequent(candidate, frequent)) candidates.add(candidate);
                }
            }
            Set<Set<String>> next = new LinkedHashSet<>();
            for (Set<String> candidate : candidates) {
                if (support(candidate, group) >= minSupport) next.add(candidate);
            }
            result.addAll(next); // Single items are not returned as patterns.
            frequent = next;
        }
        return result;
    }

    private static boolean allSubsetsFrequent(Set<String> candidate, Set<Set<String>> frequent) {
        for (String item : candidate) {
            Set<String> subset = new TreeSet<>(candidate);
            subset.remove(item);
            if (!frequent.contains(subset)) return false;
        }
        return true;
    }

    private static Double support(Set<String> items, List<Set<String>> group) {
        if (group.isEmpty()) return null;
        int count = 0;
        for (Set<String> row : group) {
            if (row.containsAll(items)) count++;
        }
        return 100.0 * count / group.size();
    }

    // Equality at a bin boundary belongs to the upper bin.
    static Set<String> toItems(Profile p) {
        String hours = p.studyHours() < 3 ? "Low" : p.studyHours() < 6 ? "Medium" : "High";
        String attendance = p.attendancePercentage() < 60 ? "Low" :
            p.attendancePercentage() < 80 ? "Medium" : "High";
        return new TreeSet<>(List.of(
            "Hours=" + hours, "Attendance=" + attendance,
            "Internet=" + yesNoText(p.internetAccess()), "Travel=" + p.travelTime(),
            "Activities=" + yesNoText(p.extraActivities()), "Method=" + p.studyMethod(),
            "Age=" + p.age(), "School=" + p.schoolType(),
            "Parent=" + p.parentEducation(), "Gender=" + p.gender()));
    }
}
