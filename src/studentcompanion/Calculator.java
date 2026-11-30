package studentcompanion;

import java.io.IOException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

import studentcompanion.model.Assignment;
import studentcompanion.model.Course;
import studentcompanion.model.GradeCategory;
import studentcompanion.service.GradeCalculator;
import studentcompanion.service.StudentDataStore;

/**
 * Console launcher for GradePilot's course, category, and grade-entry flow.
 */
public final class Calculator {

    private static final double WEIGHT_TOLERANCE = 0.000001;
    private static final double SCORE_TOLERANCE = 0.000001;
    private static final StudentDataStore DATA_STORE = StudentDataStore.forCurrentUser();

    private Calculator() {
        // Launcher class; do not instantiate.
    }

    public static void main(String[] args) {
        List<Course> courses;
        try {
            courses = DATA_STORE.load();
        } catch (IOException exception) {
            System.out.println("Could not load your saved data: " + exception.getMessage());
            System.out.println("Your save has been left untouched. Check this file before restarting:");
            System.out.println(DATA_STORE.getFile());
            return;
        }
        try (Scanner scanner = new Scanner(System.in)) {
            System.out.println("Welcome to GradePilot!");
            System.out.println("Save file: " + DATA_STORE.getFile());
            System.out.println();

            try {
                if (courses.isEmpty()) {
                    addCourses(scanner, courses);
                } else {
                    System.out.println("Loaded your saved courses.");
                }
                manageCourses(scanner, courses);
            } catch (NoSuchElementException exception) {
                System.out.println("\nInput closed. Saving completed courses and score changes.");
                saveCourses(courses);
            }
        }
    }

    private static boolean saveCourses(List<Course> courses) {
        try {
            DATA_STORE.save(courses);
            System.out.println("Student data saved.");
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save your data: " + exception.getMessage());
            System.out.println("Changes are still in memory. Check the save location and try again.");
            return false;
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
            saveCourses(courses);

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
            if (courses.isEmpty()) {
                System.out.println("No courses are currently saved.");
                System.out.println("1) Add a course");
                System.out.println("2) Save and exit GradePilot");

                int selection = readInteger(scanner, "Enter selection: ");
                System.out.println();
                if (selection == 1) {
                    addCourses(scanner, courses);
                } else if (selection == 2) {
                    if (saveCourses(courses)) {
                        System.out.println("Goodbye!");
                        return;
                    }
                } else {
                    System.out.println("Please choose 1 or 2.");
                    System.out.println();
                }
                continue;
            }

            System.out.println("What would you like to do?");
            System.out.println("1) Edit assignment scores");
            System.out.println("2) Add another course");
            System.out.println("3) Run what-if scenarios");
            System.out.println("4) Delete a course");
            System.out.println("5) Save and exit GradePilot");

            int selection = readInteger(scanner, "Enter selection: ");
            System.out.println();

            switch (selection) {
                case 1:
                    Course courseToEdit = readCourse(scanner, courses);
                    editAssignmentScores(scanner, courseToEdit, courses);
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
                    deleteCourse(scanner, courses);
                    break;
                case 5:
                    if (saveCourses(courses)) {
                        System.out.println("Goodbye!");
                        return;
                    }
                    break;
                default:
                    System.out.println("Please choose a number from 1 to 5.");
                    System.out.println();
            }
        }
    }

    /** Deletes a selected course only after the user confirms the action. */
    private static void deleteCourse(Scanner scanner, List<Course> courses) {
        Course courseToDelete = readCourse(scanner, courses);
        boolean confirmed = readYesOrNo(
                scanner,
                "Delete " + courseToDelete.getName()
                        + " and its saved assignments from this device? (y/n): ");
        if (!confirmed) {
            System.out.println("Course deletion canceled.");
            System.out.println();
            return;
        }

        try {
            if (DATA_STORE.deleteCourse(courses, courseToDelete)) {
                System.out.println("Course deleted and saved.");
            } else {
                System.out.println("That course is no longer in the saved list.");
            }
        } catch (IOException exception) {
            System.out.println("Could not save the deletion: " + exception.getMessage());
            System.out.println("The course was kept. Check the save location and try again.");
        }
        System.out.println();
    }

