package studentcompanion;

import java.util.Scanner;

import studentcompanion.model.Assignment;
import studentcompanion.model.Course;
import studentcompanion.model.GradeCategory;
import studentcompanion.service.GradeCalculator;

/**
 * Console launcher for GradePilot's core course and grade-entry flow.
 */
public final class Calculator {

    private Calculator() {
        // Launcher class; do not instantiate.
    }

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            System.out.println("Welcome to GradePilot!");
            System.out.println();

            String courseName = readNonBlankLine(scanner, "Enter the course name: ");
            Course course = new Course(courseName);

            // Weighted category setup belongs to a later sprint. For now, all
            // manually entered assignments are stored in one 100% category.
            GradeCategory coursework = new GradeCategory("Coursework", 100.0);
            course.addCategory(coursework);

            System.out.println();
            System.out.println("Enter at least one assignment for " + course.getName() + ".");

            boolean addAnotherAssignment;
            do {
                String assignmentName = readNonBlankLine(scanner, "Assignment name: ");
                double earnedPoints = readNonNegativeDouble(scanner, "Points earned: ");
                double possiblePoints = readPositiveDouble(scanner, "Points possible: ");

                coursework.addAssignment(
                        new Assignment(assignmentName, earnedPoints, possiblePoints));

                addAnotherAssignment = readYesOrNo(
                        scanner,
                        "Add another assignment? (y/n): ");
                System.out.println();
            } while (addAnotherAssignment);

            displayCurrentGrade(course);
        }
    }

    private static void displayCurrentGrade(Course course) {
        double currentGrade = GradeCalculator.calculateCurrentGrade(course);

        System.out.printf("Course: %s%n", course.getName());
        System.out.printf("Current grade: %.2f%% (%s)%n",
                currentGrade,
                course.getLetterGrade(currentGrade));
    }

    private static String readNonBlankLine(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String value = scanner.nextLine().trim();
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("Please enter a value.");
        }
    }

    private static double readNonNegativeDouble(Scanner scanner, String prompt) {
        while (true) {
            double value = readDouble(scanner, prompt);
            if (value >= 0) {
                return value;
            }
            System.out.println("Points earned cannot be negative.");
        }
    }

    private static double readPositiveDouble(Scanner scanner, String prompt) {
        while (true) {
            double value = readDouble(scanner, prompt);
            if (value > 0) {
                return value;
            }
            System.out.println("Points possible must be greater than zero.");
        }
    }

    private static double readDouble(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                double value = Double.parseDouble(input);
                if (Double.isFinite(value)) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // Display the same helpful message for all invalid number input.
            }
            System.out.println("Please enter a valid number.");
        }
    }

    private static boolean readYesOrNo(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String answer = scanner.nextLine().trim();
            if (answer.equalsIgnoreCase("y") || answer.equalsIgnoreCase("yes")) {
                return true;
            }
            if (answer.equalsIgnoreCase("n") || answer.equalsIgnoreCase("no")) {
                return false;
            }
            System.out.println("Please enter y or n.");
        }
    }
}
