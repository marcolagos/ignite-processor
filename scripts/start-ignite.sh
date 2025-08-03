#!/bin/bash

set -e

SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"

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

cleanup() {
    print_status "Shutting down services..."
    docker-compose down
    print_status "Services stopped successfully"
}

trap cleanup EXIT INT TERM

print_status "Starting Ignite Processor in Docker container..."

print_status "Building Maven project..."
mvn clean package -DskipTests
if [ $? -eq 0 ]; then
    print_status "Maven build successful"
else
    print_warning "Maven build failed"
    exit 1
fi

print_status "Building Docker image..."
docker build -t ignite-processor:latest .
if [ $? -eq 0 ]; then
    print_status "Docker image built successfully"
else
    print_warning "Docker build failed"
    exit 1
fi

print_status "Starting services with docker-compose..."
docker-compose up -d
if [ $? -eq 0 ]; then
    print_status "Services started successfully"
else
    print_warning "Failed to start services"
    exit 1
fi

print_status "Waiting for services to be ready..."
sleep 5

print_status "Checking gRPC services..."
echo ""
print_info "Available gRPC services:"
grpcurl -plaintext localhost:9090 list || print_warning "Could not list gRPC services"

echo ""
echo "=========================================="
echo -e "${GREEN}Ignite Processor is running!${NC}"
echo "=========================================="
echo ""
print_info "To view logs:"
echo "  - All services:        docker-compose logs -f"
echo "  - Ignite only:         docker-compose logs -f ignite-processor"
echo "  - LocalStack only:     docker-compose logs -f localstack"
echo ""
print_info "To access container:"
echo "  - docker exec -it fulcrum-parser-ignite-processor-1 /bin/bash"
echo ""
print_info "Service endpoints:"
echo "  - gRPC:                localhost:9090"
echo "  - HTTP:                localhost:8080"
echo "  - LocalStack (S3):     localhost:4566"
echo ""
print_info "To test the service:"
echo "  - ./scripts/test-ignite.sh data/pdf/test.pdf --profile dev"
echo ""
print_warning "Press Ctrl+C to stop all services"
echo ""

# Keep script running and wait for interrupt
print_status "Services are running. Press Ctrl+C to stop..."
while true; do
    sleep 1
done