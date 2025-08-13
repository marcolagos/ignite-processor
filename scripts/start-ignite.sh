#!/bin/bash

set -e

SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
PROJECT_ROOT="$(dirname "$SCRIPT_DIR")"

AWS_PROFILE=""
while [[ $# -gt 0 ]]; do
    case $1 in
        -p|--profile)
            AWS_PROFILE="$2"
            shift 2
            ;;
        -h|--help)
            echo "Usage: $0 [options]"
            echo ""
            echo "Options:"
            echo "  -p, --profile PROFILE   AWS profile to check (default: dev)"
            echo "  -h, --help             Show this help message"
            exit 0
            ;;
        *)
            echo "Unknown option: $1"
            echo "Run '$0 --help' for usage information"
            exit 1
            ;;
    esac
done

if [ -z "$AWS_PROFILE" ]; then
    AWS_PROFILE="dev"
fi

source "$SCRIPT_DIR/check-prerequisites.sh"
if ! check_all_prerequisites "$AWS_PROFILE"; then
    echo ""
    echo -e "${RED}Missing prerequisites${NC}"
    exit 1
fi
echo ""

GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
RED='\033[0;31m'
NC='\033[0m'

print_status() {
    echo -e "${GREEN}[$(date +'%Y-%m-%d %H:%M:%S')]${NC} $1"
}

print_info() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

cleanup() {
    print_status "Shutting down services..."
    cd "$PROJECT_ROOT"
    docker-compose down
}

trap cleanup EXIT INT TERM

print_status "Starting Ignite Processor services..."

cd "$PROJECT_ROOT"

print_status "Building Maven project..."
mvn clean package -DskipTests
if [ $? -eq 0 ]; then
    print_status "Maven build successful"
else
    print_error "Maven build failed"
    exit 1
fi

print_status "Starting services with docker-compose..."
docker-compose up --build -d
if [ $? -eq 0 ]; then
    print_status "Services started successfully"
else
    print_error "Failed to start services"
    exit 1
fi

print_status "Waiting for services to be ready..."
sleep 10

# Initialize LocalStack S3 bucket
print_status "Initializing LocalStack S3..."
if AWS_ACCESS_KEY_ID=test AWS_SECRET_ACCESS_KEY=test AWS_REGION=us-east-1 \
   aws --endpoint-url=http://localhost:4566 s3 mb s3://test-bucket 2>/dev/null; then
    print_info "S3 bucket 'test-bucket' created successfully"
else
    # Bucket might already exist, check if we can list it
    if AWS_ACCESS_KEY_ID=test AWS_SECRET_ACCESS_KEY=test AWS_REGION=us-east-1 \
       aws --endpoint-url=http://localhost:4566 s3 ls s3://test-bucket 2>/dev/null; then
        print_info "S3 bucket 'test-bucket' already exists"
    else
        print_warning "Failed to create S3 bucket 'test-bucket'"
    fi
fi

print_status "Checking services health..."
echo ""

if curl -s http://localhost:4566/_localstack/health | jq -e '.services.s3 == "running"' > /dev/null 2>&1; then
    print_info "LocalStack S3 (4566): ✓ Running"
else
    print_warning "LocalStack S3 (4566): ✗ Not ready"
fi

if grpcurl -plaintext localhost:9090 list > /dev/null 2>&1; then
    print_info "Document Processor (9090): ✓ Running"
else
    print_warning "Document Processor (9090): ✗ Not ready"
fi

if grpcurl -plaintext localhost:9091 list > /dev/null 2>&1; then
    print_info "OCR Processor (9091): ✓ Running"
else
    print_warning "OCR Processor (9091): ✗ Not ready"
fi

echo ""
echo "=========================================="
echo -e "${GREEN}Ignite Processor services are running!${NC}"
echo "=========================================="
echo ""
print_info "Service endpoints:"
echo "  - Document Processor:  localhost:9090"
echo "  - OCR Processor:       localhost:9091"
echo "  - LocalStack S3:       localhost:4566"
echo ""
print_info "To view logs:"
echo "  - All services:        docker-compose logs -f"
echo "  - Document processor:  docker-compose logs -f ignite-processor"
echo "  - OCR processor:       docker-compose logs -f ignite-processor-ocr"
echo "  - LocalStack:          docker-compose logs -f localstack"
echo ""
print_info "To access containers:"
echo "  - Document processor:  docker exec -it ignite-processor /bin/bash"
echo "  - OCR processor:       docker exec -it ignite-processor-ocr /bin/bash"
echo ""
print_info "To test the services:"
echo "  - Test with Python script:    python3 scripts/test_ignite.py data/pdf/test.pdf"
echo "  - Test all configured files:  python3 scripts/test_ignite.py"
echo "  - Test OCR processor:         python3 scripts/test_ignite.py --override ocr_mode"
echo "  - Dry run (preview):          python3 scripts/test_ignite.py --dry-run"
echo "  - Test configuration: scripts/test_config.json (customize test patterns and options)"
echo ""
print_info "Available gRPC services:"
grpcurl -plaintext localhost:9090 list 2>/dev/null || print_warning "Could not list gRPC services on port 9090"
echo ""
echo ""

print_status "Services are running. Press Ctrl+C to stop..."
while true; do
    sleep 1
done