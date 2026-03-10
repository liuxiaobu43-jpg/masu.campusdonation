FROM maven:3.8.6-openjdk-17-slim

WORKDIR /app

COPY pom.xml .
COPY src ./src
COPY target/*.jar app.jar 2>/dev/null || echo "JAR file not found, will be built"

EXPOSE 8080

CMD ["java", "-jar", "app.jar"]