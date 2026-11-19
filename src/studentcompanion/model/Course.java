package studentcompanion.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A course containing weighted grade categories and a course-specific grading scale.
 */
public final class Course {

    private final String name;
    private final GradingScale gradingScale;
    private final List<GradeCategory> categories = new ArrayList<>();

    public Course(String name) {
        this(name, new GradingScale());
    }

    public Course(String name, GradingScale gradingScale) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Course name cannot be blank.");
        }
        if (gradingScale == null) {
            throw new IllegalArgumentException("Grading scale cannot be null.");
        }

        this.name = name.trim();
        this.gradingScale = gradingScale;
    }

    public void addCategory(GradeCategory category) {
        if (category == null) {
            throw new IllegalArgumentException("Category cannot be null.");
        }
        if (categories.stream()
                .anyMatch(existing -> existing.getName().equalsIgnoreCase(category.getName()))) {
            throw new IllegalArgumentException("A category with that name already exists.");
        }
        if (getTotalWeightPercent() + category.getWeightPercent() > 100.0) {
            throw new IllegalArgumentException("Category weights cannot add up to more than 100 percent.");
        }
        categories.add(category);
    }

    /**
     * Creates an independent copy so what-if changes never reach the saved course.
     */
    public Course copy() {
        Course copy = new Course(name, gradingScale);
        for (GradeCategory category : categories) {
            copy.addCategory(category.copy());
        }
        return copy;
    }

    public String getName() {
        return name;
    }

    public GradingScale getGradingScale() {
        return gradingScale;
    }

    public List<GradeCategory> getCategories() {
        return Collections.unmodifiableList(categories);
    }

    public boolean containsCategory(GradeCategory category) {
        return categories.contains(category);
    }

    public double getTotalWeightPercent() {
        return categories.stream()
                .mapToDouble(GradeCategory::getWeightPercent)
                .sum();
    }

    public String getLetterGrade(double percentage) {
        return gradingScale.getLetterGrade(percentage);
    }
}