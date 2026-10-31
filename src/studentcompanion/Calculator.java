package studentcompanion;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import studentcompanion.model.Assignment;
import studentcompanion.model.Course;
import studentcompanion.model.GradeCategory;
import studentcompanion.service.GradeCalculator;

/**
 * Console launcher for GradePilot's course, category, and grade-entry flow.
 */
public final class Calculator {

    private static final double WEIGHT_TOLERANCE = 0.000001;
    private static final double SCORE_TOLERANCE = 0.000001;

    private Calculator() {
        // Launcher class; do not instantiate.
    }

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            List<Course> courses = new ArrayList<>();

            System.out.println("Welcome to GradePilot!");
            System.out.println();

            addCourses(scanner, courses);
            manageCourses(scanner, courses);
        }
    }

    /**
     * Adds one or more courses, asking after each one whether to add another.
     */
    private static void addCourses(Scanner scanner, List<Course> courses) {
        boolean addAnotherCourse;
        do {
            Course course = createCourse(scanner);
            courses.add(course);

            System.out.println();
            displayCurrentGrade(course);
            System.out.println();

            addAnotherCourse = readYesOrNo(
                    scanner,
                    "Would you like to add another course? (y/n): ");
            System.out.println();
        } while (addAnotherCourse);
    }

    private static Course createCourse(Scanner scanner) {
        String courseName = readNonBlankLine(scanner, "Enter the course name: ");
        Course course = new Course(courseName);

        collectCategories(scanner, course);

        System.out.println();
        System.out.println("Enter assignments for " + course.getName() + ".");

        boolean addAnotherAssignment;
        do {
            String assignmentName = readNonBlankLine(scanner, "Assignment name: ");
            GradeCategory category = readCategory(scanner, course.getCategories());
            double earnedPoints = readNonNegativeDouble(scanner, "Points earned: ");
            double possiblePoints = readPositiveDouble(scanner, "Points possible: ");

            category.addAssignment(
                    new Assignment(assignmentName, earnedPoints, possiblePoints));

            addAnotherAssignment = readYesOrNo(
                    scanner,
                    "Add another assignment? (y/n): ");
            System.out.println();
        } while (addAnotherAssignment);

        return course;
    }

    /**
     * Collects category names and weights until the course is weighted to 100%.
     */
    private static void collectCategories(Scanner scanner, Course course) {
        System.out.println("Set up grade categories. Their weights must total 100%.");
        System.out.println();

        while (100.0 - course.getTotalWeightPercent() > WEIGHT_TOLERANCE) {
            double remainingWeight = 100.0 - course.getTotalWeightPercent();
            String categoryName = readNonBlankLine(scanner, "Category name: ");
            double categoryWeight = readPositiveDouble(
                    scanner,
                    String.format("Category weight (%.2f%% remaining): ", remainingWeight));

            if (categoryWeight > remainingWeight + WEIGHT_TOLERANCE) {
                System.out.printf(
                        "That exceeds the remaining weight of %.2f%%. Please try again.%n%n",
                        remainingWeight);
                continue;
            }

            // Avoid leaving a tiny floating-point remainder when the user enters
            // the displayed remaining weight as the final category.
            if (Math.abs(categoryWeight - remainingWeight) <= WEIGHT_TOLERANCE) {
                categoryWeight = remainingWeight;
            }

            try {
                course.addCategory(new GradeCategory(categoryName, categoryWeight));
                System.out.printf("Added %s at %.2f%%.%n%n", categoryName, categoryWeight);
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
                System.out.println("Please enter that category again.");
                System.out.println();
            }
        }

        System.out.println("Category weights total 100.00%.");
    }

    private static void manageCourses(Scanner scanner, List<Course> courses) {
        while (true) {
            displayCourses(courses);

            System.out.println();
            System.out.println("What would you like to do?");
            System.out.println("1) Edit assignment scores");
            System.out.println("2) Add another course");
            System.out.println("3) Run what-if scenarios");
            System.out.println("4) Exit GradePilot");

            int selection = readInteger(scanner, "Enter selection: ");
            System.out.println();

            switch (selection) {
                case 1:
                    Course courseToEdit = readCourse(scanner, courses);
                    editAssignmentScores(scanner, courseToEdit);
                    break;
                case 2:
                    addCourses(scanner, courses);
                    break;
                case 3:
                    Course courseToTest = readCourse(scanner, courses);
                    System.out.println();
                    runWhatIfScenarios(scanner, courseToTest);
                    break;
                case 4:
                    System.out.println("Goodbye!");
                    return;
                default:
                    System.out.println("Please choose 1, 2, 3, or 4.");
                    System.out.println();
            }
        }
    }

    /**
     * Explores possible outcomes for a course without changing its saved grades.
     */
    private static void runWhatIfScenarios(Scanner scanner, Course course) {
        while (true) {
            System.out.printf("What-if scenarios for %s:%n", course.getName());
            System.out.println("1) Try a score on a future assignment");
            System.out.println("2) Find the score needed for a target grade");
            System.out.println("3) Back to main menu");

            int selection = readInteger(scanner, "Enter selection: ");
            System.out.println();

            switch (selection) {
                case 1:
                    projectFutureAssignment(scanner, course);
                    break;
                case 2:
                    findRequiredScore(scanner, course);
                    break;
                case 3:
                    return;
                default:
                    System.out.println("Please choose 1, 2, or 3.");
                    System.out.println();
            }
        }
    }

    private static void projectFutureAssignment(Scanner scanner, Course course) {
        GradeCategory category = readCategory(scanner, course.getCategories());
        double earnedPoints = readNonNegativeDouble(scanner, "Points you might earn: ");
        double possiblePoints = readPositiveDouble(scanner, "Points possible: ");

        double currentGrade = GradeCalculator.calculateCurrentGrade(course);
        double projectedGrade = GradeCalculator.calculateWhatIfGrade(
                course,
                category,
                new Assignment("What-if assignment", earnedPoints, possiblePoints));

        System.out.println();
        System.out.printf("Current grade: %.2f%% (%s)%n",
                currentGrade,
                course.getLetterGrade(currentGrade));
        System.out.printf("Projected grade: %.2f%% (%s)%n",
                projectedGrade,
                course.getLetterGrade(projectedGrade));
        System.out.printf("Change: %+.2f%%%n", projectedGrade - currentGrade);
        System.out.println("This scenario was not saved to your course.");
        System.out.println();
    }

    private static void findRequiredScore(Scanner scanner, Course course) {
        GradeCategory category = readCategory(scanner, course.getCategories());
        double possiblePoints = readPositiveDouble(scanner, "Points possible: ");
        double targetGrade = readPositiveDouble(scanner, "Target course grade (%): ");

        double requiredPoints = GradeCalculator.calculateRequiredEarnedPoints(
                course,
                category,
                possiblePoints,
                targetGrade);

        System.out.println();
        if (requiredPoints <= 0) {
            System.out.printf(
                    "You will reach %.2f%% (%s) with any score on this assignment.%n",
                    targetGrade,
                    course.getLetterGrade(targetGrade));
        } else if (requiredPoints > possiblePoints + SCORE_TOLERANCE) {
            System.out.printf(
                    "You would need %.2f / %.2f points (%.2f%%), so %.2f%% (%s) is out of reach "
                            + "on this assignment without extra credit.%n",
                    requiredPoints,
                    possiblePoints,
                    (requiredPoints / possiblePoints) * 100.0,
                    targetGrade,
                    course.getLetterGrade(targetGrade));
        } else {
            System.out.printf(
                    "You need at least %.2f / %.2f points (%.2f%%) to reach %.2f%% (%s).%n",
                    requiredPoints,
                    possiblePoints,
                    (requiredPoints / possiblePoints) * 100.0,
                    targetGrade,
                    course.getLetterGrade(targetGrade));
        }
        System.out.println();
    }

    private static void displayCourses(List<Course> courses) {
        System.out.println("Your courses:");
        for (int index = 0; index < courses.size(); index++) {
            Course course = courses.get(index);
            double grade = GradeCalculator.calculateCurrentGrade(course);
            System.out.printf(
                    "%d) %s: %.2f%% (%s)%n",
                    index + 1,
                    course.getName(),
                    grade,
                    course.getLetterGrade(grade));
        }
    }

    private static Course readCourse(Scanner scanner, List<Course> courses) {
        while (true) {
            displayCourses(courses);
            int selection = readInteger(scanner, "Choose a course number: ");
            if (selection >= 1 && selection <= courses.size()) {
                return courses.get(selection - 1);
            }
            System.out.printf("Choose a number from 1 to %d.%n%n", courses.size());
        }
    }

    private static void editAssignmentScores(Scanner scanner, Course course) {
        boolean editAnotherAssignment;
        do {
            GradeCategory category;
            do {
                category = readCategory(scanner, course.getCategories());
                if (!category.hasAssignments()) {
                    System.out.println("That category has no assignments to edit. Choose another.");
                    System.out.println();
                }
            } while (!category.hasAssignments());

            List<Assignment> assignments = category.getAssignments();
            for (int index = 0; index < assignments.size(); index++) {
                Assignment assignment = assignments.get(index);
                System.out.printf(
                        "%d) %s: %.2f / %.2f points%n",
                        index + 1,
                        assignment.getName(),
                        assignment.getEarnedPoints(),
                        assignment.getPossiblePoints());
            }

            int assignmentSelection;
            while (true) {
                assignmentSelection = readInteger(scanner, "Choose an assignment number: ");
                if (assignmentSelection >= 1 && assignmentSelection <= assignments.size()) {
                    break;
                }
                System.out.printf(
                        "Choose a number from 1 to %d.%n",
                        assignments.size());
            }

            Assignment existingAssignment = assignments.get(assignmentSelection - 1);
            System.out.printf(
                    "Updating %s. Enter its new score below.%n",
                    existingAssignment.getName());

            double newEarnedPoints = readNonNegativeDouble(scanner, "New points earned: ");
            double newPossiblePoints = readPositiveDouble(scanner, "New points possible: ");

            category.replaceAssignment(
                    assignmentSelection - 1,
                    new Assignment(
                            existingAssignment.getName(),
                            newEarnedPoints,
                            newPossiblePoints));

            System.out.println("Assignment score updated.");
            System.out.println();

            editAnotherAssignment = readYesOrNo(
                    scanner,
                    "Edit another assignment? (y/n): ");
            System.out.println();
        } while (editAnotherAssignment);

        displayCurrentGrade(course);
        System.out.println();
    }

    private static GradeCategory readCategory(
            Scanner scanner,
            List<GradeCategory> categories) {
        while (true) {
            System.out.println("Choose the assignment's category:");
            for (int index = 0; index < categories.size(); index++) {
                GradeCategory category = categories.get(index);
                System.out.printf(
                        "%d) %s (%.2f%%)%n",
                        index + 1,
                        category.getName(),
                        category.getWeightPercent());
            }

            int selection = readInteger(scanner, "Category number: ");
            if (selection >= 1 && selection <= categories.size()) {
                return categories.get(selection - 1);
            }
            System.out.printf("Choose a number from 1 to %d.%n%n", categories.size());
        }
    }

    private static void displayCurrentGrade(Course course) {
        double currentGrade = GradeCalculator.calculateCurrentGrade(course);

        System.out.println("Category grades:");
        for (GradeCategory category : course.getCategories()) {
            if (category.hasAssignments()) {
                System.out.printf(
                        "- %s: %.2f%% (weight %.2f%%)%n",
                        category.getName(),
                        category.getPercentage(),
                        category.getWeightPercent());
            } else {
                System.out.printf(
                        "- %s: not graded yet (weight %.2f%%; excluded from current grade)%n",
                        category.getName(),
                        category.getWeightPercent());
            }
        }

        System.out.println();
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
            System.out.println("Value must be greater than zero.");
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

    private static int readInteger(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException ignored) {
                System.out.println("Please enter a whole number.");
            }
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

