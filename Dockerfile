FROM node:26-alpine AS frontend

WORKDIR /frontend

COPY Frontend/package.json Frontend/package-lock.json ./
RUN npm ci

COPY Frontend/ ./
RUN npm run build

FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY Backend/mvnw Backend/pom.xml ./
COPY Backend/.mvn .mvn

RUN ./mvnw dependency:go-offline

COPY Backend/src src
COPY --from=frontend /frontend/dist src/main/resources/static
RUN ./mvnw package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
