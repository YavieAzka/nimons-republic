.PHONY: build run test clean all

# JavaFX version
JFX_VERSION=21.0.11
# https://gluonhq.com/products/javafx/
JAVAFX_SDK_URL=https://download2.gluonhq.com/openjfx/21.0.11/openjfx-21.0.11_linux-x64_bin-sdk.zip
JAR_NAME=if2010-oop2526-tubes2-1.0-SNAPSHOT.jar

# Download JavaFX SDK if needed
javafx-sdk:
	@if [ ! -d "javafx-sdk-$(JFX_VERSION)" ]; then \
		curl -L $(JAVAFX_SDK_URL) -o javafx-sdk.zip && \
		unzip -o javafx-sdk.zip && \
		rm javafx-sdk.zip; \
	fi
# Build with JavaFX
build: javafx-sdk
	export PATH_TO_FX="$(PWD)/javafx-sdk-$(JFX_VERSION)/lib" && \
	mvn clean package -DskipTests

# Run tests with JavaFX
test: javafx-sdk
	export PATH_TO_FX="$(PWD)/javafx-sdk-$(JFX_VERSION)/lib" && \
	mvn test -Dtestfx.robot=glass -Dglass.platform=Monocle -Dmonocle.platform=Headless -Dprism.order=sw

# Run the application
run: javafx-sdk
	export PATH_TO_FX="$(PWD)/javafx-sdk-$(JFX_VERSION)/lib" && \
	java --module-path "$$PATH_TO_FX" --add-modules javafx.controls,javafx.fxml -jar target/$(JAR_NAME)

# Clean the build artifacts
clean:
	mvn clean
	rm -rf javafx-sdk-$(JFX_VERSION)

# Build and run
all: build run