#!/bin/bash

# Chess Client Launcher Script
# This script properly configures JavaFX modules and runs the chess client

# Get the directory where this script is located
SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"

# Define paths
JAR_PATH="$SCRIPT_DIR/target/chess-client-1.0.jar"
LIB_DIR="$SCRIPT_DIR/target/lib"

# Check if JAR exists
if [ ! -f "$JAR_PATH" ]; then
    echo "Error: JAR file not found at $JAR_PATH"
    echo "Please run 'mvn clean package' first"
    exit 1
fi

# Check if lib directory exists
if [ ! -d "$LIB_DIR" ]; then
    echo "Error: Libraries directory not found at $LIB_DIR"
    echo "Please run 'mvn clean package' first"
    exit 1
fi

# Build classpath from all JARs in lib directory
CLASSPATH="$JAR_PATH"
for jar in "$LIB_DIR"/*.jar; do
    CLASSPATH="$CLASSPATH:$jar"
done

# Extract JavaFX module path (all JavaFX JARs)
MODULE_PATH=""
for jar in "$LIB_DIR"/javafx-*.jar; do
    if [ -z "$MODULE_PATH" ]; then
        MODULE_PATH="$jar"
    else
        MODULE_PATH="$MODULE_PATH:$jar"
    fi
done

# Run the application
echo "Starting Chess Client..."
if [ -n "$MODULE_PATH" ]; then
    # Run with JavaFX modules
    java --module-path "$MODULE_PATH" \
         --add-modules javafx.controls,javafx.fxml,javafx.media \
         -cp "$CLASSPATH" \
         com.chess.client.ChessClientApp
else
    # Fallback to regular classpath if no JavaFX modules found
    java -cp "$CLASSPATH" com.chess.client.ChessClientApp
fi
