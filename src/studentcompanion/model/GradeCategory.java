package studentcompanion.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A weighted group of assignments, such as exams or homework.
 */
public final class GradeCategory {

    private final String name;
    private final double weightPercent;
    private final List<Assignment> assignments = new ArrayList<>();

    public GradeCategory(String name, double weightPercent) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Category name cannot be blank.");
        }
        if (!Double.isFinite(weightPercent) || weightPercent <= 0 || weightPercent > 100) {
            throw new IllegalArgumentException("Category weight must be greater than 0 and no more than 100.");
        }

        this.name = name.trim();
        this.weightPercent = weightPercent;
    }

    public void addAssignment(Assignment assignment) {
        if (assignment == null) {
            throw new IllegalArgumentException("Assignment cannot be null.");
        }
        assignments.add(assignment);
    }

    /**
     * Replaces an assignment's stored values so a user can correct its score.
     */
    public void replaceAssignment(int index, Assignment assignment) {
        if (assignment == null) {
            throw new IllegalArgumentException("Assignment cannot be null.");
        }
        if (index < 0 || index >= assignments.size()) {
            throw new IndexOutOfBoundsException("Assignment index is out of range.");
        }
        assignments.set(index, assignment);
    }

    public void removeAssignment(int index) {
        if (index < 0 || index >= assignments.size()) {
            throw new IndexOutOfBoundsException("Assignment index is out of range.");
        }
        assignments.remove(index);
    }

    /**
     * Creates an independent copy so changes to one category never affect the other.
     */
    public GradeCategory copy() {
        GradeCategory copy = new GradeCategory(name, weightPercent);
        copy.assignments.addAll(assignments);
        return copy;
    }

    public String getName() {
        return name;
    }

    public double getWeightPercent() {
        return weightPercent;
    }

    public List<Assignment> getAssignments() {
        return Collections.unmodifiableList(assignments);
    }

    public boolean hasAssignments() {
        return !assignments.isEmpty();
    }

    public double getEarnedPoints() {
        return assignments.stream()
                .mapToDouble(Assignment::getEarnedPoints)
                .sum();
    }

    public double getPossiblePoints() {
        return assignments.stream()
                .mapToDouble(Assignment::getPossiblePoints)
                .sum();
    }

    public double getPercentage() {
        if (!hasAssignments()) {
            return 0.0;
        }
        return (getEarnedPoints() / getPossiblePoints()) * 100.0;
    }
}

