# Dockerfile - the recipe for building an image of the Spring Boot app.
#
# The compose.yaml you wrote RUNS containers from images. Postgres already had
# an image on Docker Hub. Your app does not, so this file BUILDS one.
#
# HOW A DOCKERFILE WORKS
#   - Each line is an instruction, written in capitals, run top to bottom.
#   - Each instruction adds a "layer" on top of the previous one. Docker saves
#     every layer. On the next build it reuses saved layers until it reaches
#     the first instruction whose inputs changed, and re-runs from there.
#
# BUILD COMMAND (run from the JobScanner folder)
#   docker build -t jobscanner-backend Backend
#     -t jobscanner-backend   the name to give the image
#     Backend                 the folder Docker may copy files from
#                             (the "build context"); it also holds this file

# FROM = the image to start from. eclipse-temurin is an official Java image.
FROM eclipse-temurin:21-jdk AS build

# WORKDIR = the folder inside the image where the following lines run.
# It is created if it does not exist. Any path works; /app is the convention.
WORKDIR /app

# COPY = copy files from the build context (the Backend folder) into the image.
# Form: COPY <from, on your Mac> <to, inside the image>. "./" means WORKDIR.
COPY mvnw pom.xml ./
COPY .mvn .mvn

# RUN = run a command while building the image; the result is saved as a layer.
# This downloads every dependency in the pom. It is slow, but because it sits
# BEFORE the source code is copied, Docker reuses this layer on every build
# where pom.xml has not changed. That is the layer cache working for you.
RUN ./mvnw dependency:go-offline

# Now copy the source code
COPY src src

# Build the jar. Fill in the Maven goal that produces the jar in target/.
RUN ./mvnw package -DskipTests

# Goal: a small final image with only what is needed to RUN the app. A second
# FROM starts a new, empty stage. Everything from Part 1 (the JDK, Maven, the
# source code, the downloaded dependencies) is left behind, except what we
# explicitly copy across. This is called a multi-stage build.

# JRE = Java runtime only, no compiler. Same Java version as Part 1.
FROM eclipse-temurin:21-jre

WORKDIR /app

# Copy the jar out of the first stage. --from takes the stage name you gave
# with "AS" in Part 1. The jar is renamed to app.jar so the last line does not
# need to know the version number.
COPY --from=build /app/target/*.jar app.jar

# EXPOSE = documents which port the app listens on. It does not open the port;
# the ports section in compose.yaml does that. Fill in Spring Boot's port.
EXPOSE 8080

# ENTRYPOINT = the command that runs when a container starts from this image.
# Written as a list: the program, then each argument. Fill in the jar name.
ENTRYPOINT ["java", "-jar", "app.jar"]
