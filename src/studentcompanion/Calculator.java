package studentcompanion;

import studentcompanion.model.Assignment;
import studentcompanion.model.Course;
import studentcompanion.model.GradeCategory;
import studentcompanion.service.GradeCalculator;

/**
 * Temporary console launcher for the first GradePilot milestone.
 */
public final class Calculator {

    private Calculator() {
        // Launcher class; do not instantiate.
    }

    public static void main(String[] args) {
        Course course = createSampleCourse();

        double currentGrade = GradeCalculator.calculateCurrentGrade(course);
        Assignment possibleFinalExam = new Assignment("Possible final exam", 85, 100);
        GradeCategory exams = course.getCategories().get(1);
        double whatIfGrade = GradeCalculator.calculateWhatIfGrade(
                course,
                exams,
                possibleFinalExam);

        System.out.printf("Course: %s%n", course.getName());
        System.out.printf("Current grade: %.2f%% (%s)%n",
                currentGrade,
                course.getLetterGrade(currentGrade));
        System.out.printf("What-if grade after an 85/100 exam: %.2f%% (%s)%n",
                whatIfGrade,
                course.getLetterGrade(whatIfGrade));
    }

    private static Course createSampleCourse() {
        Course course = new Course("COMP 380");

        GradeCategory assignments = new GradeCategory("Assignments", 40);
        assignments.addAssignment(new Assignment("Proposal", 92, 100));
        assignments.addAssignment(new Assignment("Requirements review", 88, 100));

        GradeCategory exams = new GradeCategory("Exams", 60);
        exams.addAssignment(new Assignment("Midterm", 80, 100));

        course.addCategory(assignments);
        course.addCategory(exams);
        return course;
    }
}

