# Upgraded to Java 21 to match your team's Spring Boot configuration
FROM eclipse-temurin:21-jdk-alpine

# Set working directory
WORKDIR /app

# Copy Maven files and source code from admindashboard
COPY admindashboard/admindashboard/.mvn .mvn
COPY admindashboard/admindashboard/mvnw ./
COPY admindashboard/admindashboard/pom.xml ./
COPY admindashboard/admindashboard/src ./src

# Give permission
RUN chmod +x mvnw

# Build app
RUN ./mvnw clean package -DskipTests

# Expose port
EXPOSE 8080

# Run app with container-safe memory limits
CMD ["sh", "-c", "java -Xmx384m -XX:+UseContainerSupport -jar target/admindashboard-0.0.1-SNAPSHOT.jar --server.port=${PORT:-8080}"]
