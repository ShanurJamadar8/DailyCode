#!/bin/bash

# SmartTable Startup Script
echo "🍽️  Starting SmartTable - AI-Assisted Restaurant Service System"
echo "================================================================"

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Function to check if a command exists
command_exists() {
    command -v "$1" >/dev/null 2>&1
}

# Function to check if a service is running
check_service() {
    local service=$1
    local port=$2
    if nc -z localhost $port 2>/dev/null; then
        echo -e "${GREEN}✓${NC} $service is running on port $port"
        return 0
    else
        echo -e "${RED}✗${NC} $service is not running on port $port"
        return 1
    fi
}

echo -e "${BLUE}Step 1: Checking prerequisites...${NC}"

# Check Java
if command_exists java; then
    JAVA_VERSION=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}')
    echo -e "${GREEN}✓${NC} Java $JAVA_VERSION found"
else
    echo -e "${RED}✗${NC} Java not found. Please install Java 17 or higher."
    exit 1
fi

# Check Maven
if command_exists mvn; then
    MVN_VERSION=$(mvn -version 2>&1 | head -n 1 | awk '{print $3}')
    echo -e "${GREEN}✓${NC} Maven $MVN_VERSION found"
else
    echo -e "${RED}✗${NC} Maven not found. Please install Maven 3.6+."
    exit 1
fi

# Check Docker (optional)
if command_exists docker; then
    echo -e "${GREEN}✓${NC} Docker found"
    DOCKER_AVAILABLE=true
else
    echo -e "${YELLOW}!${NC} Docker not found. Local services required."
    DOCKER_AVAILABLE=false
fi

echo ""
echo -e "${BLUE}Step 2: Checking services...${NC}"

# Check PostgreSQL
if check_service "PostgreSQL" 5432; then
    PG_RUNNING=true
else
    PG_RUNNING=false
fi

# Check Redis
if check_service "Redis" 6379; then
    REDIS_RUNNING=true
else
    REDIS_RUNNING=false
fi

# Check Kafka (optional)
if check_service "Kafka" 9092; then
    KAFKA_RUNNING=true
    echo -e "${GREEN}✓${NC} Kafka is available for real-time features"
else
    KAFKA_RUNNING=false
    echo -e "${YELLOW}!${NC} Kafka not running. Real-time features will be limited."
fi

echo ""

# Offer Docker setup if services are missing
if [[ "$PG_RUNNING" == false || "$REDIS_RUNNING" == false ]] && [[ "$DOCKER_AVAILABLE" == true ]]; then
    echo -e "${YELLOW}Some services are missing. Would you like to start them with Docker? (y/n)${NC}"
    read -r response
    if [[ "$response" =~ ^[Yy]$ ]]; then
        echo -e "${BLUE}Starting services with Docker Compose...${NC}"
        docker-compose up -d postgres redis zookeeper kafka
        
        echo "Waiting for services to start..."
        sleep 10
        
        # Recheck services
        check_service "PostgreSQL" 5432
        check_service "Redis" 6379
        check_service "Kafka" 9092
    fi
fi

echo ""
echo -e "${BLUE}Step 3: Building application...${NC}"

# Build the application
echo "Building SmartTable with Maven..."
if mvn clean package -DskipTests; then
    echo -e "${GREEN}✓${NC} Build successful"
else
    echo -e "${RED}✗${NC} Build failed"
    exit 1
fi

echo ""
echo -e "${BLUE}Step 4: Starting SmartTable...${NC}"

# Set environment variables if services are running locally
export SPRING_PROFILES_ACTIVE=dev

if [[ "$PG_RUNNING" == true ]]; then
    export DB_USERNAME=${DB_USERNAME:-smarttable_user}
    export DB_PASSWORD=${DB_PASSWORD:-smarttable_pass}
fi

if [[ "$REDIS_RUNNING" == true ]]; then
    export REDIS_HOST=${REDIS_HOST:-localhost}
    export REDIS_PORT=${REDIS_PORT:-6379}
fi

if [[ "$KAFKA_RUNNING" == true ]]; then
    export KAFKA_SERVERS=${KAFKA_SERVERS:-localhost:9092}
fi

# Set JWT secret
export JWT_SECRET=${JWT_SECRET:-smarttable-dev-secret-key-change-in-production}

echo "Starting SmartTable application..."
echo ""
echo -e "${GREEN}🍽️  SmartTable is starting up!${NC}"
echo ""
echo "📱 Customer Interface: http://localhost:8080"
echo "🔌 API Documentation: http://localhost:8080/api"
echo "❤️  Health Check: http://localhost:8080/api/actuator/health"
echo ""
echo -e "${YELLOW}Sample Credentials:${NC}"
echo "👤 Admin: admin / password123"
echo "👤 Waiter: waiter1 / password123"
echo "👤 Cleaner: cleaner1 / password123"
echo ""
echo -e "${BLUE}Press Ctrl+C to stop the application${NC}"
echo ""

# Start the application
java -jar target/smart-table-service-1.0.0.jar