#!/bin/bash

# Set JAVA_HOME to JDK 24 (update as needed if your path is different)
export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-23.jdk/Contents/Home
export PATH=$JAVA_HOME/bin:$PATH

# Optional: JavaFX SDK lib path (not needed for mvn javafx:run because plugin downloads JavaFX)
# JAVA_FX_LIB=/Users/shafi/Downloads/javafx-sdk-23.0.1/lib

# Project root
PROJECT_ROOT="/Users/shafi/Documents/visual_project/WeatherApp"

# Navigate to project directory
cd "$PROJECT_ROOT" || exit 1

# Clean and compile project with Maven (using JDK 24)
mvn clean compile

if [ $? -ne 0 ]; then
  echo "Maven compile failed. Aborting."
  exit 1
fi

# Run using the JavaFX Maven plugin (configured in your pom.xml)
mvn javafx:run
