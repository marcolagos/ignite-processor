FROM amazoncorretto:21.0.8-al2023
WORKDIR /app
COPY fulcrum-parser/target/fulcrum-parser-*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
