FROM maven:3.9-eclipse-temurin-25 AS builder

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn -B clean package dependency:copy-dependencies \
    -DincludeScope=runtime -DskipTests

FROM eclipse-temurin:25-jre

WORKDIR /app

COPY --from=builder /app/target/1_atta-1.0-SNAPSHOT.jar app.jar
COPY --from=builder /app/target/dependency ./lib

ENTRYPOINT ["java", "-cp", "app.jar:lib/*", "org.example.Main"]