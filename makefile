# Makefile for Banana Republic (JavaFX)
# Works on both Windows and Linux (assuming mvn is in PATH)

MAIN_CLASS = bananarep.GuiTestLauncher
JAR_NAME = if2010-oop2526-tubes2-1.0-SNAPSHOT.jar

.PHONY: all build run run-jar clean test

all: build run

# Build the project using Maven
build:
	mvn clean package -DskipTests

# Run the project using javafx-maven-plugin (Recommended)
run:
	mvn javafx:run

# Run the project using exec:java (Alternative)
exec:
	mvn compile exec:java -Dexec.mainClass="$(MAIN_CLASS)"

# Run the packaged JAR
# Note: This might require JavaFX modules to be in the classpath or a fat jar
run-jar:
	java -jar target/$(JAR_NAME)

# Run unit tests
test:
	mvn test

# Clean build artifacts
clean:
	mvn clean
