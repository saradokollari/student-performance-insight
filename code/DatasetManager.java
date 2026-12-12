import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class DatasetManager {
    public List<StudentRecord> loadRecords(Path csvPath) throws IOException {
        List<String> lines = Files.readAllLines(csvPath);
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("The CSV file is empty.");
        }

        String[] headers = lines.get(0).replaceFirst("^\uFEFF", "").split(",", -1);
        Map<String, Integer> columns = new HashMap<>();
        for (int index = 0; index < headers.length; index++) {
            columns.put(headers[index].strip(), index);
        }

        String[] requiredColumns = {
            "student_id", "study_hours", "attendance_percentage", "internet_access",
            "travel_time", "extra_activities", "study_method", "age",
            "school_type", "parent_education", "gender", "final_grade"
        };
        for (String name : requiredColumns) {
            if (!columns.containsKey(name)) {
                throw new IllegalArgumentException("Missing required column: " + name);
            }
        }

        List<StudentRecord> records = new ArrayList<>();
        Set<String> seenRows = new LinkedHashSet<>();
        for (int index = 1; index < lines.size(); index++) {
            String line = lines.get(index);
            if (line.isBlank() || !seenRows.add(line)) {
                continue;
            }

            String[] row = line.split(",", -1);
            if (row.length != headers.length) {
                throw new IllegalArgumentException("Wrong column count on line " + (index + 1));
            }

            Category category = switch (value(row, columns, "final_grade")) {
                case "a", "b" -> Category.HIGH;
                case "c", "d" -> Category.MEDIUM;
                case "e", "f" -> Category.LOW;
                default -> null;
            };
            if (category == null) {
                continue;
            }

            try {
                Profile profile = new Profile(
                    Double.parseDouble(value(row, columns, "study_hours")),
                    Double.parseDouble(value(row, columns, "attendance_percentage")),
                    parseYesNo(value(row, columns, "internet_access")),
                    value(row, columns, "travel_time"),
                    parseYesNo(value(row, columns, "extra_activities")),
                    value(row, columns, "study_method"),
                    Integer.parseInt(value(row, columns, "age")),
                    value(row, columns, "school_type"),
                    value(row, columns, "parent_education"),
                    value(row, columns, "gender")
                );
                int studentId = Integer.parseInt(value(row, columns, "student_id"));
                records.add(new StudentRecord(studentId, profile, category));
            } catch (IllegalArgumentException error) {
                throw new IllegalArgumentException(
                    "Invalid data on CSV line " + (index + 1) + ": " + error.getMessage(),
                    error
                );
            }
        }

        return List.copyOf(records);
    }

    private static String value(String[] row, Map<String, Integer> columns, String column) {
        return row[columns.get(column)].strip().toLowerCase(Locale.ROOT);
    }

    private static boolean parseYesNo(String value) {
        return switch (value) {
            case "yes" -> true;
            case "no" -> false;
            default -> throw new IllegalArgumentException("Expected yes or no, got: " + value);
        };
    }

    public static void main(String[] args) throws IOException {
        DatasetManager manager = new DatasetManager();
        List<StudentRecord> records = manager.loadRecords(
            Path.of("data", "Student_Performance.csv")
        );

        System.out.println("Student records loaded: " + records.size());
        for (Category category : Category.values()) {
            long count = records.stream()
                .filter(record -> record.observedCategory() == category)
                .count();
            System.out.println(category + ": " + count);
        }
        if (!records.isEmpty()) {
            System.out.println("First record: " + records.get(0));
        }
    }
}