import java.util.List;
import javax.swing.SwingUtilities;

// Fixed example rows for layout review. The production entry point never calls this class.
public class Preview {
    static SystemController controller() {
        var data = new DatasetManager() {
            public List<Match> compareHigher(Profile p, Category category) {
                Profile other = new Profile(4.0,p.attendancePercentage(),p.internetAccess(),p.travelTime(),
                    p.extraActivities(),p.studyMethod(),p.age(),p.schoolType(),p.parentEducation(),p.gender());
                return List.of(new Match(new StudentRecord(4,other,Category.HIGH),
                    Math.abs(p.studyHours()-4)/75, "Study hours: " + p.studyHours() + " to 4"));
            }
            public List<Pattern> findPatterns(Profile p, double minimum) {
                return List.of(new Pattern("Study method: " + p.studyMethod() + ", school: " + p.schoolType(),
                    50.0,0.0,100.0));
            }
        };
        return new SystemController(data,p -> Category.MEDIUM);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> UserInterface.open(controller(),true));
    }
}
