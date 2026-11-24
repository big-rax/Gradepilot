package studentcompanion.ui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.IntFunction;

import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import studentcompanion.model.Assignment;
import studentcompanion.model.Course;
import studentcompanion.model.GradeCategory;
import studentcompanion.service.GradeCalculator;
import studentcompanion.service.StudentDataStore;

/** JavaFX dashboard for viewing and managing saved GradePilot courses. */
public final class GradePilotApp extends Application {

    private static final double WEIGHT_TOLERANCE = 0.000001;

    private final StudentDataStore dataStore = StudentDataStore.forCurrentUser();
    private final ObservableList<Course> courses = FXCollections.observableArrayList();
    private final ListView<Course> courseList = new ListView<>(courses);
    private final BorderPane root = new BorderPane();
    private final Label statusLabel = new Label("Your course data is saved on this device.");

    private Stage owner;

    // What-if mode works on a copy of the selected course so nothing reaches the save file.
    private Course whatIfSavedCourse;
    private Course whatIfCourse;

    @Override
    public void start(Stage stage) {
        owner = stage;
        try {
            courses.setAll(dataStore.load());
        } catch (IOException exception) {
            showError("Could not load GradePilot data", exception.getMessage());
            stage.close();
            return;
        }

        courseList.setCellFactory(list -> new CourseListCell());
        courseList.getSelectionModel().selectedItemProperty().addListener(
                (observable, previousCourse, selectedCourse) -> showCourseDetails(selectedCourse));

        root.getStyleClass().add("app-root");
        root.setTop(createHeader());
        root.setLeft(createSidebar());
        root.setBottom(createStatusBar());
        root.setCenter(createEmptyState());

        Scene scene = new Scene(root, 1120, 740);
        var stylesheet = getClass().getResource("/studentcompanion/ui/gradepilot.css");
        if (stylesheet != null) {
            scene.getStylesheets().add(stylesheet.toExternalForm());
        }

        stage.setTitle("GradePilot");
        stage.setMinWidth(850);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.show();

        if (!courses.isEmpty()) {
            courseList.getSelectionModel().selectFirst();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }

    private Node createHeader() {
        Label brand = new Label("GradePilot");
        brand.getStyleClass().add("brand-title");

        Label tagline = new Label("A clearer view of your courses and grades");
        tagline.getStyleClass().add("muted-text");

        VBox brandBlock = new VBox(3, brand, tagline);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addCourseButton = new Button("+  Add course");
        addCourseButton.getStyleClass().add("primary-button");
        addCourseButton.setOnAction(event -> addCourse());

        HBox header = new HBox(18, brandBlock, spacer, addCourseButton);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(18, 26, 18, 26));
        header.getStyleClass().add("topbar");
        return header;
    }

    private Node createSidebar() {
        Label heading = new Label("YOUR COURSES");
        heading.getStyleClass().add("section-kicker");

        courseList.setPrefWidth(292);
        courseList.setMinWidth(250);
        courseList.getStyleClass().add("course-list");
        VBox.setVgrow(courseList, Priority.ALWAYS);

        Label location = new Label("Saved locally on this device");
        location.getStyleClass().add("muted-text");

        VBox sidebar = new VBox(12, heading, courseList, location);
        sidebar.setPadding(new Insets(22, 16, 20, 20));
        sidebar.setPrefWidth(310);
        sidebar.getStyleClass().add("sidebar");
        return sidebar;
    }

