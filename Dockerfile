FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY target/transfer.jar app.jar
EXPOSE 5500
ENTRYPOINT ["java", "-jar", "app.jar"]
