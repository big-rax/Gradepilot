package studentcompanion.service;

import java.util.Objects;

import studentcompanion.model.Assignment;
import studentcompanion.model.Course;
import studentcompanion.model.GradeCategory;

/**
 * Performs current-grade and what-if calculations without owning course data.
 */
public final class GradeCalculator {

    private static final double MINIMUM_ACTIVE_WEIGHT = 0.0000001;

    private GradeCalculator() {
        // Utility class; do not instantiate.
    }

    /**
     * Calculates the current percentage using categories that contain assignments.
     */
    public static double calculateCurrentGrade(Course course) {
        Objects.requireNonNull(course, "Course cannot be null.");
        return calculate(course, null, null);
    }

    /**
     * Calculates a possible future grade without adding the future assignment to the course.
     */
    public static double calculateWhatIfGrade(
            Course course,
            GradeCategory targetCategory,
            Assignment futureAssignment) {

        Objects.requireNonNull(course, "Course cannot be null.");
        Objects.requireNonNull(targetCategory, "Target category cannot be null.");
        Objects.requireNonNull(futureAssignment, "Future assignment cannot be null.");

        if (!course.containsCategory(targetCategory)) {
            throw new IllegalArgumentException("Target category must belong to the course.");
        }

        return calculate(course, targetCategory, futureAssignment);
    }

    private static double calculate(
            Course course,
            GradeCategory targetCategory,
            Assignment futureAssignment) {

        double weightedPercentageTotal = 0.0;
        double activeWeightTotal = 0.0;

        for (GradeCategory category : course.getCategories()) {
            boolean isWhatIfCategory = category == targetCategory;
            boolean categoryIsActive = category.hasAssignments() || isWhatIfCategory;

            if (!categoryIsActive) {
                continue;
            }

            double categoryPercentage = category.getPercentage();
            if (isWhatIfCategory) {
                double futureEarnedPoints = category.getEarnedPoints()
                        + futureAssignment.getEarnedPoints();
                double futurePossiblePoints = category.getPossiblePoints()
                        + futureAssignment.getPossiblePoints();
                categoryPercentage = (futureEarnedPoints / futurePossiblePoints) * 100.0;
            }

            weightedPercentageTotal += categoryPercentage * category.getWeightPercent();
            activeWeightTotal += category.getWeightPercent();
        }

        if (activeWeightTotal < MINIMUM_ACTIVE_WEIGHT) {
            throw new IllegalStateException("At least one graded category is required.");
        }

        // Normalize active weights so ungraded categories do not count as zero.
        return weightedPercentageTotal / activeWeightTotal;
    }
}