    private Node createStatusBar() {
        statusLabel.getStyleClass().add("status-text");
        HBox bar = new HBox(statusLabel);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(10, 24, 12, 24));
        bar.getStyleClass().add("status-bar");
        return bar;
    }

    private Node createEmptyState() {
        Label title = new Label(courses.isEmpty() ? "Start with your first course" : "Choose a course");
        title.getStyleClass().add("empty-title");

        Label message = new Label(courses.isEmpty()
                ? "Add a course to keep its categories, assignments, and grades together."
                : "Select a course from the list to see its grades and assignments.");
        message.getStyleClass().add("muted-text");
        message.setWrapText(true);
        message.setMaxWidth(420);
        message.setAlignment(Pos.CENTER);

        VBox content = new VBox(12, title, message);
        content.setAlignment(Pos.CENTER);
        content.getStyleClass().add("empty-state");
        if (courses.isEmpty()) {
            Button addCourse = new Button("Add your first course");
            addCourse.getStyleClass().add("primary-button");
            addCourse.setOnAction(event -> addCourse());
            content.getChildren().add(addCourse);
        }

        BorderPane.setMargin(content, new Insets(24));
        return content;
    }

    private void showCourseDetails(Course course) {
        if (course != null && course == whatIfSavedCourse) {
            showWhatIfDetails(whatIfSavedCourse, whatIfCourse);
            return;
        }
        discardWhatIf();

        if (course == null) {
            root.setCenter(createEmptyState());
            return;
        }

        VBox page = new VBox(18);
        page.setPadding(new Insets(28, 34, 30, 34));
        page.getStyleClass().add("details-page");

        Label name = new Label(course.getName());
        name.getStyleClass().add("page-title");
        Label currentGrade = new Label(gradeSummary(course));
        currentGrade.getStyleClass().add("grade-badge");

        VBox headingBlock = new VBox(8, name, new Label("Current course performance"));
        headingBlock.getChildren().get(1).getStyleClass().add("muted-text");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox heading = new HBox(16, headingBlock, spacer, currentGrade);
        heading.setAlignment(Pos.CENTER_LEFT);

        Button addAssignment = new Button("Add assignment");
        addAssignment.getStyleClass().add("primary-button");
        addAssignment.setOnAction(event -> addAssignment(course));

        Button whatIf = new Button("What-if scores");
        whatIf.getStyleClass().add("secondary-button");
        whatIf.setOnAction(event -> startWhatIf(course));

        Button neededScore = new Button("Needed score");
        neededScore.getStyleClass().add("secondary-button");
        neededScore.setOnAction(event -> showNeededScore(course));

        Button deleteCourse = new Button("Delete course");
        deleteCourse.getStyleClass().add("danger-button");
        deleteCourse.setOnAction(event -> deleteCourse(course));

        HBox actions = new HBox(10, addAssignment, whatIf, neededScore, deleteCourse);
        actions.setAlignment(Pos.CENTER_LEFT);
        actions.setPadding(new Insets(4, 0, 4, 0));

        VBox categorySection = new VBox(12);
        Label categoriesHeading = new Label("Grade categories");
        categoriesHeading.getStyleClass().add("section-title");
        categorySection.getChildren().add(categoriesHeading);

        for (int categoryIndex = 0; categoryIndex < course.getCategories().size(); categoryIndex++) {
            int index = categoryIndex;
            GradeCategory category = course.getCategories().get(categoryIndex);
            categorySection.getChildren().add(createCategoryCard(category, assignmentIndex ->
                    createAssignmentRow(course, index, assignmentIndex,
                            category.getAssignments().get(assignmentIndex))));
        }
        if (course.getCategories().isEmpty()) {
            Label noCategories = new Label("This course has no categories yet.");
            noCategories.getStyleClass().add("muted-text");
            categorySection.getChildren().add(noCategories);
        }

        page.getChildren().addAll(heading, actions, categorySection);
        showPage(page);
    }

    private void showPage(VBox page) {
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("details-scroll");
        root.setCenter(scroll);
    }

    /**
     * Shows the course like Canvas's What-If Scores: every change updates the projected grade,
     * and the saved course is left untouched.
     */
    private void showWhatIfDetails(Course savedCourse, Course whatIf) {
        VBox page = new VBox(18);
        page.setPadding(new Insets(28, 34, 30, 34));
        page.getStyleClass().add("details-page");

        Label name = new Label(savedCourse.getName());
        name.getStyleClass().add("page-title");
        Label subtitle = new Label("What-if scores");
        subtitle.getStyleClass().add("muted-text");
        Label savedGrade = new Label("Saved: " + gradeSummary(savedCourse));
        savedGrade.getStyleClass().add("grade-badge");
        Label whatIfGrade = new Label(whatIfGradeSummary(savedCourse, whatIf));
        whatIfGrade.getStyleClass().add("what-if-badge");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox heading = new HBox(12, new VBox(8, name, subtitle), spacer, savedGrade, whatIfGrade);
        heading.setAlignment(Pos.CENTER_LEFT);

        Label banner = new Label("Try scores on any assignments, or add hypothetical ones. "
                + "The what-if grade updates after every change, and nothing here is saved.");
        banner.getStyleClass().add("what-if-banner");
        banner.setWrapText(true);
        banner.setMaxWidth(Double.MAX_VALUE);

        Button addAssignment = new Button("Add hypothetical assignment");
        addAssignment.getStyleClass().add("primary-button");
        addAssignment.setOnAction(event -> addWhatIfAssignment());

        Button neededScore = new Button("Needed score");
        neededScore.getStyleClass().add("secondary-button");
        neededScore.setOnAction(event -> showNeededScore(whatIfCourse));

        Button reset = new Button("Reset all");
        reset.getStyleClass().add("secondary-button");
        reset.setDisable(hasSameScores(savedCourse, whatIf));
        reset.setOnAction(event -> {
            whatIfCourse = whatIfSavedCourse.copy();
            refreshWhatIf("All what-if scores were reset to your saved scores.");
        });

        Button exit = new Button("Exit what-if");
        exit.getStyleClass().add("secondary-button");
        exit.setOnAction(event -> {
            discardWhatIf();
            showCourseDetails(courseList.getSelectionModel().getSelectedItem());
        });

        HBox actions = new HBox(10, addAssignment, neededScore, reset, exit);
        actions.setAlignment(Pos.CENTER_LEFT);
        actions.setPadding(new Insets(4, 0, 4, 0));

        VBox categorySection = new VBox(12);
        categorySection.getChildren().add(sectionHeading("Grade categories"));
        for (int categoryIndex = 0; categoryIndex < whatIf.getCategories().size(); categoryIndex++) {
            GradeCategory savedCategory = savedCourse.getCategories().get(categoryIndex);
            GradeCategory category = whatIf.getCategories().get(categoryIndex);
            categorySection.getChildren().add(createCategoryCard(category, assignmentIndex ->
                    createWhatIfAssignmentRow(savedCategory, category, assignmentIndex)));
        }

        page.getChildren().addAll(heading, banner, actions, categorySection);
        showPage(page);
    }

    private Node createCategoryCard(GradeCategory category, IntFunction<Node> createRow) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(16));
        card.getStyleClass().add("card");

        Label categoryName = new Label(category.getName());
        categoryName.getStyleClass().add("category-title");
        Label weight = new Label(String.format(Locale.US, "%.2f%% of course grade", category.getWeightPercent()));
        weight.getStyleClass().add("muted-text");

        String categoryGradeText = category.hasAssignments()
                ? String.format(Locale.US, "%.2f%%", category.getPercentage())
                : "Not graded yet";
        Label categoryGrade = new Label(categoryGradeText);
        categoryGrade.getStyleClass().add("category-grade");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox cardHeading = new HBox(12, new VBox(4, categoryName, weight), spacer, categoryGrade);
        cardHeading.setAlignment(Pos.CENTER_LEFT);
        card.getChildren().add(cardHeading);

        if (!category.hasAssignments()) {
            Label empty = new Label("No assignments in this category yet.");
            empty.getStyleClass().add("muted-text");
            card.getChildren().add(empty);
        } else {
            for (int assignmentIndex = 0;
                    assignmentIndex < category.getAssignments().size();
                    assignmentIndex++) {
                card.getChildren().add(createRow.apply(assignmentIndex));
            }
        }
        return card;
    }

    private Node createAssignmentRow(
            Course course,
            int categoryIndex,
            int assignmentIndex,
            Assignment assignment) {

        Button edit = new Button("Edit score");
        edit.getStyleClass().add("small-button");
        edit.setOnAction(event -> editAssignment(course, categoryIndex, assignmentIndex, assignment));

        Button remove = new Button("Remove");
        remove.getStyleClass().add("small-danger-button");
        remove.setOnAction(event -> removeAssignment(course, categoryIndex, assignmentIndex, assignment));

        return assignmentRow(assignment, null, edit, remove);
    }

    private Node createWhatIfAssignmentRow(
            GradeCategory savedCategory,
            GradeCategory category,
            int assignmentIndex) {

        Assignment assignment = category.getAssignments().get(assignmentIndex);
        boolean hypothetical = assignmentIndex >= savedCategory.getAssignments().size();

        String note = null;
        if (hypothetical) {
            note = "Hypothetical assignment";
        } else {
            Assignment savedAssignment = savedCategory.getAssignments().get(assignmentIndex);
            if (!savedAssignment.equals(assignment)) {
                note = String.format(
                        Locale.US,
                        "What-if score. Saved score: %.2f / %.2f",
                        savedAssignment.getEarnedPoints(),
                        savedAssignment.getPossiblePoints());
            }
        }

        Button tryScore = new Button("Try a score");
        tryScore.getStyleClass().add("small-button");
        tryScore.setOnAction(event -> changeWhatIfScore(category, assignmentIndex));

        Button undo = new Button(hypothetical ? "Remove" : "Undo");
        undo.getStyleClass().add(hypothetical ? "small-danger-button" : "small-button");
        undo.setDisable(note == null);
        undo.setOnAction(event -> undoWhatIfScore(savedCategory, category, assignmentIndex));

        return assignmentRow(assignment, note, tryScore, undo);
    }

    private static Node assignmentRow(Assignment assignment, String note, Node... controls) {
        Label assignmentName = new Label(assignment.getName());
        assignmentName.getStyleClass().add("assignment-name");
        Label points = new Label(String.format(
                Locale.US,
                "%.2f / %.2f points",
                assignment.getEarnedPoints(),
                assignment.getPossiblePoints()));
        points.getStyleClass().add("muted-text");

        VBox description = new VBox(3, assignmentName, points);
        if (note != null) {
            Label noteLabel = new Label(note);
            noteLabel.getStyleClass().add("what-if-tag");
            description.getChildren().add(noteLabel);
        }
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(10, description, spacer);
        row.getChildren().addAll(controls);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(9, 0, 0, 0));
        row.getStyleClass().add("assignment-row");
        return row;
    }

    private void addCourse() {
        Optional<Course> result = showCreateCourseDialog();
        if (result.isEmpty()) {
            return;
        }

        Course course = result.get();
        List<Course> updatedCourses = new ArrayList<>(courses);
        updatedCourses.add(course);
        try {
            dataStore.save(updatedCourses);
        } catch (IOException exception) {
            showError("Could not save the course", exception.getMessage());
            return;
        }

        courses.add(course);
        courseList.getSelectionModel().select(course);
        statusLabel.setText(course.getName() + " was saved.");
    }

    private Optional<Course> showCreateCourseDialog() {
        Dialog<Course> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle("Add a course");
        dialog.setHeaderText("Add course details, category weights, and any current assignments.");

        ObservableList<GradeCategory> categoryDrafts = FXCollections.observableArrayList();
        ObservableList<AssignmentDraft> assignmentDrafts = FXCollections.observableArrayList();

        TextField courseName = new TextField();
        courseName.setPromptText("For example, COMP 380");

        TextField categoryName = new TextField();
        categoryName.setPromptText("Homework, exams, projects...");
        TextField categoryWeight = new TextField();
        categoryWeight.setPromptText("Weight %");

        ListView<GradeCategory> categoryList = new ListView<>(categoryDrafts);
        categoryList.setPrefHeight(100);
        categoryList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(GradeCategory category, boolean empty) {
                super.updateItem(category, empty);
                setText(empty || category == null ? null : String.format(
                        Locale.US, "%s — %.2f%%", category.getName(), category.getWeightPercent()));
            }
        });

        Label weightTotal = new Label("Category weights: 0.00 / 100.00%");
        weightTotal.getStyleClass().add("muted-text");
        Label formError = new Label();
        formError.getStyleClass().add("form-error");

        Button addCategory = new Button("Add category");
        addCategory.getStyleClass().add("secondary-button");
        Button removeCategory = new Button("Remove selected");
        removeCategory.getStyleClass().add("small-button");

        ComboBox<GradeCategory> assignmentCategory = new ComboBox<>(categoryDrafts);
        configureCategoryComboBox(assignmentCategory);
        assignmentCategory.setMaxWidth(Double.MAX_VALUE);

        TextField assignmentName = new TextField();
        assignmentName.setPromptText("Assignment name");
        TextField earnedPoints = new TextField();
        earnedPoints.setPromptText("Earned points");
        TextField possiblePoints = new TextField();
        possiblePoints.setPromptText("Possible points");

        ListView<AssignmentDraft> assignmentList = new ListView<>(assignmentDrafts);
        assignmentList.setPrefHeight(115);
        assignmentList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(AssignmentDraft draft, boolean empty) {
                super.updateItem(draft, empty);
                setText(empty || draft == null ? null : String.format(
                        Locale.US,
                        "%s — %s: %.2f / %.2f",
                        draft.category().getName(),
                        draft.assignment().getName(),
                        draft.assignment().getEarnedPoints(),
                        draft.assignment().getPossiblePoints()));
            }
        });

        Button addAssignment = new Button("Add assignment");
        addAssignment.getStyleClass().add("secondary-button");
        Button removeAssignment = new Button("Remove selected");
        removeAssignment.getStyleClass().add("small-button");

        Runnable updateWeightTotal = () -> {
            double total = categoryDrafts.stream()
                    .mapToDouble(GradeCategory::getWeightPercent)
                    .sum();
            weightTotal.setText(String.format(Locale.US,
                    "Category weights: %.2f / 100.00%%", total));
            addCategory.setDisable(total >= 100.0 - WEIGHT_TOLERANCE);
        };

        addCategory.setOnAction(event -> {
            try {
                String name = categoryName.getText().trim();
                double weight = parseNumber(categoryWeight, "Category weight");
                double total = categoryDrafts.stream()
                        .mapToDouble(GradeCategory::getWeightPercent)
                        .sum();
                double remaining = 100.0 - total;

                if (name.isEmpty()) {
                    throw new IllegalArgumentException("Enter a category name.");
                }
                if (categoryDrafts.stream().anyMatch(existing ->
                        existing.getName().equalsIgnoreCase(name))) {
                    throw new IllegalArgumentException("That category name is already in this course.");
                }
                if (weight <= 0 || weight > remaining + WEIGHT_TOLERANCE) {
                    throw new IllegalArgumentException(String.format(Locale.US,
                            "Enter a positive weight no greater than the remaining %.2f%%.", remaining));
                }
                if (Math.abs(weight - remaining) <= WEIGHT_TOLERANCE) {
                    weight = remaining;
                }

                GradeCategory category = new GradeCategory(name, weight);
                categoryDrafts.add(category);
                categoryList.getSelectionModel().select(category);
                assignmentCategory.getSelectionModel().select(category);
                categoryName.clear();
                categoryWeight.clear();
                formError.setText("");
                updateWeightTotal.run();
            } catch (IllegalArgumentException exception) {
                formError.setText(exception.getMessage());
            }
        });

        removeCategory.setOnAction(event -> {
            GradeCategory selected = categoryList.getSelectionModel().getSelectedItem();
            if (selected == null) {
                formError.setText("Choose a category to remove.");
                return;
            }
            categoryDrafts.remove(selected);
            assignmentDrafts.removeIf(draft -> draft.category() == selected);
            formError.setText("");
            updateWeightTotal.run();
        });

        addAssignment.setOnAction(event -> {
            try {
                GradeCategory selectedCategory = assignmentCategory.getValue();
                if (selectedCategory == null) {
                    throw new IllegalArgumentException("Add and select a category first.");
                }
                Assignment assignment = new Assignment(
                        assignmentName.getText(),
                        parseNumber(earnedPoints, "Earned points"),
                        parseNumber(possiblePoints, "Possible points"));
                assignmentDrafts.add(new AssignmentDraft(selectedCategory, assignment));
                assignmentName.clear();
                earnedPoints.clear();
                possiblePoints.clear();
                formError.setText("");
            } catch (IllegalArgumentException exception) {
                formError.setText(exception.getMessage());
            }
        });

        removeAssignment.setOnAction(event -> {
            AssignmentDraft selected = assignmentList.getSelectionModel().getSelectedItem();
            if (selected == null) {
                formError.setText("Choose an assignment to remove.");
                return;
            }
            assignmentDrafts.remove(selected);
            formError.setText("");
        });

        VBox form = new VBox(10);
        form.setPadding(new Insets(6, 2, 2, 2));
        form.getChildren().addAll(
                fieldBlock("Course name", courseName),
                sectionHeading("Categories and weights"),
                new HBox(8, categoryName, categoryWeight, addCategory),
                categoryList,
                new HBox(10, weightTotal, removeCategory),
                sectionHeading("Current assignments (optional)"),
                assignmentCategory,
                new HBox(8, assignmentName, earnedPoints, possiblePoints, addAssignment),
                assignmentList,
                removeAssignment,
                formError);
        ScrollPane formScroll = new ScrollPane(form);
        formScroll.setFitToWidth(true);
        formScroll.setPrefViewportHeight(530);
        formScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        ButtonType createButtonType = new ButtonType("Create course", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(createButtonType, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(formScroll);
        dialog.getDialogPane().setPrefWidth(720);

        AtomicReference<Course> createdCourse = new AtomicReference<>();
        Node createButton = dialog.getDialogPane().lookupButton(createButtonType);
        createButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                String name = courseName.getText().trim();
                double total = categoryDrafts.stream()
                        .mapToDouble(GradeCategory::getWeightPercent)
                        .sum();
                if (name.isEmpty()) {
                    throw new IllegalArgumentException("Enter a course name.");
                }
                if (categoryDrafts.isEmpty()) {
                    throw new IllegalArgumentException("Add at least one grade category.");
                }
                if (Math.abs(total - 100.0) > WEIGHT_TOLERANCE) {
                    throw new IllegalArgumentException(String.format(Locale.US,
                            "Category weights must total 100%%. The current total is %.2f%%.", total));
                }

                Course course = new Course(name);
                for (GradeCategory category : categoryDrafts) {
                    course.addCategory(category);
                }
                for (AssignmentDraft draft : assignmentDrafts) {
                    int categoryIndex = categoryDrafts.indexOf(draft.category());
                    course.getCategories().get(categoryIndex).addAssignment(draft.assignment());
                }
                createdCourse.set(course);
                formError.setText("");
            } catch (IllegalArgumentException exception) {
                formError.setText(exception.getMessage());
                event.consume();
            }
        });
        dialog.setResultConverter(button -> button == createButtonType ? createdCourse.get() : null);
        return dialog.showAndWait();
    }

    private void addAssignment(Course course) {
        Optional<AssignmentDraft> result = showAssignmentDraftDialog(
                "Add an assignment", course.getCategories(), null);
        if (result.isEmpty()) {
            return;
        }

        AssignmentDraft draft = result.get();
        int categoryIndex = course.getCategories().indexOf(draft.category());
        if (categoryIndex < 0) {
            showError("Could not add the assignment", "The selected category is no longer in this course.");
            return;
        }
        updateCourse(course, updated ->
                updated.getCategories().get(categoryIndex).addAssignment(draft.assignment()),
                "Assignment saved.");
    }

    private void editAssignment(
            Course course,
            int categoryIndex,
            int assignmentIndex,
            Assignment currentAssignment) {

        Optional<Assignment> result = showAssignmentDialog(
                "Edit assignment", "Update the assignment name or score.", currentAssignment);
        if (result.isEmpty()) {
            return;
        }
        Assignment updatedAssignment = result.get();
        updateCourse(course, updated ->
                updated.getCategories().get(categoryIndex)
                        .replaceAssignment(assignmentIndex, updatedAssignment),
                "Assignment updated.");
    }

    private void removeAssignment(
            Course course,
            int categoryIndex,
            int assignmentIndex,
            Assignment assignment) {

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.initOwner(owner);
        confirmation.setTitle("Remove assignment");
        confirmation.setHeaderText("Remove “" + assignment.getName() + "”?");
        confirmation.setContentText("This removes the assignment and its score from the saved course.");
        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        updateCourse(course, updated ->
                updated.getCategories().get(categoryIndex).removeAssignment(assignmentIndex),
                "Assignment removed.");
    }

    private void deleteCourse(Course course) {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.initOwner(owner);
        confirmation.setTitle("Delete course");
        confirmation.setHeaderText("Delete “" + course.getName() + "”?");
        confirmation.setContentText(
                "The course and all of its categories, assignments, and scores will be removed from this device.");
        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        int deletedIndex = courses.indexOf(course);
        try {
            if (dataStore.deleteCourse(courses, course)) {
                statusLabel.setText(course.getName() + " was deleted and saved.");
                if (courses.isEmpty()) {
                    courseList.getSelectionModel().clearSelection();
                    root.setCenter(createEmptyState());
                } else {
                    int nextIndex = Math.min(Math.max(deletedIndex, 0), courses.size() - 1);
                    courseList.getSelectionModel().select(nextIndex);
                }
            }
        } catch (IOException exception) {
            showError("Could not save the deletion", exception.getMessage());
        }
    }

    private void updateCourse(Course original, Consumer<Course> change, String successMessage) {
        int courseIndex = courses.indexOf(original);
        if (courseIndex < 0) {
            showError("Could not update course", "The selected course is no longer in the list.");
            return;
        }

        Course updatedCourse = original.copy();
        try {
            change.accept(updatedCourse);
            List<Course> updatedCourses = new ArrayList<>(courses);
            updatedCourses.set(courseIndex, updatedCourse);
            dataStore.save(updatedCourses);
        } catch (IOException | RuntimeException exception) {
            showError("Could not save the change", exception.getMessage());
            return;
        }

        courses.set(courseIndex, updatedCourse);
        courseList.getSelectionModel().select(updatedCourse);
        statusLabel.setText(successMessage);
    }

    private void startWhatIf(Course course) {
        whatIfSavedCourse = course;
        whatIfCourse = course.copy();
        statusLabel.setText("What-if mode: try any scores. Nothing is saved until you exit.");
        showCourseDetails(course);
    }

    private void discardWhatIf() {
        if (whatIfSavedCourse == null) {
            return;
        }
        whatIfSavedCourse = null;
        whatIfCourse = null;
        statusLabel.setText("What-if scores were discarded. Your saved scores did not change.");
    }

    /** Redraws the what-if page without losing the user's scroll position. */
    private void refreshWhatIf(String message) {
        double scrollPosition = root.getCenter() instanceof ScrollPane pane ? pane.getVvalue() : 0;
        showWhatIfDetails(whatIfSavedCourse, whatIfCourse);
        if (root.getCenter() instanceof ScrollPane pane) {
            pane.setVvalue(scrollPosition);
        }
        statusLabel.setText(message);
    }

    private void addWhatIfAssignment() {
        Optional<AssignmentDraft> result = showAssignmentDraftDialog(
                "Add a hypothetical assignment", whatIfCourse.getCategories(), null);
        if (result.isEmpty()) {
            return;
        }

        AssignmentDraft draft = result.get();
        draft.category().addAssignment(draft.assignment());
        refreshWhatIf(draft.assignment().getName() + " was added to the what-if grade.");
    }

    private void changeWhatIfScore(GradeCategory category, int assignmentIndex) {
        Optional<Assignment> result = showAssignmentDialog(
                "Try a what-if score",
                "Enter a score to try. Your saved score will not change.",
                category.getAssignments().get(assignmentIndex));
        if (result.isEmpty()) {
            return;
        }

        category.replaceAssignment(assignmentIndex, result.get());
        refreshWhatIf("What-if grade updated.");
    }

    private void undoWhatIfScore(GradeCategory savedCategory, GradeCategory category, int assignmentIndex) {
        if (assignmentIndex >= savedCategory.getAssignments().size()) {
            category.removeAssignment(assignmentIndex);
            refreshWhatIf("Hypothetical assignment removed.");
        } else {
            category.replaceAssignment(assignmentIndex, savedCategory.getAssignments().get(assignmentIndex));
            refreshWhatIf("Saved score restored.");
        }
    }

    private void showNeededScore(Course course) {
        Optional<RequiredScoreInput> result = showRequiredScoreDialog(course.getCategories());
        if (result.isEmpty()) {
            return;
        }

        RequiredScoreInput input = result.get();
        GradeCategory category = course.getCategories().get(input.categoryIndex());
        try {
            double neededPoints = GradeCalculator.calculateRequiredEarnedPoints(
                    course, category, input.possiblePoints(), input.targetGrade());
            String message;
            if (neededPoints <= 0) {
                message = String.format(Locale.US,
                        "Your current scores already meet the %.2f%% target.", input.targetGrade());
            } else if (neededPoints > input.possiblePoints() + WEIGHT_TOLERANCE) {
                message = String.format(Locale.US,
                        "You would need %.2f / %.2f points, so the %.2f%% target is out of reach "
                                + "on this assignment without extra credit.",
                        neededPoints, input.possiblePoints(), input.targetGrade());
            } else {
                message = String.format(Locale.US,
                        "You need at least %.2f / %.2f points to reach %.2f%% (%s).",
                        neededPoints,
                        input.possiblePoints(),
                        input.targetGrade(),
                        course.getLetterGrade(input.targetGrade()));
            }

            Alert resultAlert = new Alert(Alert.AlertType.INFORMATION);
            resultAlert.initOwner(owner);
            resultAlert.setTitle("Needed score");
            resultAlert.setHeaderText("Score needed in " + category.getName());
            resultAlert.setContentText(message);
            resultAlert.showAndWait();
        } catch (IllegalArgumentException | IllegalStateException exception) {
            showError("Could not calculate the needed score", exception.getMessage());
        }
    }

    private Optional<AssignmentDraft> showAssignmentDraftDialog(
            String title,
            List<GradeCategory> categories,
            Assignment initialAssignment) {

        if (categories.isEmpty()) {
            showError("No grade categories", "Add a category before entering an assignment.");
            return Optional.empty();
        }

        Dialog<AssignmentDraft> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle(title);
        dialog.setHeaderText("Enter the category and score for this assignment.");

        ComboBox<GradeCategory> categoryBox = new ComboBox<>(
                FXCollections.observableArrayList(categories));
        configureCategoryComboBox(categoryBox);
        categoryBox.getSelectionModel().selectFirst();

        TextField name = new TextField(initialAssignment == null ? "" : initialAssignment.getName());
        name.setPromptText("Assignment name");
        TextField earned = new TextField(initialAssignment == null
                ? "" : Double.toString(initialAssignment.getEarnedPoints()));
        earned.setPromptText("Earned points");
        TextField possible = new TextField(initialAssignment == null
                ? "" : Double.toString(initialAssignment.getPossiblePoints()));
        possible.setPromptText("Possible points");
        Label error = new Label();
        error.getStyleClass().add("form-error");

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.add(new Label("Category"), 0, 0);
        form.add(categoryBox, 1, 0);
        form.add(new Label("Assignment"), 0, 1);
        form.add(name, 1, 1);
        form.add(new Label("Earned points"), 0, 2);
        form.add(earned, 1, 2);
        form.add(new Label("Possible points"), 0, 3);
        form.add(possible, 1, 3);
        form.add(error, 0, 4, 2, 1);
        categoryBox.setMaxWidth(Double.MAX_VALUE);
        name.setMaxWidth(Double.MAX_VALUE);
        earned.setMaxWidth(Double.MAX_VALUE);
        possible.setMaxWidth(Double.MAX_VALUE);

        ButtonType saveType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(form);

        AtomicReference<AssignmentDraft> draft = new AtomicReference<>();
        Node saveButton = dialog.getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                GradeCategory category = categoryBox.getValue();
                if (category == null) {
                    throw new IllegalArgumentException("Choose a category.");
                }
                Assignment assignment = new Assignment(
                        name.getText(),
                        parseNumber(earned, "Earned points"),
                        parseNumber(possible, "Possible points"));
                draft.set(new AssignmentDraft(category, assignment));
                error.setText("");
            } catch (IllegalArgumentException exception) {
                error.setText(exception.getMessage());
                event.consume();
            }
        });
        dialog.setResultConverter(button -> button == saveType ? draft.get() : null);
        return dialog.showAndWait();
    }

    private Optional<Assignment> showAssignmentDialog(
            String title,
            String header,
            Assignment initialAssignment) {

        Dialog<Assignment> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle(title);
        dialog.setHeaderText(header);

        TextField name = new TextField(initialAssignment.getName());
        TextField earned = new TextField(Double.toString(initialAssignment.getEarnedPoints()));
        TextField possible = new TextField(Double.toString(initialAssignment.getPossiblePoints()));
        Label error = new Label();
        error.getStyleClass().add("form-error");

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.add(new Label("Assignment"), 0, 0);
        form.add(name, 1, 0);
        form.add(new Label("Earned points"), 0, 1);
        form.add(earned, 1, 1);
        form.add(new Label("Possible points"), 0, 2);
        form.add(possible, 1, 2);
        form.add(error, 0, 3, 2, 1);

        ButtonType saveType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(form);

        AtomicReference<Assignment> updated = new AtomicReference<>();
        Node saveButton = dialog.getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                updated.set(new Assignment(
                        name.getText(),
                        parseNumber(earned, "Earned points"),
                        parseNumber(possible, "Possible points")));
                error.setText("");
            } catch (IllegalArgumentException exception) {
                error.setText(exception.getMessage());
                event.consume();
            }
        });
        dialog.setResultConverter(button -> button == saveType ? updated.get() : null);
        return dialog.showAndWait();
    }

    private Optional<RequiredScoreInput> showRequiredScoreDialog(List<GradeCategory> categories) {
        if (categories.isEmpty()) {
            showError("No grade categories", "Add a category before calculating a needed score.");
            return Optional.empty();
        }

        Dialog<RequiredScoreInput> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle("Find a needed score");
        dialog.setHeaderText("Choose a category and enter the future assignment and target grade.");

        ComboBox<GradeCategory> categoryBox = new ComboBox<>(
                FXCollections.observableArrayList(categories));
        configureCategoryComboBox(categoryBox);
        categoryBox.getSelectionModel().selectFirst();
        TextField possible = new TextField();
        possible.setPromptText("Possible points");
        TextField target = new TextField();
        target.setPromptText("Target grade %");
        Label error = new Label();
        error.getStyleClass().add("form-error");

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.add(new Label("Category"), 0, 0);
        form.add(categoryBox, 1, 0);
        form.add(new Label("Assignment possible points"), 0, 1);
        form.add(possible, 1, 1);
        form.add(new Label("Target course grade (%)"), 0, 2);
        form.add(target, 1, 2);
        form.add(error, 0, 3, 2, 1);
        categoryBox.setMaxWidth(Double.MAX_VALUE);

        ButtonType calculateType = new ButtonType("Calculate", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(calculateType, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(form);

        AtomicReference<RequiredScoreInput> input = new AtomicReference<>();
        Node calculateButton = dialog.getDialogPane().lookupButton(calculateType);
        calculateButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                GradeCategory category = categoryBox.getValue();
                if (category == null) {
                    throw new IllegalArgumentException("Choose a category.");
                }
                double possiblePoints = parseNumber(possible, "Possible points");
                double targetGrade = parseNumber(target, "Target grade");
                if (possiblePoints <= 0) {
                    throw new IllegalArgumentException("Possible points must be greater than zero.");
                }
                if (targetGrade < 0 || targetGrade > 100) {
                    throw new IllegalArgumentException("Target grade must be between 0 and 100.");
                }
                input.set(new RequiredScoreInput(
                        categories.indexOf(category), possiblePoints, targetGrade));
                error.setText("");
            } catch (IllegalArgumentException exception) {
                error.setText(exception.getMessage());
                event.consume();
            }
        });
        dialog.setResultConverter(button -> button == calculateType ? input.get() : null);
        return dialog.showAndWait();
    }

    private void configureCategoryComboBox(ComboBox<GradeCategory> comboBox) {
        StringConverter<GradeCategory> converter = new StringConverter<>() {
            @Override
            public String toString(GradeCategory category) {
                return category == null ? "" : category.getName();
            }

            @Override
            public GradeCategory fromString(String value) {
                return null;
            }
        };
        comboBox.setConverter(converter);
        comboBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(GradeCategory category, boolean empty) {
                super.updateItem(category, empty);
                setText(empty || category == null ? null : converter.toString(category));
            }
        });
        comboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(GradeCategory category, boolean empty) {
                super.updateItem(category, empty);
                setText(empty || category == null ? null : converter.toString(category));
            }
        });
    }

    private static VBox fieldBlock(String title, Node field) {
        Label label = new Label(title);
        label.getStyleClass().add("field-label");
        VBox block = new VBox(5, label, field);
        return block;
    }

    private static Label sectionHeading(String title) {
        Label label = new Label(title);
        label.getStyleClass().add("section-title");
        return label;
    }

    private static double parseNumber(TextField field, String fieldName) {
        try {
            double value = Double.parseDouble(field.getText().trim());
            if (!Double.isFinite(value)) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(fieldName + " must be a valid number.");
        }
    }

    private static boolean hasGradedAssignments(Course course) {
        return course.getCategories().stream().anyMatch(GradeCategory::hasAssignments);
    }

    private static String gradeSummary(Course course) {
        if (!hasGradedAssignments(course)) {
            return "Not graded yet";
        }
        double grade = GradeCalculator.calculateCurrentGrade(course);
        return String.format(Locale.US, "%.2f%% (%s)", grade, course.getLetterGrade(grade));
    }

    private static String whatIfGradeSummary(Course savedCourse, Course whatIf) {
        if (!hasGradedAssignments(whatIf)) {
            return "What-if: Not graded yet";
        }
        String summary = "What-if: " + gradeSummary(whatIf);
        if (!hasGradedAssignments(savedCourse)) {
            return summary;
        }
        double change = GradeCalculator.calculateCurrentGrade(whatIf)
                - GradeCalculator.calculateCurrentGrade(savedCourse);
        return summary + String.format(Locale.US, ", %+.2f%%", change);
    }

    private static boolean hasSameScores(Course savedCourse, Course whatIf) {
        for (int index = 0; index < savedCourse.getCategories().size(); index++) {
            if (!savedCourse.getCategories().get(index).getAssignments()
                    .equals(whatIf.getCategories().get(index).getAssignments())) {
                return false;
            }
        }
        return true;
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message == null || message.isBlank() ? "Please try again." : message);
        alert.showAndWait();
    }

    private final class CourseListCell extends ListCell<Course> {
        @Override
        protected void updateItem(Course course, boolean empty) {
            super.updateItem(course, empty);
            if (empty || course == null) {
                setText(null);
                setGraphic(null);
                return;
            }

            Label name = new Label(course.getName());
            name.getStyleClass().add("course-cell-name");
            Label grade = new Label(gradeSummary(course));
            grade.getStyleClass().add("course-cell-grade");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            HBox row = new HBox(8, name, spacer, grade);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(8, 7, 8, 7));
            setText(null);
            setGraphic(row);
        }
    }

    private record AssignmentDraft(GradeCategory category, Assignment assignment) { }

    private record RequiredScoreInput(int categoryIndex, double possiblePoints, double targetGrade) { }
}
