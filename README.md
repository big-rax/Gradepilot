# GradePilot

GradePilot is a student grade-planning application. The project keeps the existing console launcher and adds a JavaFX desktop interface for course management.

## Features

- View saved courses and current grades.
- Add courses with grade categories, weights, and assignments.
- Add, edit, and remove assignment scores.
- Try a what-if assignment score or calculate the score needed for a target grade.
- Delete a course after confirmation. The course and its assignments are removed from the local save file immediately.
- Save course data locally in `~/.gradepilot/student-data.xml` (on Windows, under the user's home folder).

## Requirements

- JDK 17 or later.
- Maven 3.8 or later, or Eclipse with Maven Integration (m2e).
- Internet access the first time Maven downloads the JavaFX dependencies.

## Run the JavaFX application

From the project root, run:

```text
mvn clean javafx:run
```

In Eclipse, use **File → Import → Existing Maven Projects**, select this project folder, finish the import, then run the Maven goal `clean javafx:run`.

## Run the console application

The original console interface remains available from `studentcompanion.Calculator`. It uses the same course models and local data file as the JavaFX interface.
