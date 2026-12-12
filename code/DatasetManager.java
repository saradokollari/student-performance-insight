import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class DatasetManager {
    public static void main(String[] args) throws IOException {
        Path csvPath = Path.of("data", "Student_Performance.csv");
        List<String> lines = Files.readAllLines(csvPath);

        if (lines.isEmpty()) {
            throw new IllegalArgumentException("The CSV file is empty.");
        }

        String[] headers = lines.get(0).split(",", -1);
        int gradeColumn = Arrays.asList(headers).indexOf("final_grade");

        if (gradeColumn < 0) {
            throw new IllegalArgumentException("Missing required column: final_grade");
        }

        int rawCount = 0;
        Set<String> distinctRows = new LinkedHashSet<>();

        for (String line : lines.subList(1, lines.size())) {
            if (!line.isBlank()) {
                rawCount++;
                distinctRows.add(line);
            }
        }

        int low = 0;
        int medium = 0;
        int high = 0;
        int invalid = 0;

        for (String row : distinctRows) {
            String[] values = row.split(",", -1);
            if (values.length != headers.length) {
                throw new IllegalArgumentException(
                    "A data row has a different number of columns than the header."
                );
            }

            String grade = values[gradeColumn].strip().toLowerCase(Locale.ROOT);
            switch (grade) {
                case "a", "b" -> high++;
                case "c", "d" -> medium++;
                case "e", "f" -> low++;
                default -> invalid++;
            }
        }

        System.out.println("Raw data rows: " + rawCount);
        System.out.println("Exact duplicates removed: " + (rawCount - distinctRows.size()));
        System.out.println("Distinct rows: " + distinctRows.size());
        System.out.println("Low: " + low);
        System.out.println("Medium: " + medium);
        System.out.println("High: " + high);
        System.out.println("Rows with invalid grades: " + invalid);
    }
}