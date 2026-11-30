package studentcompanion.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

import studentcompanion.model.Assignment;
import studentcompanion.model.Course;
import studentcompanion.model.GradeCategory;
import studentcompanion.model.GradingScale;

/** Saves this computer user's courses without any external libraries. */
public final class StudentDataStore {
    private final Path file;

    public StudentDataStore(Path file) {
        this.file = Objects.requireNonNull(file).toAbsolutePath().normalize();
    }

    public static StudentDataStore forCurrentUser() {
        String override = System.getProperty("gradepilot.dataFile");
        return new StudentDataStore(override == null
                ? Path.of(System.getProperty("user.home"), ".gradepilot", "student-data.xml")
                : Path.of(override));
    }

    public Path getFile() {
        return file;
    }

    /** Missing files mean a first run. Invalid or unreadable files are errors. */
    public List<Course> load() throws IOException {
        Properties data = new Properties();
        try (InputStream input = Files.newInputStream(file)) {
            data.loadFromXML(input);
        } catch (NoSuchFileException exception) {
            return new ArrayList<>();
        }
        try {
            if (!"1".equals(required(data, "format.version"))) {
                throw new IllegalArgumentException("Unsupported save-file version.");
            }
            List<Course> courses = new ArrayList<>();
            int courseCount = count(data, "courses");
            for (int c = 0; c < courseCount; c++) {
                String prefix = "course." + c + ".";
                GradingScale scale = new GradingScale();
                int thresholdCount = count(data, prefix + "thresholds");
                for (int t = 0; t < thresholdCount; t++) {
                    String key = prefix + "threshold." + t + ".";
                    scale.addThreshold(number(data, key + "minimum"), required(data, key + "letter"));
                }
                Course course = new Course(required(data, prefix + "name"), scale);
                int categoryCount = count(data, prefix + "categories");
                for (int g = 0; g < categoryCount; g++) {
                    String key = prefix + "category." + g + ".";
                    GradeCategory category = new GradeCategory(
                            required(data, key + "name"), number(data, key + "weight"));
                    int assignmentCount = count(data, key + "assignments");
                    for (int a = 0; a < assignmentCount; a++) {
                        String assignmentKey = key + "assignment." + a + ".";
                        category.addAssignment(new Assignment(
                                required(data, assignmentKey + "name"),
                                number(data, assignmentKey + "earned"),
                                number(data, assignmentKey + "possible")));
                    }
                    course.addCategory(category);
                }
                courses.add(course);
            }
            return courses;
        } catch (IllegalArgumentException exception) {
            throw new IOException("Invalid GradePilot save file: " + exception.getMessage(), exception);
        }
    }

    /** Write a complete temporary file before replacing the previous save. */
    public void save(List<Course> courses) throws IOException {
        Objects.requireNonNull(courses);
        Properties data = new Properties();
        data.setProperty("format.version", "1");
        put(data, "courses", courses.size());
        for (int c = 0; c < courses.size(); c++) {
            Course course = courses.get(c);
            String prefix = "course." + c + ".";
            put(data, prefix + "name", course.getName());
            Map<Double, String> thresholds = course.getGradingScale().getThresholds();
            put(data, prefix + "thresholds", thresholds.size());
            int t = 0;
            for (Map.Entry<Double, String> threshold : thresholds.entrySet()) {
                String key = prefix + "threshold." + t++ + ".";
                put(data, key + "minimum", threshold.getKey());
                put(data, key + "letter", threshold.getValue());
            }
            put(data, prefix + "categories", course.getCategories().size());
            for (int g = 0; g < course.getCategories().size(); g++) {
                GradeCategory category = course.getCategories().get(g);
                String key = prefix + "category." + g + ".";
                put(data, key + "name", category.getName());
                put(data, key + "weight", category.getWeightPercent());
                put(data, key + "assignments", category.getAssignments().size());
                for (int a = 0; a < category.getAssignments().size(); a++) {
                    Assignment assignment = category.getAssignments().get(a);
                    String assignmentKey = key + "assignment." + a + ".";
                    put(data, assignmentKey + "name", assignment.getName());
                    put(data, assignmentKey + "earned", assignment.getEarnedPoints());
                    put(data, assignmentKey + "possible", assignment.getPossiblePoints());
                }
            }
        }
        Files.createDirectories(file.getParent());
        Path temporary = Files.createTempFile(file.getParent(), "gradepilot-", ".tmp");
        try {
            try (OutputStream output = Files.newOutputStream(temporary)) {
                data.storeToXML(output, "GradePilot student data", "UTF-8");
            }
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    /**
     * Deletes the selected course from the saved file and the supplied list.
     * The list is updated only after the replacement save succeeds.
     *
     * @return true when the course was found and deleted, otherwise false
     */
    public boolean deleteCourse(List<Course> courses, Course course) throws IOException {
        Objects.requireNonNull(courses, "Courses cannot be null.");
        Objects.requireNonNull(course, "Course cannot be null.");

        int courseIndex = courses.indexOf(course);
        if (courseIndex < 0) {
            return false;
        }

        List<Course> updatedCourses = new ArrayList<>(courses);
        updatedCourses.remove(courseIndex);
        save(updatedCourses);
        courses.remove(courseIndex);
        return true;
    }

    private static void put(Properties data, String key, Object value) {
        data.setProperty(key, String.valueOf(value));
    }

    private static String required(Properties data, String key) {
        String value = data.getProperty(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing " + key + ".");
        }
        return value;
    }

    private static double number(Properties data, String key) {
        return Double.parseDouble(required(data, key));
    }

    private static int count(Properties data, String key) {
        int value = Integer.parseInt(required(data, key));
        if (value < 0 || value > 100_000) {
            throw new IllegalArgumentException("Invalid count for " + key + ".");
        }
        return value;
    }
}
