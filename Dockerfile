FROM amazoncorretto:21.0.8-al2023
WORKDIR /app
COPY ignite-processor/target/ignite-processor-*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
