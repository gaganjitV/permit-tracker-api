# Step 1: build the program with Maven.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src src
RUN mvn -q -DskipTests package

# Step 2: copy only the finished program into a smaller image.
FROM eclipse-temurin:21-jre
RUN useradd --system app
USER app
COPY --from=build /app/target/permit-tracker-api.jar /app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.jar"]
