# Ignite Processor

Concurrent gRPC Server with job orchestration and text extraction. This service can be deployed in two different text-extraction modes: 
- Text-based (default)
- OCR-based

The OCR mode is enabled by setting the environment variable `OCR_MODE=true`

### Local Development

1. Create a token that has Github Packages read permissions to use internal dependencies from GitHub Packages:
```xml
<!-- ~/.m2/settings.xml -->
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
2. Run `./scripts/start-ignite.sh` and resolve any missing prerequisites to run locally. Or run locally:
```bash
mvn clean package
java -jar ./ignite-processor/target/ignite-processor-1.0.0-SNAPSHOT.jar
# OR
mvn clean package -DskipTests && docker-compose down && docker-compose build && docker-compose up -d
```

3. Test the service by editing `test_config.json` and running `test_ignite.py`

### Useful commands

```bash
# List gRPC services 
grpcurl -plaintext localhost:9090 list

# Check what's using the port
lsof -i :9090
lsof -i :4566

# Kill the processes if needed
kill -9 <PID>

# Docker(compose)
docker-compose up -d
docker ps
docker-compose logs localstack
docker-compose logs -f fulcrum-parser
docker-compose restart localstack
docker-compose down

# AWS CLI
aws --endpoint-url=http://localhost:4566 s3 ls
```