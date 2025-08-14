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
2. Run `./scripts/start-ignite.sh` and resolve any missing prerequisites to run locally:
```bash
# Option 1: Run directly on your machine
mvn clean package
java -jar ./ignite-processor/target/ignite-processor-1.0.0-SNAPSHOT.jar
# Option 2: Run via docker
./scripts/start-ignite.sh
# or
mvn clean package -DskipTests && docker-compose down && docker-compose build && docker-compose up -d
```

3. Test the service by editing `test_config.json` and running `test_ignite.py`
```
python3 scripts/test_ignite.py
```
