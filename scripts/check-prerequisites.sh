#!/bin/bash

GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
BLUE='\033[0;34m'
NC='\033[0m'

PREREQ_MISSING=false
INSTALL_COMMANDS=""

print_checking() {
    echo -n -e "${BLUE}[CHECK]${NC} Checking $1... "
}

print_ok() {
    echo -e "${GREEN}✓${NC}"
}

print_missing() {
    echo -e "${RED}✗${NC}"
    PREREQ_MISSING=true
}

print_status() {
    echo -e "${GREEN}[$(date +'%Y-%m-%d %H:%M:%S')]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

print_info() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

is_macos() {
    [[ "$OSTYPE" == "darwin"* ]]
}

check_command() {
    local cmd=$1
    local brew_package=$2
    local apt_package=$3
    local custom_install=$4
    
    print_checking "$cmd"
    if command -v "$cmd" &> /dev/null; then
        print_ok
        return 0
    else
        print_missing
        if is_macos && [ -n "$brew_package" ]; then
            INSTALL_COMMANDS="${INSTALL_COMMANDS}brew install $brew_package\n"
        elif [ -n "$apt_package" ]; then
            INSTALL_COMMANDS="${INSTALL_COMMANDS}sudo apt-get install $apt_package\n"
        elif [ -n "$custom_install" ]; then
            INSTALL_COMMANDS="${INSTALL_COMMANDS}$custom_install\n"
        fi
        return 1
    fi
}

check_java_version() {
    if ! command -v java &> /dev/null; then
        print_missing
        INSTALL_COMMANDS="${INSTALL_COMMANDS}- Install Java 21:\n"
        if is_macos; then
            INSTALL_COMMANDS="${INSTALL_COMMANDS}brew install openjdk@21\n"
        else
            INSTALL_COMMANDS="${INSTALL_COMMANDS}sudo apt-get install openjdk-21-jdk\n"
        fi
        return 1
    fi
    
    JAVA_VERSION=$(java -version 2>&1 | head -n 1 | sed -E 's/.*"([0-9]+)\.([0-9]+)\..*"/\1.\2/' | cut -d'.' -f1)

    print_checking "Java 21"
    if [ "$JAVA_VERSION" -ge 21 ] 2>/dev/null; then
        print_ok
        return 0
    else
        print_missing
        print_warning "Java 21+ required, found version: $(java -version 2>&1 | head -n 1)"
        INSTALL_COMMANDS="${INSTALL_COMMANDS}- Update Java to version 21+\n"
        return 1
    fi
}

check_docker() {
    print_checking "Docker"
    if command -v docker &> /dev/null && docker ps &> /dev/null; then
        print_ok
        return 0
    else
        print_missing
        if command -v docker &> /dev/null; then
            print_warning "Docker is installed but not running or accessible"
            INSTALL_COMMANDS="${INSTALL_COMMANDS}- Start Docker Desktop or ensure Docker daemon is running\n"
        else
            INSTALL_COMMANDS="${INSTALL_COMMANDS}- Install Docker: https://docs.docker.com/get-docker/\n"
        fi
        return 1
    fi
}

check_aws_profile() {
    local profile=$1
    print_checking "AWS profile '$profile'"
    
    if [ ! -f ~/.aws/config ] || [ ! -f ~/.aws/credentials ]; then
        print_missing
        print_warning "AWS config files not found"
        INSTALL_COMMANDS="${INSTALL_COMMANDS}- Set up AWS profile '$profile'\n"
        return 1
    fi
    
    local config_exists=false
    local creds_exists=false
    
    if grep -q "\[profile $profile\]" ~/.aws/config 2>/dev/null || grep -q "\[$profile\]" ~/.aws/config 2>/dev/null; then
        config_exists=true
    fi
    
    if grep -q "\[$profile\]" ~/.aws/credentials 2>/dev/null; then
        creds_exists=true
    fi
    
    if [ "$config_exists" = true ] && [ "$creds_exists" = true ]; then
        print_ok
        return 0
    else
        print_missing
        if [ "$config_exists" = true ] && [ "$creds_exists" = false ]; then
            print_warning "AWS profile '$profile' found in config but missing credentials"
        elif [ "$config_exists" = false ] && [ "$creds_exists" = true ]; then
            print_warning "AWS profile '$profile' found in credentials but missing config"
        else
            print_warning "AWS profile '$profile' not found"
        fi
        INSTALL_COMMANDS="${INSTALL_COMMANDS}- Set up AWS profile '$profile'\n"
        return 1
    fi
}

check_maven_build() {
    print_checking "Maven project build"
    
    ORIGINAL_DIR=$(pwd)
    
    PROJECT_ROOT=$(pwd)
    while [ ! -f "$PROJECT_ROOT/pom.xml" ] && [ "$PROJECT_ROOT" != "/" ]; do
        PROJECT_ROOT=$(dirname "$PROJECT_ROOT")
    done
    
    if [ ! -f "$PROJECT_ROOT/pom.xml" ]; then
        print_missing
        print_error "Could not find pom.xml"
        return 1
    fi
    
    cd "$PROJECT_ROOT"
    if mvn clean compile -DskipTests -q 2>/dev/null; then
        print_ok
        cd "$ORIGINAL_DIR"
        return 0
    else
        print_missing
        print_warning "Maven build failed - try 'mvn clean install -DskipTests' to see errors"
        cd "$ORIGINAL_DIR"
        return 1
    fi
}

check_all_prerequisites() {
    local aws_profiles=("$@")
    if [ ${#aws_profiles[@]} -eq 0 ]; then
        aws_profiles=("dev")
    fi
    
    echo "=================================================="
    echo -e "${BLUE}Checking prerequisites for Ignite Processor${NC}"
    echo "=================================================="
    echo ""

    check_command "java" "" "" "# Install Java 21+"
    check_java_version
    check_command "mvn" "maven" "maven" ""
    check_command "docker" "" "" "# Install from https://docs.docker.com/get-docker/"
    check_docker
    check_command "docker-compose" "" "docker-compose" "# Included with Docker Desktop on macOS"
    check_command "aws" "awscli" "awscli" ""
    check_command "grpcurl" "grpcurl" "" "go install github.com/fullstorydev/grpcurl/cmd/grpcurl@latest"
    check_command "jq" "jq" "jq" ""

    for profile in "${aws_profiles[@]}"; do
        check_aws_profile "$profile"
    done
    
    check_maven_build
    
    echo ""

    if [ "$PREREQ_MISSING" = true ]; then
        echo -e "${RED}Required:${NC}"
        echo -e "$INSTALL_COMMANDS"
        
        for profile in "${aws_profiles[@]}"; do
            local show_setup=false
            
            if [ ! -f ~/.aws/config ] || [ ! -f ~/.aws/credentials ]; then
                show_setup=true
            elif ! grep -q "\[profile $profile\]" ~/.aws/config 2>/dev/null && ! grep -q "\[$profile\]" ~/.aws/config 2>/dev/null; then
                show_setup=true
            elif ! grep -q "\[$profile\]" ~/.aws/credentials 2>/dev/null; then
                show_setup=true
            fi
            
            if [ "$show_setup" = true ] && [ "$profile" = "dev" ]; then
                    echo ""
                    echo "For local development setup, run the following commands:"
                    echo ""
                    echo -e "${BLUE}cat >> ~/.aws/config << 'EOF'"
                    echo "[profile dev]"
                    echo "region = us-east-1"
                    echo "endpoint_url = http://localhost:4566"
                    echo "s3 ="
                    echo "  endpoint_url = http://localhost:4566"
                    echo "  addressing_style = path"
                    echo "EOF"
                    echo ""
                    echo "cat >> ~/.aws/credentials << 'EOF'"
                    echo "[dev]"
                    echo "aws_access_key_id = test"
                    echo "aws_secret_access_key = test"
                    echo -e "EOF${NC}"
            elif [ "$show_setup" = true ]; then
                echo "To set up AWS profile '$profile', configure ~/.aws/config and ~/.aws/credentials"
            fi
        done
        
        return 1
    else
        echo "=================================================="
        echo -e "${GREEN}All prerequisites are installed!${NC}"
        echo "=================================================="
        return 0
    fi
}

export -f check_all_prerequisites

if [ "${BASH_SOURCE[0]}" = "${0}" ]; then
    check_all_prerequisites "$@"
    exit $?
fi