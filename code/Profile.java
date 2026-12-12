public record Profile(
    Double studyHours, Double attendancePercentage, Boolean internetAccess,
    String travelTime, Boolean extraActivities, String studyMethod,
    Integer age, String schoolType, String parentEducation, String gender
) implements java.io.Serializable {}