    /**
     * Lets the user try out scores on a copy of the course, like Canvas's What-If Scores,
     * so the saved course is never changed.
     */
    private static void runWhatIfScenarios(Scanner scanner, Course course) {
        Course whatIfCourse = course.copy();

        while (true) {
            displayWhatIfScenario(course, whatIfCourse);

            System.out.println();
            System.out.println("What would you like to try?");
            System.out.println("1) Change an assignment's score");
            System.out.println("2) Add a hypothetical assignment");
            System.out.println("3) Undo one hypothetical score");
            System.out.println("4) Reset all hypothetical scores");
            System.out.println("5) Find the score needed for a target grade");
            System.out.println("6) Back to main menu");

            int selection = readInteger(scanner, "Enter selection: ");
            System.out.println();

            switch (selection) {
                case 1:
                    changeWhatIfScore(scanner, whatIfCourse);
                    break;
                case 2:
                    addWhatIfAssignment(scanner, whatIfCourse);
                    break;
                case 3:
                    undoWhatIfScore(scanner, course, whatIfCourse);
                    break;
                case 4:
                    whatIfCourse = course.copy();
                    System.out.println("All hypothetical scores were cleared.");
                    System.out.println();
                    break;
                case 5:
                    findRequiredScore(scanner, whatIfCourse);
                    break;
                case 6:
                    System.out.println("Hypothetical scores were discarded. Your saved scores did not change.");
                    System.out.println();
                    return;
                default:
                    System.out.println("Please choose a number from 1 to 6.");
                    System.out.println();
            }
        }
    }

    private static void displayWhatIfScenario(Course course, Course whatIfCourse) {
        System.out.printf("What-if scenario for %s:%n", course.getName());

        List<GradeCategory> savedCategories = course.getCategories();
        List<GradeCategory> whatIfCategories = whatIfCourse.getCategories();
        for (int categoryIndex = 0; categoryIndex < whatIfCategories.size(); categoryIndex++) {
            GradeCategory category = whatIfCategories.get(categoryIndex);
            if (category.hasAssignments()) {
                System.out.printf(
                        "%s (weight %.2f%%): %.2f%%%n",
                        category.getName(),
                        category.getWeightPercent(),
                        category.getPercentage());
            } else {
                System.out.printf(
                        "%s (weight %.2f%%): not graded yet%n",
                        category.getName(),
                        category.getWeightPercent());
            }

            List<Assignment> assignments = category.getAssignments();
            for (int index = 0; index < assignments.size(); index++) {
                Assignment assignment = assignments.get(index);
                System.out.printf(
                        "  %s: %.2f / %.2f points%s%n",
                        assignment.getName(),
                        assignment.getEarnedPoints(),
                        assignment.getPossiblePoints(),
                        describeWhatIfChange(savedCategories.get(categoryIndex), index, assignment));
            }
        }

        if (!hasGradedCategory(course) || !hasGradedCategory(whatIfCourse)) {
            System.out.println();
            System.out.println("Saved grade: " + describeGrade(course));
            System.out.println("What-if grade: " + describeGrade(whatIfCourse));
            return;
        }
        double savedGrade = GradeCalculator.calculateCurrentGrade(course);
        double whatIfGrade = GradeCalculator.calculateCurrentGrade(whatIfCourse);

        System.out.println();
        System.out.printf("Saved grade: %.2f%% (%s)%n",
                savedGrade,
                course.getLetterGrade(savedGrade));
        System.out.printf("What-if grade: %.2f%% (%s), change %+.2f%%%n",
                whatIfGrade,
                course.getLetterGrade(whatIfGrade),
                whatIfGrade - savedGrade);
    }

    private static String describeWhatIfChange(
            GradeCategory savedCategory,
            int index,
            Assignment assignment) {
        if (index >= savedCategory.getAssignments().size()) {
            return " [what-if: new assignment]";
        }

        Assignment savedAssignment = savedCategory.getAssignments().get(index);
        if (savedAssignment.equals(assignment)) {
            return "";
        }
        return String.format(
                " [what-if: saved score is %.2f / %.2f]",
                savedAssignment.getEarnedPoints(),
                savedAssignment.getPossiblePoints());
    }

