import java.util.*;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

public class ComparisonTest {
    private static int passed = 0;
    private static Profile t(double hours, double attendance) {
        return new Profile(hours, attendance, true, "<15 min", false, "notes", 16,
                           "public", "graduate", "female");
    }
    private static StudentRecord row(int id, Profile p, Category c) {
        return new StudentRecord(id, p, c);
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        passed++;
    }
    private static void close(double actual, double expected) {
        check(Math.abs(actual - expected) < 1e-6, "Expected " + expected + ", got " + actual);
    }
    private static void matches(List<DatasetManager.Match> actual, int[] ids, double[] distances) {
        check(actual.size() == ids.length, "Wrong number of matches");
        for (int i = 0; i < ids.length; i++) {
            check(actual.get(i).student().studentId() == ids[i], "Wrong student order");
            close(actual.get(i).distance(), distances[i]);
        }
    }
    private static Set<String> items(String... s) { return new TreeSet<>(Arrays.asList(s)); }
    private static DatasetManager.Pattern find(List<DatasetManager.Pattern> patterns, String... s) {
        for (DatasetManager.Pattern p : patterns) if (p.items().equals(String.join(", ", items(s)))) return p;
        return null;
    }
    private static void supports(DatasetManager.Pattern p, double low, double medium, double high) {
        check(p != null, "Missing pattern");
        double[] expected = {low, medium, high};
        for (Category c : Category.values()) {
            double e = expected[c.ordinal()];
            Double actual = switch (c) {
                case LOW -> p.low();
                case MEDIUM -> p.medium();
                case HIGH -> p.high();
            };
            if (e < 0) check(actual == null, "Expected empty group");
            else { check(actual != null, "Missing group support"); close(actual, e); }
        }
    }
    private static StudentRecord p(int id, Category c, boolean a, boolean b, boolean d) {
        return row(id, new Profile(7.0, a ? 90.0 : 60.0, b, "15-30 min",
                !d, "textbook", 19, "private", "phd", "other"), c);
    }
    private static void rejects(List<StudentRecord> rows, Profile profile, double value) {
        try { DatasetManager.apriori(rows, profile, value); }
        catch (IllegalArgumentException e) { passed++; return; }
        throw new AssertionError("Accepted invalid support " + value);
    }
    public static void main(String[] args) throws Exception {
        List<StudentRecord> T = Arrays.asList(row(1,t(1,60),Category.LOW),row(2,t(2,90),Category.LOW),
            row(3,t(3,60),Category.MEDIUM),row(4,t(4,90),Category.HIGH),
            row(5,t(5,60),Category.MEDIUM),row(6,t(6,90),Category.HIGH));
        Profile s1 = T.get(0).profile(), s2 = T.get(1).profile(), s3 = T.get(2).profile();
        // Test 2.8: strict higher categories and known distances.
        matches(DatasetManager.rank(T, s1,Category.LOW), new int[]{3,5,4,6},
            new double[]{.0266666667,.0533333333,.07,.0966666667});
        matches(DatasetManager.rank(T, s3,Category.MEDIUM), new int[]{4,6},new double[]{.0433333333,.07});
        check(DatasetManager.rank(T, s1,Category.HIGH).isEmpty(), "High has no higher category");
        check(DatasetManager.rank(T, s1,Category.LOW).get(0).differences().equals("Study hours: 1.0 -> 3.0"), "Wrong differences");
        System.out.println("PASS 2.8: comparison distances and categories");

        // Test 2.14: N fixture, reversed input, equal distances and top-five limit.
        List<StudentRecord> N = new ArrayList<>();
        double[] hours = {1.75,2.5,2.5,3.25,4,4.75};
        for (int i = 0; i < hours.length; i++) N.add(row(11+i,t(hours[i],60),Category.MEDIUM));
        N.add(row(17,new Profile(1.0,60.0,true,"<15 min",false,"notes",16,"public","graduate","other"),Category.MEDIUM));
        Collections.reverse(N);
        matches(DatasetManager.rank(N, s1,Category.LOW),new int[]{11,12,13,14,15},
            new double[]{.01,.02,.02,.03,.04});
        List<StudentRecord> lowOnly = T.subList(0,2);
        check(DatasetManager.rank(lowOnly, s1,Category.LOW).isEmpty(), "Same category is not eligible");
        // Mathematically equal distances on either side of a decimal input.
        matches(DatasetManager.rank(List.of(row(42,t(2.2,60),Category.HIGH),
            row(41,t(2.0,60),Category.HIGH)), t(2.1,60), Category.LOW),
            new int[]{41,42}, new double[]{.1/75,.1/75});
        System.out.println("PASS 2.14: top five, tie order, no eligible matches");

        // Test 2.9: support in T and an empty High group.
        String A = "Attendance=High", B = "Internet=yes", C = "Activities=no";
        for (double threshold : new double[]{50,50.01,100})
            supports(find(DatasetManager.apriori(T, s2,threshold),A,B),50,0,100);
        List<StudentRecord> noHigh = Arrays.asList(T.get(0),T.get(1),T.get(2),T.get(4));
        supports(find(DatasetManager.apriori(noHigh, s2,50),A,B),50,0,-1);
        for (double threshold : new double[]{50.01,100})
            check(find(DatasetManager.apriori(noHigh, s2,threshold),A,B)==null,"Threshold should exclude AB");
        System.out.println("PASS 2.9: support boundaries and empty group");

        // Test 2.15: exact itemsets for fixture P.
        List<StudentRecord> P = Arrays.asList(p(21,Category.LOW,true,true,true),p(22,Category.LOW,true,false,false),
            p(23,Category.MEDIUM,true,true,false),p(24,Category.MEDIUM,false,true,true),
            p(25,Category.HIGH,true,true,true),p(26,Category.HIGH,true,true,true));
        for (double threshold : new double[]{50,50.01,100}) {
            List<DatasetManager.Pattern> result = DatasetManager.apriori(P, s2,threshold);
            check(result.size()==4,"P should have exactly four patterns");
            supports(find(result,A,B),50,50,100); supports(find(result,A,C),50,0,100);
            supports(find(result,B,C),50,50,100); supports(find(result,A,B,C),50,0,100);
        }
        List<StudentRecord> pNoHigh = P.subList(0,4);
        List<DatasetManager.Pattern> p50 = DatasetManager.apriori(pNoHigh, s2,50);
        check(p50.size()==4,"P without High at 50 should have four patterns");
        supports(find(p50,A,B),50,50,-1); supports(find(p50,A,C),50,0,-1);
        supports(find(p50,B,C),50,50,-1); supports(find(p50,A,B,C),50,0,-1);
        check(DatasetManager.apriori(pNoHigh, s2,50.01).isEmpty(), "No pattern should exceed 50%");
        List<DatasetManager.Pattern> medium = DatasetManager.apriori(P.subList(2,4), s2,50);
        check(medium.size()==2,"Medium-only should have two patterns");
        supports(find(medium,A,B),-1,50,-1); supports(find(medium,B,C),-1,50,-1);
        System.out.println("PASS 2.15: Apriori generation, pruning and exact itemsets");

        // Test 2.16: bins at their exact boundaries.
        double[] h = {2.99,3,5.99,6}, a = {59.99,60,79.99,80};
        String[] bins = {"Low","Medium","Medium","High"};
        for (int i=0;i<4;i++) {
            Set<String> values = DatasetManager.toItems(t(h[i],a[i]));
            check(values.contains("Hours="+bins[i]), "Wrong hours bin");
            check(values.contains("Attendance="+bins[i]), "Wrong attendance bin");
        }
        System.out.println("PASS 2.16: numeric bins");
        for (double value : new double[]{0,-1,100.01,Double.NaN,Double.POSITIVE_INFINITY}) rejects(T,s2,value);
        check(!DatasetManager.apriori(T, s2,.01).isEmpty(), "Valid low support rejected");
        check(DatasetManager.apriori(Collections.emptyList(), s2,50).isEmpty(), "Empty dataset");
        System.out.println("PASS: support validation at service level");

        // Each of the ten fields contributes independently to distance.
        Profile[] changed = {
            t(8,60), t(1,100),
            new Profile(1.0,60.0,false,"<15 min",false,"notes",16,"public","graduate","female"),
            new Profile(1.0,60.0,true,"15-30 min",false,"notes",16,"public","graduate","female"),
            new Profile(1.0,60.0,true,"<15 min",true,"notes",16,"public","graduate","female"),
            new Profile(1.0,60.0,true,"<15 min",false,"textbook",16,"public","graduate","female"),
            new Profile(1.0,60.0,true,"<15 min",false,"notes",19,"public","graduate","female"),
            new Profile(1.0,60.0,true,"<15 min",false,"notes",16,"private","graduate","female"),
            new Profile(1.0,60.0,true,"<15 min",false,"notes",16,"public","phd","female"),
            new Profile(1.0,60.0,true,"<15 min",false,"notes",16,"public","graduate","other")
        };
        double[] expectedDistances = {7/75.0,.04,.1,.1,.1,.1,.06,.1,.1,.1};
        for (int i = 0; i < changed.length; i++) {
            var match = DatasetManager.rank(List.of(row(30, changed[i], Category.HIGH)), s1, Category.LOW).get(0);
            close(match.distance(), expectedDistances[i]);
            check(!match.differences().equals("No differences"), "Missing field difference");
        }
        matches(DatasetManager.rank(T,t(5,60),Category.LOW),new int[]{5,3,4,6},
            new double[]{0,2/75.0,1/75.0+.03,1/75.0+.03});
        Profile edited = new Profile(2.0,90.0,false,"<15 min",false,"notes",16,"public","graduate","female");
        var editedPatterns = DatasetManager.apriori(P,edited,50);
        check(find(editedPatterns,A,B)==null, "Old profile items persisted");
        supports(find(editedPatterns,A,C),50,0,100);
        supports(find(editedPatterns,A,"Internet=no"),50,0,0);
        System.out.println("PASS: all ten distance fields and edited profiles");

        // Actual CSV and existing controller. Prediction is a test double, not the trained model.
        DatasetManager data = new DatasetManager();
        data.prepareDataset(Path.of("data","Student_Performance.csv"));
        AtomicInteger predictionCalls = new AtomicInteger();
        SystemController controller = new SystemController(data,p -> {
            predictionCalls.incrementAndGet(); return Category.MEDIUM;
        });
        controller.requestPrediction(s1);
        var actualMatches = controller.requestComparison();
        check(actualMatches.size()==5, "Real data comparison size");
        for (var match : actualMatches) {
            check(match.student().observedCategory()==Category.HIGH, "Real data category filter");
            check(match.distance()>=0 && match.distance()<=1, "Real data distance range");
        }
        for (int i=1;i<actualMatches.size();i++)
            check(actualMatches.get(i-1).distance()<=actualMatches.get(i).distance(), "Real data rank order");
        var actualPatterns = controller.requestPatterns(25.0);
        check(!actualPatterns.isEmpty(), "Real data patterns missing");
        for (var pattern : actualPatterns) {
            check(pattern.items().contains(", "), "Single item returned");
            check(Math.max(pattern.low(), Math.max(pattern.medium(), pattern.high()))>=25, "Support below minimum");
        }
        check(predictionCalls.get()==1, "Comparison or patterns called predictor again");
        controller.clear();
        try { controller.requestComparison(); throw new AssertionError("Stale prediction"); }
        catch (IllegalStateException expected) { passed++; }
        controller.requestPrediction(edited);
        check(controller.requestPatterns(25.0).equals(data.findPatterns(edited,25.0)), "Edited profile not used");
        check(predictionCalls.get()==2, "Unexpected predictor calls");
        System.out.println("PASS: real CSV, existing controller, edited profile (fixed prediction test double)");
        // Existing GUI uses the real comparison/pattern methods with a fixed predictor.
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            var ui = new UserInterface(new SystemController(data,p -> Category.MEDIUM), true);
            ui.predict.doClick();
            ui.compare.doClick();
            check(ui.table.getRowCount()==5, "Real comparison GUI results");
            ui.support.setText("25");
            ui.search.doClick();
            check(ui.table.getRowCount()>0, "Real pattern GUI results");
            ui.hours.setText("4");
            check(!ui.compare.isEnabled() && !ui.search.isEnabled(), "Edited profile requires prediction");
        });
        System.out.println("PASS: existing GUI result tables (fixed prediction test double)");
        System.out.println("All " + passed + " assertions passed.");
    }
}
