package studentcompanion;

import studentcompanion.model.Assignment;
import studentcompanion.model.Course;
import studentcompanion.model.GradeCategory;
import studentcompanion.service.GradeCalculator;

/**
 * Small dependency-free checks for the calculation rules.
 *
 * This can later be replaced by JUnit tests when the team adds a test library.
 */
public final class GradeCalculatorChecks {

    private static final double TOLERANCE = 0.0001;

    private GradeCalculatorChecks() {
        // Checks class; do not instantiate.
    }

    public static void main(String[] args) {
        checksWeightedCurrentGrade();
        checksWhatIfDoesNotMutateCourse();
        checksUngradedCategoriesAreNormalized();
        checksCourseCopyKeepsSavedScores();
        checksRequiredEarnedPoints();
        System.out.println("All GradePilot calculation checks passed.");
    }

    private static void checksWeightedCurrentGrade() {
        Course course = new Course("Test course");

        GradeCategory assignments = new GradeCategory("Assignments", 40);
        assignments.addAssignment(new Assignment("Assignment 1", 90, 100));

        GradeCategory exams = new GradeCategory("Exams", 60);
        exams.addAssignment(new Assignment("Midterm", 80, 100));

        course.addCategory(assignments);
        course.addCategory(exams);

        assertClose(84.0, GradeCalculator.calculateCurrentGrade(course), "weighted current grade");
    }

    private static void checksWhatIfDoesNotMutateCourse() {
        Course course = new Course("Test course");
        GradeCategory exams = new GradeCategory("Exams", 100);
        exams.addAssignment(new Assignment("Midterm", 80, 100));
        course.addCategory(exams);

        double projected = GradeCalculator.calculateWhatIfGrade(
                course,
                exams,
                new Assignment("Possible final", 100, 100));

        assertClose(90.0, projected, "what-if grade");
        assertClose(80.0, GradeCalculator.calculateCurrentGrade(course), "unchanged current grade");
        if (exams.getAssignments().size() != 1) {
            throw new AssertionError("What-if calculation changed the course assignments.");
        }
    }

    private static void checksUngradedCategoriesAreNormalized() {
        Course course = new Course("Test course");

        GradeCategory assignments = new GradeCategory("Assignments", 50);
        assignments.addAssignment(new Assignment("Assignment 1", 90, 100));

        GradeCategory finalExam = new GradeCategory("Final exam", 50);
        course.addCategory(assignments);
        course.addCategory(finalExam);

        assertClose(90.0,
                GradeCalculator.calculateCurrentGrade(course),
                "grade with an ungraded category");
    }

    private static void checksCourseCopyKeepsSavedScores() {
        Course course = new Course("Test course");
        GradeCategory exams = new GradeCategory("Exams", 100);
        exams.addAssignment(new Assignment("Midterm", 80, 100));
        course.addCategory(exams);

        Course whatIfCourse = course.copy();
        GradeCategory whatIfExams = whatIfCourse.getCategories().get(0);
        whatIfExams.replaceAssignment(0, new Assignment("Midterm", 100, 100));
        whatIfExams.addAssignment(new Assignment("Final", 60, 100));

        assertClose(80.0, GradeCalculator.calculateCurrentGrade(whatIfCourse), "what-if copy grade");
        assertClose(80.0, exams.getAssignments().get(0).getEarnedPoints(), "saved midterm score");
        if (exams.getAssignments().size() != 1) {
            throw new AssertionError("What-if changes reached the saved course.");
        }

        whatIfExams.removeAssignment(1);
        assertClose(100.0, GradeCalculator.calculateCurrentGrade(whatIfCourse), "copy after removal");
    }

    private static void checksRequiredEarnedPoints() {
        Course course = new Course("Test course");

        GradeCategory exams = new GradeCategory("Exams", 70);
        exams.addAssignment(new Assignment("Midterm", 80, 100));

        GradeCategory finalExam = new GradeCategory("Final exam", 30);
        course.addCategory(exams);
        course.addCategory(finalExam);

        double required = GradeCalculator.calculateRequiredEarnedPoints(course, finalExam, 100, 80);
        assertClose(80.0, required, "points needed to keep the grade");

        double projected = GradeCalculator.calculateWhatIfGrade(
                course,
                finalExam,
                new Assignment("Final", required, 100));
        assertClose(80.0, projected, "grade using the required points");
    }

    private static void assertClose(double expected, double actual, String description) {
        if (Math.abs(expected - actual) > TOLERANCE) {
            throw new AssertionError(String.format(
                    "%s expected %.4f but received %.4f",
                    description,
                    expected,
                    actual));
        }
    }
}