    private static void changeWhatIfScore(Scanner scanner, Course whatIfCourse) {
        if (!hasGradedCategory(whatIfCourse)) {
            System.out.println("No assignments to change. Add a hypothetical assignment first.");
            return;
        }
        GradeCategory category = readCategoryWithAssignments(scanner, whatIfCourse);
        int index = readAssignmentIndex(scanner, category.getAssignments());

        Assignment assignment = category.getAssignments().get(index);
        double earnedPoints = readNonNegativeDouble(
                scanner,
                String.format(
                        "What-if points earned (out of %.2f): ",
                        assignment.getPossiblePoints()));

        category.replaceAssignment(
                index,
                new Assignment(
                        assignment.getName(),
                        earnedPoints,
                        assignment.getPossiblePoints()));
        System.out.println();
    }

    private static void addWhatIfAssignment(Scanner scanner, Course whatIfCourse) {
        String assignmentName = readNonBlankLine(scanner, "Assignment name: ");
        GradeCategory category = readCategory(scanner, whatIfCourse.getCategories());
        double earnedPoints = readNonNegativeDouble(scanner, "What-if points earned: ");
        double possiblePoints = readPositiveDouble(scanner, "Points possible: ");

        category.addAssignment(new Assignment(assignmentName, earnedPoints, possiblePoints));
        System.out.println();
    }

    private static void undoWhatIfScore(Scanner scanner, Course course, Course whatIfCourse) {
        if (!hasGradedCategory(whatIfCourse)) {
            System.out.println("No hypothetical scores to undo.");
            return;
        }
        GradeCategory category = readCategoryWithAssignments(scanner, whatIfCourse);
        int index = readAssignmentIndex(scanner, category.getAssignments());

        int categoryIndex = whatIfCourse.getCategories().indexOf(category);
        List<Assignment> savedAssignments =
                course.getCategories().get(categoryIndex).getAssignments();

        if (index >= savedAssignments.size()) {
            category.removeAssignment(index);
            System.out.println("Hypothetical assignment removed.");
        } else if (savedAssignments.get(index).equals(category.getAssignments().get(index))) {
            System.out.println("That assignment already has its saved score.");
        } else {
            category.replaceAssignment(index, savedAssignments.get(index));
            System.out.println("Saved score restored.");
        }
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
            if (!hasGradedCategory(course)) {
                System.out.printf("%d) %s: not graded yet%n", index + 1, course.getName());
                continue;
            }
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

    private static void editAssignmentScores(Scanner scanner, Course course, List<Course> courses) {
        if (!hasGradedCategory(course)) {
            System.out.println("This course has no assignments to edit.");
            return;
        }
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
            saveCourses(courses);
            System.out.println();

            editAnotherAssignment = readYesOrNo(
                    scanner,
                    "Edit another assignment? (y/n): ");
            System.out.println();
        } while (editAnotherAssignment);

        displayCurrentGrade(course);
        System.out.println();
    }

    private static GradeCategory readCategoryWithAssignments(Scanner scanner, Course course) {
        while (true) {
            GradeCategory category = readCategory(scanner, course.getCategories());
            if (category.hasAssignments()) {
                return category;
            }
            System.out.println("That category has no assignments to edit. Choose another.");
            System.out.println();
        }
    }

    /**
     * Lists the assignments and returns the zero-based index of the one the user chooses.
     */
    private static int readAssignmentIndex(Scanner scanner, List<Assignment> assignments) {
        for (int index = 0; index < assignments.size(); index++) {
            Assignment assignment = assignments.get(index);
            System.out.printf(
                    "%d) %s: %.2f / %.2f points%n",
                    index + 1,
                    assignment.getName(),
                    assignment.getEarnedPoints(),
                    assignment.getPossiblePoints());
        }

        while (true) {
            int selection = readInteger(scanner, "Choose an assignment number: ");
            if (selection >= 1 && selection <= assignments.size()) {
                return selection - 1;
            }
            System.out.printf("Choose a number from 1 to %d.%n", assignments.size());
        }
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
        if (!hasGradedCategory(course)) {
            System.out.println("Course: " + course.getName() + " — not graded yet.");
            return;
        }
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

    private static boolean hasGradedCategory(Course course) {
        return course.getCategories().stream().anyMatch(GradeCategory::hasAssignments);
    }

    private static String describeGrade(Course course) {
        if (!hasGradedCategory(course)) {
            return "not graded yet";
        }
        double grade = GradeCalculator.calculateCurrentGrade(course);
        return String.format("%.2f%% (%s)", grade, course.getLetterGrade(grade));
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
