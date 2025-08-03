#!/bin/bash

set -e

SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"

GRPC_HOST="${GRPC_HOST:-localhost:9090}"
S3_BUCKET="${S3_BUCKET:-test-bucket}"
AWS_PROFILE="${AWS_PROFILE:-dev}"

RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

print_status() {
    echo -e "${GREEN}[$(date +'%Y-%m-%d %H:%M:%S')]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1" >&2
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

check_command() {
    if ! command -v "$1" &> /dev/null; then
        print_error "$1 is not installed. Please install it first."
        exit 1
    fi
}

usage() {
    echo "Usage: $0 <file-path> [options]"
    echo ""
    echo "Options:"
    echo "  -h, --help              Show this help message"
    echo "  -b, --bucket BUCKET     S3 bucket name (default: $S3_BUCKET)"
    echo "  -g, --grpc-host HOST    gRPC host:port (default: $GRPC_HOST)"
    echo "  -p, --profile PROFILE   AWS profile to use"
    echo "  -d, --debug             Enable debug output"
    echo ""
    echo "Environment variables:"
    echo "  GRPC_HOST              gRPC server address"
    echo "  S3_BUCKET              S3 bucket name"
    echo "  AWS_PROFILE            AWS profile name"
    echo ""
    echo "Examples:"
    echo "  # Test with local file"
    echo "  $0 data/pdf/test.pdf"
    echo ""
    echo "  # Test with dev profile (LocalStack)"
    echo "  $0 data/pdf/test.pdf --profile dev"
    echo ""
    echo "  # Test with custom bucket and gRPC host"
    echo "  $0 data/pdf/test.pdf --bucket my-bucket --grpc-host remote:9090"
}

if [ $# -eq 0 ]; then
    usage
    exit 1
fi

FILE_PATH=""
DEBUG=false

while [[ $# -gt 0 ]]; do
    case $1 in
        -h|--help)
            usage
            exit 0
            ;;
        -b|--bucket)
            S3_BUCKET="$2"
            shift 2
            ;;
        -g|--grpc-host)
            GRPC_HOST="$2"
            shift 2
            ;;
        -p|--profile)
            AWS_PROFILE="$2"
            shift 2
            ;;
        -d|--debug)
            DEBUG=true
            shift
            ;;
        *)
            if [ -z "$FILE_PATH" ]; then
                FILE_PATH="$1"
            else
                print_error "Unknown option: $1"
                usage
                exit 1
            fi
            shift
            ;;
    esac
done

if [ -z "$FILE_PATH" ]; then
    print_error "File path is required"
    usage
    exit 1
fi

if [ ! -f "$FILE_PATH" ]; then
    print_error "File not found: $FILE_PATH"
    exit 1
fi

source "$SCRIPT_DIR/check-prerequisites.sh"
if ! check_all_prerequisites "$AWS_PROFILE"; then
    exit 1
fi
echo ""

FILE_NAME=$(basename "$FILE_PATH")
FILE_SIZE=$(stat -f%z "$FILE_PATH" 2>/dev/null || stat -c%s "$FILE_PATH" 2>/dev/null)
S3_KEY="test-uploads/$(date +%Y%m%d-%H%M%S)-$FILE_NAME"

print_status "Starting gRPC request to Ignite Processor"
print_status "File: $FILE_PATH ($FILE_SIZE bytes)"
print_status "S3 Bucket: $S3_BUCKET"
print_status "S3 Key: $S3_KEY"
print_status "gRPC Host: $GRPC_HOST"

if [ "$AWS_PROFILE" != "default" ]; then
    print_status "AWS Profile: $AWS_PROFILE"
fi

AWS_CMD="aws --profile $AWS_PROFILE"

if [ "$DEBUG" = true ]; then
    AWS_CMD="$AWS_CMD --debug"
fi

print_status "Ensuring S3 bucket exists..."
$AWS_CMD s3 mb "s3://$S3_BUCKET" 2>/dev/null || true

# Upload file to S3
print_status "Uploading file to S3..."
if $AWS_CMD s3 cp "$FILE_PATH" "s3://$S3_BUCKET/$S3_KEY"; then
    print_status "File uploaded successfully"
else
    print_error "Failed to upload file to S3"
    exit 1
fi

# Prepare gRPC request
REQUEST_JSON=$(cat <<EOF
{
  "jobId": "test-$(date +%s)",
  "bucket": "$S3_BUCKET",
  "key": "$S3_KEY",
  "fileSizeBytes": "$FILE_SIZE"
}
EOF
)

if [ "$DEBUG" = true ]; then
    print_status "gRPC Request:"
    echo "$REQUEST_JSON" | jq .
fi

# Call gRPC service
print_status "Calling gRPC service..."
RESPONSE=$(grpcurl -plaintext -d "$REQUEST_JSON" "$GRPC_HOST" com.company.fulcrum.proto.parser.ParserService/ProcessJob 2>&1)
GRPC_EXIT_CODE=$?

if [ $GRPC_EXIT_CODE -eq 0 ]; then
    print_status "gRPC call successful!"
    echo ""
    echo "Response:"
    echo "$RESPONSE" | jq . 2>/dev/null || echo "$RESPONSE"
else
    print_error "gRPC call failed"
    echo "$RESPONSE"
    
    # Check for common issues
    if echo "$RESPONSE" | grep -q "connection refused"; then
        print_warning "Is the gRPC server running at $GRPC_HOST?"
    elif echo "$RESPONSE" | grep -q "unknown service"; then
        print_warning "Service not found. Listing available services..."
        grpcurl -plaintext "$GRPC_HOST" list
    fi
    exit 1
fi

# Cleanup S3 file (optional)
read -p "Delete test file from S3? (y/N) " -n 1 -r
echo
if [[ $REPLY =~ ^[Yy]$ ]]; then
    print_status "Cleaning up S3 file..."
    $AWS_CMD s3 rm "s3://$S3_BUCKET/$S3_KEY"
fi

print_status "E2E test completed successfully!"