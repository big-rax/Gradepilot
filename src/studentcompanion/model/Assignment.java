package studentcompanion.model;

import java.util.Objects;

/**
 * A graded assignment represented by earned and possible points.
 */
public final class Assignment {

    private final String name;
    private final double earnedPoints;
    private final double possiblePoints;

    public Assignment(String name, double earnedPoints, double possiblePoints) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Assignment name cannot be blank.");
        }
        if (!Double.isFinite(earnedPoints) || earnedPoints < 0) {
            throw new IllegalArgumentException("Earned points must be a finite, non-negative number.");
        }
        if (!Double.isFinite(possiblePoints) || possiblePoints <= 0) {
            throw new IllegalArgumentException("Possible points must be a finite number greater than zero.");
        }

        this.name = name.trim();
        this.earnedPoints = earnedPoints;
        this.possiblePoints = possiblePoints;
    }

    public String getName() {
        return name;
    }

    public double getEarnedPoints() {
        return earnedPoints;
    }

    public double getPossiblePoints() {
        return possiblePoints;
    }

    public double getPercentage() {
        return (earnedPoints / possiblePoints) * 100.0;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Assignment assignment)) {
            return false;
        }
        return name.equalsIgnoreCase(assignment.name)
                && Double.compare(earnedPoints, assignment.earnedPoints) == 0
                && Double.compare(possiblePoints, assignment.possiblePoints) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(name.toLowerCase(), earnedPoints, possiblePoints);
    }
}
