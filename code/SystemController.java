import java.util.List;
import java.util.function.Function;

public final class SystemController {
    private final DatasetManager data;
    private final Function<Profile, Category> predictor;
    private Profile current;
    private Category prediction;

    public SystemController(DatasetManager data, Function<Profile, Category> predictor) {
        this.data = data;
        this.predictor = predictor;
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new IllegalArgumentException(message);
    }

    private static void choice(String value, List<String> options, String name) {
        require(value != null && options.contains(value), "Select " + name + ".");
    }

    public void clear() {
        current = null;
        prediction = null;
    }

    public Category requestPrediction(Profile p) {
        clear();
        require(p != null, "Enter a profile.");
        require(p.studyHours() != null && p.studyHours() >= 0.5 && p.studyHours() <= 8,
            "Study hours must be between 0.5 and 8.");
        require(p.attendancePercentage() != null && p.attendancePercentage() >= 0
            && p.attendancePercentage() <= 100, "Attendance must be between 0 and 100.");
        require(p.age() != null && p.age() >= 14 && p.age() <= 19, "Age must be 14 through 19.");
        require(p.internetAccess() != null, "Select internet access.");
        require(p.extraActivities() != null, "Select extracurricular participation.");
        choice(p.travelTime(), PreprocessingRules.TRAVEL, "travel time");
        choice(p.studyMethod(), PreprocessingRules.METHODS, "a study method");
        choice(p.schoolType(), PreprocessingRules.SCHOOLS, "a school type");
        choice(p.parentEducation(), PreprocessingRules.EDUCATION, "parent education");
        choice(p.gender(), PreprocessingRules.GENDERS, "gender");
        if (predictor == null) throw new IllegalStateException("Load a trained model first.");
        prediction = predictor.apply(p);
        current = p;
        return prediction;
    }

    private void requirePrediction() {
        if (prediction == null) throw new IllegalStateException("Run a prediction first.");
    }

    public List<DatasetManager.Match> requestComparison() {
        requirePrediction();
        return data.compareHigher(current, prediction);
    }

    public List<DatasetManager.Pattern> requestPatterns(Double support) {
        requirePrediction();
        require(support != null && support > 0 && support <= 100,
            "Minimum support must be above 0 and at most 100.");
        return data.findPatterns(current, support);
    }
}
