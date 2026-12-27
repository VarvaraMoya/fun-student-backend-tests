FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml ./
COPY src ./src
RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S student && adduser -S -G student student
WORKDIR /app
COPY --from=build /build/target/student-0.0.1-SNAPSHOT.jar app.jar
RUN mkdir -p /app/logs && chown -R student:student /app
USER student
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=5s --start-period=40s --retries=6 \
    CMD wget -q -O /dev/null http://127.0.0.1:8080/v3/api-docs || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
