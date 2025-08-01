# fulcrum-parser

## Prerequisites

- Java 21
- Maven 3.9+
- Docker (for containerization)
- AWS credentials (for S3 access)

## GitHub Packages Configuration

To use the parser-proto dependency from GitHub Packages, configure your `~/.m2/settings.xml`:
You can create a token that only has read permissions from Github Packages
```xml
<settings>
  <servers>
    <server>
      <id>github</id>
      <username>GITHUB_USERNAME</username>
      <password>GITHUB_TOKEN</password>
    </server>
  </servers>
</settings>
```

## Building and Running

```bash
mvn clean package
java -jar ignite-processor-1.0.0-SNAPSHOT.jar 

docker build -t fulcrum-parser:latest .
docker-compose up -d
docker ps
docker-compose logs -f fulcrum-parser
curl http://localhost:8080/actuator/health
docker-compose down
# Other
grpcurl -plaintext localhost:9090 list
```

```bash
grpcurl -plaintext \
  -proto parser.proto \
  -import-path /Users/marco-fulcrum/Fulcrum/fulcrum-proto/src/main/proto/ \
  -d '{"jobId": "test-123"}' \
  localhost:9090 \
  com.company.fulcrum.proto.parser.ParserService/ProcessJob
```
## Endpoints

- HTTP REST: http://localhost:8080
- gRPC: localhost:9090
- Health: http://localhost:8080/actuator/health
- Metrics: http://localhost:8080/actuator/metrics

## Formatting

```bash
brew install google-java-format

```