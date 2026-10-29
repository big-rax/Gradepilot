package studentcompanion;

import java.util.List;
import java.util.Objects;
import java.util.Scanner;

import studentcompanion.model.Assignment;
import studentcompanion.model.Course;
import studentcompanion.model.GradeCategory;
import studentcompanion.service.GradeCalculator;

/**
 * Temporary user interface for testing the GradePilot workflow before JavaFX.
 */
public final class ConsoleApplication {

    private final Scanner scanner;

    public ConsoleApplication() {
        this(new Scanner(System.in));
    }

    public ConsoleApplication(Scanner scanner) {
        this.scanner = Objects.requireNonNull(scanner, "Scanner cannot be null.");
    }

    public void run() {
        printWelcome();

        Course course = collectCourse();
        displayCourseSummary(course);

        if (!hasGradedCategory(course)) {
            System.out.println("Add at least one assignment before calculating a grade.");
            return;
        }

        double currentGrade = GradeCalculator.calculateCurrentGrade(course);
        System.out.printf("%nCurrent grade: %.2f%% (%s)%n",
                currentGrade,
                course.getLetterGrade(currentGrade));

        if (readYesNo("Would you like to test a what-if assignment? (y/n): ")) {
            runWhatIfCalculation(course, currentGrade);
        }

        System.out.println("\nGradePilot session complete.");
    }

    private void printWelcome() {
        System.out.println("========================================");
        System.out.println("          GradePilot Calculator");
        System.out.println("========================================");
        System.out.println("Enter one course and its current grade data.");
        System.out.println("Categories without assignments are excluded from the current grade.");
        System.out.println();
    }

    private Course collectCourse() {
        String courseName = readRequiredText("Course name: ");
        Course course = new Course(courseName);
        int categoryCount = readInt("Number of grade categories: ", 1, 20);

        for (int categoryNumber = 1; categoryNumber <= categoryCount; categoryNumber++) {
            addCategory(course, categoryNumber);
        }

        return course;
    }

    private void addCategory(Course course, int categoryNumber) {
        while (true) {
            System.out.printf("%nCategory %d%n", categoryNumber);
            String categoryName = readRequiredText("Category name: ");
            double weight = readDouble("Category weight percentage: ", 0.0001);

            try {
                GradeCategory category = new GradeCategory(categoryName, weight);
                course.addCategory(category);
                collectAssignments(category);
                return;
            } catch (IllegalArgumentException exception) {
                System.out.println("Category could not be added: " + exception.getMessage());
                System.out.println("Please enter the category again.");
            }
        }
    }

    private void collectAssignments(GradeCategory category) {
        int assignmentCount = readInt(
                "Number of assignments already graded in this category: ",
                0,
                100);

        for (int assignmentNumber = 1; assignmentNumber <= assignmentCount; assignmentNumber++) {
            System.out.printf("Assignment %d%n", assignmentNumber);
            String assignmentName = readRequiredText("Assignment name: ");
            double earnedPoints = readDouble("Earned points: ", 0.0);
            double possiblePoints = readDouble("Possible points: ", 0.0001);
            category.addAssignment(new Assignment(assignmentName, earnedPoints, possiblePoints));
        }
    }

    private void displayCourseSummary(Course course) {
        System.out.printf("%nCourse summary for %s%n", course.getName());
        System.out.println("----------------------------------------");

        List<GradeCategory> categories = course.getCategories();
        for (GradeCategory category : categories) {
            if (category.hasAssignments()) {
                System.out.printf("%s (%.2f%% weight): %.2f%%%n",
                        category.getName(),
                        category.getWeightPercent(),
                        category.getPercentage());
            } else {
                System.out.printf("%s (%.2f%% weight): no assignments yet%n",
                        category.getName(),
                        category.getWeightPercent());
            }
        }
    }

    private void runWhatIfCalculation(Course course, double currentGrade) {
        List<GradeCategory> categories = course.getCategories();

        System.out.println("\nChoose the category for the possible assignment:");
        for (int i = 0; i < categories.size(); i++) {
            System.out.printf("%d. %s%n", i + 1, categories.get(i).getName());
        }

        int categoryNumber = readInt("Category number: ", 1, categories.size());
        GradeCategory targetCategory = categories.get(categoryNumber - 1);
        double earnedPoints = readDouble("Possible assignment earned points: ", 0.0);
        double possiblePoints = readDouble("Possible assignment total points: ", 0.0001);

        Assignment futureAssignment = new Assignment(
                "What-if assignment",
                earnedPoints,
                possiblePoints);
        double projectedGrade = GradeCalculator.calculateWhatIfGrade(
                course,
                targetCategory,
                futureAssignment);

        System.out.printf("%nCurrent grade: %.2f%%%n", currentGrade);
        System.out.printf("Projected grade: %.2f%% (%s)%n",
                projectedGrade,
                course.getLetterGrade(projectedGrade));
        System.out.println("The what-if assignment was not added to the course data.");
    }

    private boolean hasGradedCategory(Course course) {
        return course.getCategories().stream().anyMatch(GradeCategory::hasAssignments);
    }

    private String readRequiredText(String prompt) {
        while (true) {
            System.out.print(prompt);
            String value = scanner.nextLine().trim();
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("This value cannot be blank.");
        }
    }

    private int readInt(String prompt, int minimum, int maximum) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();

            try {
                int value = Integer.parseInt(input);
                if (value >= minimum && value <= maximum) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // The message below explains the expected input.
            }

            System.out.printf("Enter a whole number from %d to %d.%n", minimum, maximum);
        }
    }

    private double readDouble(String prompt, double minimum) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();

            try {
                double value = Double.parseDouble(input);
                if (Double.isFinite(value) && value >= minimum) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // The message below explains the expected input.
            }

            System.out.printf("Enter a finite number greater than or equal to %.4f.%n", minimum);
        }
    }

    private boolean readYesNo(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim().toLowerCase();
            if (input.equals("y") || input.equals("yes")) {
                return true;
            }
            if (input.equals("n") || input.equals("no")) {
                return false;
            }
            System.out.println("Please enter y or n.");
        }
    }
}
