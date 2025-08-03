# Local Development and Testing

The following two `./scripts` streamline the development process:
- `start-ignite.sh` - checks that local machine is properly configured and runs two instances of ignite in Docker (Document-based and OCR-based). In addition, runs localstack instance.
- `test-ignite.sh` - uploads file to localstack S3 and makes the corresponding gRPC call to ignite service for e2e testing, with various CLI options

Most of what is covered in this guide is automated via the two scripts above.

### brew install

```bash
brew install awscli # AWS (localstack)
brew install grpcurl # gRPC calls
brew install jq # JSON parsing
```

### AWS Configurations for Localstack

```ini
# Add the following to ~/.aws/config:
[profile dev]
region = us-east-1
output = json
endpoint_url = http://localhost:4566
s3 =
  endpoint_url = http://localhost:4566
  addressing_style = path
  
# Add the following to `~/.aws/credentials`:
[dev]
aws_access_key_id = test
aws_secret_access_key = test
```

### Quick start

If you just want to run the application on your machine:
```bash
mvn clean package
java -jar ./ignite-processor/target/ignite-processor-1.0.0-SNAPSHOT.jar
```

### More on test script

The script respects the following environment variables:

- `GRPC_HOST` - gRPC server address (default: localhost:9090)
- `S3_BUCKET` - S3 bucket name (default: test-bucket)
- `AWS_PROFILE` - AWS profile name (default: default)
- `AWS_REGION` - AWS region (default from AWS config)
- `AWS_ACCESS_KEY_ID` - AWS access key (for LocalStack: "test")
- `AWS_SECRET_ACCESS_KEY` - AWS secret key (for LocalStack: "test")

A successful test will show:

```
[2024-01-15 10:30:45] Starting E2E test for Ignite Processor
[2024-01-15 10:30:45] File: data/pdf/test.pdf (153289 bytes)
[2024-01-15 10:30:45] S3 Bucket: test-bucket
[2024-01-15 10:30:45] S3 Key: test-uploads/20240115-103045-test.pdf
[2024-01-15 10:30:45] gRPC Host: localhost:9090
[2024-01-15 10:30:45] Uploading file to S3...
[2024-01-15 10:30:46] File uploaded successfully
[2024-01-15 10:30:46] Calling gRPC service...
[2024-01-15 10:30:47] gRPC call successful!

Response:
{
  "jobId": "test-1705312245",
  "status": "PROCESSING",
  "message": "Job submitted successfully"
}
```

#### 1. Test Single File
```bash
./scripts/test-ignite.sh data/pdf/civil-chris-mills.pdf
```

#### 2. Test with Custom Bucket and Profile
```bash
./scripts/test-ignite.sh data/pdf/test.pdf --bucket my-test-bucket --profile production
```

#### 3. Test Against Remote Server
```bash
./scripts/test-ignite.sh data/pdf/test.pdf --grpc-host remote-server:9090
```

#### 4. Test with Debug Output
```bash
./scripts/test-ignite.sh data/pdf/test.pdf --debug
```

#### 5. Batch Testing
```bash
# Test all PDFs
for file in data/pdf/*.pdf; do
    echo "Testing $file..."
    ./scripts/test-ignite.sh "$file"
    sleep 2
done
```

#### 6. Custom Request Fields

To test with additional fields, modify the REQUEST_JSON in the script:

```bash
REQUEST_JSON=$(cat <<EOF
{
  "jobId": "custom-job-123",
  "bucket": "$S3_BUCKET",
  "key": "$S3_KEY",
  "fileSizeBytes": "$FILE_SIZE",
  "metadata": {
    "source": "test-script",
    "timestamp": "$(date -u +%Y-%m-%dT%H:%M:%SZ)"
  }
}
EOF
)
```

### Useful commands

```bash
# Clean everything and rebuild
mvn clean
rm -rf ~/.m2/repository/com/company/fulcrum
mvn install -DskipTests

# Run directly on machine
cd ./target/ignite-processor && java -jar ignite-processor-1.0.0-SNAPSHOT.jar

# List gRPC services 
grpcurl -plaintext localhost:9090 list

# Check what's using the ports
lsof -i :9090
lsof -i :8080
lsof -i :4566

# Kill the processes if needed
kill -9 <PID>

# Docker(compose)
docker build -t ignite-processor:latest .
docker-compose up -d
docker ps
docker ps | grep localstack
docker-compose logs localstack
docker-compose logs -f fulcrum-parser
docker-compose restart localstack
docker-compose down

# AWS CLI
aws --endpoint-url=http://localhost:4566 s3 ls
```
