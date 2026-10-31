package studentcompanion.ui;

// Commented out until JavaFX is added to the project: these imports stop the
// program from compiling without it. Uncomment everything below to restore.

// import javafx.application.Application;
// import javafx.geometry.Insets;
// import javafx.scene.Scene;
// import javafx.scene.control.Button;
// import javafx.scene.control.Label;
// import javafx.scene.layout.VBox;
// import javafx.stage.Stage;
//
// import studentcompanion.model.Assignment;
// import studentcompanion.model.Course;
// import studentcompanion.model.GradeCategory;
// import studentcompanion.service.GradeCalculator;
//
// /**
//  * First JavaFX vertical slice for GradePilot.
//  *
//  * This class intentionally uses the existing calculation layer instead of
//  * placing grade formulas inside the user-interface code. The sample data is
//  * temporary; the next increment can replace it with TextField input.
//  */
// public final class GradePilotApp extends Application {
//
//     private final Label resultLabel = new Label();
//
//     @Override
//     public void start(Stage stage) {
//         resultLabel.setText(calculateDemoGrade());
//
//         Button calculateButton = new Button("Calculate Grade");
//         calculateButton.setOnAction(event ->
//                 resultLabel.setText(calculateDemoGrade()));
//
//         VBox root = new VBox(
//                 12,
//                 new Label("GradePilot"),
//                 resultLabel,
//                 calculateButton
//         );
//         root.setPadding(new Insets(20));
//
//         stage.setTitle("GradePilot");
//         stage.setScene(new Scene(root, 360, 220));
//         stage.show();
//     }
//
//     /**
//      * Temporary demonstration data matching the current calculator checks.
//      */
//     private String calculateDemoGrade() {
//         Course course = new Course("Demo Course");
//
//         GradeCategory assignments =
//                 new GradeCategory("Assignments", 40);
//         assignments.addAssignment(
//                 new Assignment("Assignment 1", 90, 100));
//
//         GradeCategory exams =
//                 new GradeCategory("Exams", 60);
//         exams.addAssignment(
//                 new Assignment("Midterm", 80, 100));
//
//         course.addCategory(assignments);
//         course.addCategory(exams);
//
//         double grade = GradeCalculator.calculateCurrentGrade(course);
//
//         return String.format(
//                 "Current grade: %.2f%% (%s)",
//                 grade,
//                 course.getLetterGrade(grade)
//         );
//     }
//
//     public static void main(String[] args) {
//         launch(args);
//     }
// }
