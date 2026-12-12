import java.nio.file.*;
import java.util.*;

public class DatasetManagerTest {
    private static void check(boolean passed, String description) {
        if (!passed) throw new AssertionError(description);
        System.out.println("PASS " + description);
    }

    public static void main(String[] args) throws Exception {
        Path path = Path.of("data","Student_Performance.csv");
        var manager = new DatasetManager();
        var rows = manager.loadRecords(path);
        var split = TrainingSplit.from(rows);
        check(rows.size() == 15000 && split.training().size() == 12000
            && split.test().size() == 3000, "Real CSV counts");
        Set<Integer> ids = new HashSet<>();
        for (var row : split.training()) ids.add(row.studentId());
        check(split.test().stream().noneMatch(r -> ids.contains(r.studentId())), "No shared IDs");
        check(split.equals(TrainingSplit.from(rows)), "Repeatable split");
        manager.prepareDataset(path);
        check(manager.bootstrapTrainingData().size() == 12000 && manager.getTestData().size() == 3000,
            "Prepared sample and test sizes");
        check(Arrays.equals(manager.encodeProfile(rows.get(0).profile()),
            new double[]{3.1,84.3,1,1,1,0,14,0,4,1}), "First student encoding");
        Path fixture = Files.createTempFile("students", ".csv");
        try {
            String header = Files.readAllLines(path).get(0);
            var lines = new ArrayList<String>();
            lines.add(header);
            String[] hours = {"1","3","","8","8","8",""};
            String[] parents = {"graduate","graduate","","phd","phd","phd",""};
            for (int i = 0; i < hours.length; i++) {
                lines.add((i+1) + ",16,female,public," + parents[i] + "," + hours[i]
                    + ",60,yes,<15 min,no,notes,50,50,50,50,c");
            }
            lines.add(lines.get(1));
            lines.add("8,16,female,public,graduate,3,60,yes,<15 min,no,notes,50,50,50,50,z");
            Files.write(fixture, lines);
            var toy = manager.loadRecords(fixture);
            check(toy.size() == 7, "Duplicate and invalid grade removed");
            var rules = PreprocessingRules.fit(toy.subList(0,3));
            for (int i : new int[]{2,6}) {
                var p = rules.fill(toy.get(i)).profile();
                check(p.studyHours() == 2 && p.parentEducation().equals("graduate"),
                    "Training-only median and mode for R" + (i+1));
            }
            check(rules.fill(toy.get(3)).equals(toy.get(3)), "Valid held-out values preserved");
            lines.set(3,"3,20,unknown,public,graduate,99,-1,,<15 min,no,notes,50,50,50,50,c");
            Files.write(fixture, lines);
            var repaired = rules.fill(manager.loadRecords(fixture).get(2)).profile();
            check(repaired.age() == 16 && repaired.studyHours() == 2 && repaired.internetAccess()
                && repaired.attendancePercentage() == 60 && repaired.gender().equals("female"),
                "Invalid historical predictors repaired");
        } finally {
            Files.deleteIfExists(fixture);
        }
        var source = manager.bootstrapTrainingData().subList(0,6);
        var sample = DatasetManager.sample(source, new Random() {
            final int[] draws = {0,0,1,3,5,5};
            int position;
            public int nextInt(int bound) { return draws[position++]; }
        });
        check(sample.equals(List.of(source.get(0),source.get(0),source.get(1),
            source.get(3),source.get(5),source.get(5))), "Sampling with replacement");
    }
}
