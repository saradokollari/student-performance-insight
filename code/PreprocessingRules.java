import java.util.*;
import java.util.function.Function;
import static java.util.Objects.requireNonNullElse;

// Vocabulary is fixed by the input form. Only replacement values are fitted.
public record PreprocessingRules(Profile defaults) implements java.io.Serializable {
    static final List<String> TRAVEL = List.of("<15 min","15-30 min","30-60 min",">60 min");
    static final List<String> METHODS = List.of("notes","textbook","group study","coaching","mixed","online videos");
    static final List<String> SCHOOLS = List.of("public","private");
    static final List<String> EDUCATION = List.of("no formal","high school","diploma","graduate","post graduate","phd");
    static final List<String> GENDERS = List.of("female","male","other");

    public static PreprocessingRules fit(List<StudentRecord> training) {
        var rows = training.stream().map(StudentRecord::profile).toList();
        return new PreprocessingRules(new Profile(
            median(rows, Profile::studyHours, "study_hours"),
            median(rows, Profile::attendancePercentage, "attendance_percentage"),
            mode(rows, Profile::internetAccess, "internet_access"),
            mode(rows, Profile::travelTime, "travel_time"),
            mode(rows, Profile::extraActivities, "extra_activities"),
            mode(rows, Profile::studyMethod, "study_method"),
            (int) Math.round(median(rows, Profile::age, "age")),
            mode(rows, Profile::schoolType, "school_type"),
            mode(rows, Profile::parentEducation, "parent_education"),
            mode(rows, Profile::gender, "gender")));
    }

    private static double median(List<Profile> rows, Function<Profile,Number> field, String name) {
        double[] values = rows.stream().map(field).filter(Objects::nonNull)
            .mapToDouble(Number::doubleValue).sorted().toArray();
        int n = values.length;
        if (n == 0) throw new IllegalArgumentException("No training values for " + name);
        return (values[(n-1)/2] + values[n/2]) / 2;
    }

    private static <T> T mode(List<Profile> rows, Function<Profile,T> field, String name) {
        // First observed value wins ties.
        Map<T,Integer> counts = new LinkedHashMap<>();
        for (Profile row : rows) {
            T value = field.apply(row);
            if (value != null) counts.merge(value, 1, Integer::sum);
        }
        return counts.entrySet().stream().max(Map.Entry.comparingByValue())
            .orElseThrow(() -> new IllegalArgumentException("No training values for " + name)).getKey();
    }

    public StudentRecord fill(StudentRecord row) {
        Profile p = row.profile();
        Profile filled = new Profile(
            requireNonNullElse(p.studyHours(), defaults.studyHours()),
            requireNonNullElse(p.attendancePercentage(), defaults.attendancePercentage()),
            requireNonNullElse(p.internetAccess(), defaults.internetAccess()),
            requireNonNullElse(p.travelTime(), defaults.travelTime()),
            requireNonNullElse(p.extraActivities(), defaults.extraActivities()),
            requireNonNullElse(p.studyMethod(), defaults.studyMethod()),
            requireNonNullElse(p.age(), defaults.age()),
            requireNonNullElse(p.schoolType(), defaults.schoolType()),
            requireNonNullElse(p.parentEducation(), defaults.parentEducation()),
            requireNonNullElse(p.gender(), defaults.gender()));
        return new StudentRecord(row.studentId(), filled, row.observedCategory());
    }

    private static int index(List<String> options, String value) {
        if (value == null || !options.contains(value))
            throw new IllegalArgumentException("Expected one of " + options);
        return options.indexOf(value);
    }

    public double[] encodeProfile(Profile p) {
        if (p.studyHours() == null || !(p.studyHours() >= 0.5 && p.studyHours() <= 8)
            || p.attendancePercentage() == null || !(p.attendancePercentage() >= 0 && p.attendancePercentage() <= 100)
            || p.age() == null || p.age() < 14 || p.age() > 19
            || p.internetAccess() == null || p.extraActivities() == null)
            throw new IllegalArgumentException("Incomplete or invalid profile");
        return new double[] {
            p.studyHours(), p.attendancePercentage(), p.internetAccess() ? 1 : 0,
            index(TRAVEL,p.travelTime()) + 1, p.extraActivities() ? 1 : 0,
            index(METHODS,p.studyMethod()), p.age(), index(SCHOOLS,p.schoolType()),
            index(EDUCATION,p.parentEducation()), index(GENDERS,p.gender())
        };
    }
}
