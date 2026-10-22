FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S education && adduser -S education -G education
WORKDIR /app
COPY --from=build /workspace/target/*.jar app.jar
USER education
EXPOSE 8000
HEALTHCHECK --interval=10s --timeout=3s --start-period=30s --retries=10 CMD wget -q -O /dev/null http://127.0.0.1:8000/api/health || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-Djava.security.egd=file:/dev/./urandom", "-jar", "/app/app.jar"]
