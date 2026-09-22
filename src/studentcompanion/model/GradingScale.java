package studentcompanion.model;

import java.util.Collections;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

/**
 * A configurable percentage-to-letter-grade scale for one course.
 */
public final class GradingScale {

    private final NavigableMap<Double, String> thresholds = new TreeMap<>();

    public GradingScale() {
        addThreshold(90.0, "A");
        addThreshold(80.0, "B");
        addThreshold(70.0, "C");
        addThreshold(60.0, "D");
        addThreshold(0.0, "F");
    }

    public void addThreshold(double minimumPercentage, String letterGrade) {
        if (!Double.isFinite(minimumPercentage)
                || minimumPercentage < 0
                || minimumPercentage > 100) {
            throw new IllegalArgumentException("Grade threshold must be between 0 and 100.");
        }
        if (letterGrade == null || letterGrade.isBlank()) {
            throw new IllegalArgumentException("Letter grade cannot be blank.");
        }
        thresholds.put(minimumPercentage, letterGrade.trim());
    }

    public String getLetterGrade(double percentage) {
        if (!Double.isFinite(percentage)) {
            throw new IllegalArgumentException("Percentage must be finite.");
        }

        Map.Entry<Double, String> matchingThreshold = thresholds.floorEntry(percentage);
        return matchingThreshold == null ? "F" : matchingThreshold.getValue();
    }

    public NavigableMap<Double, String> getThresholds() {
        return Collections.unmodifiableNavigableMap(thresholds);
    }
}
