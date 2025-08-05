# 🍽️ SmartTable - AI-Assisted Table Service System

[![Java](https://img.shields.io/badge/Java-17-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.0-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-blue.svg)](https://www.postgresql.org/)
[![Redis](https://img.shields.io/badge/Redis-red.svg)](https://redis.io/)
[![Kafka](https://img.shields.io/badge/Apache%20Kafka-black.svg)](https://kafka.apache.org/)

A lightweight restaurant automation system that provides seamless table service management through a mobile-friendly interface. Customers can instantly book tables, call service staff with a button press, and automatically trigger cleaning workflows when tables are vacated.

## 🌟 Key Features

### 🔧 Core Modules

1. **Table Booking Service**
   - REST API for table booking/release
   - Real-time table status management (Available, Occupied, Needs Cleaning)
   - QR code-based table booking
   - Redis caching for fast table status lookup
   - Location and capacity-based filtering

2. **Authentication & Security**
   - Spring Security with JWT authentication
   - Role-based access control (Customer, Waiter, Cleaning Staff, Admin)
   - Secure API endpoints with role restrictions
   - Anonymous access for customer features

3. **Service Request System**
   - One-button service calls (no shouting or waving!)
   - Real-time notifications via Kafka and WebSocket
   - Request cooldown timer to prevent spam
   - Automatic staff assignment based on request type
   - Priority levels and status tracking

4. **Cleaning Automation**
   - Automatic cleaning requests when tables are vacated
   - Staff notifications for tables needing cleaning
   - Status tracking from "Needs Cleaning" to "Available"
   - Dashboard for table turnover monitoring

5. **Additional Features**
   - Table preference filters (AC Room, Window View, etc.)
   - Mobile-responsive web interface
   - Real-time dashboard for staff
   - Comprehensive REST API
   - Health monitoring endpoints

## 🚀 Tech Stack

| Component | Technology |
|-----------|------------|
| Backend Framework | Java Spring Boot 3.2.0 |
| Database | PostgreSQL (persistent data) |
| Cache | Redis (live status, cooldowns) |
| Message Queue | Apache Kafka |
| Real-time Communication | Spring WebSocket |
| Security | Spring Security + JWT |
| Frontend | Vanilla JavaScript (Mobile-first) |
| Build Tool | Maven |
| Monitoring | Spring Actuator |

## 📋 Prerequisites

Before running the application, ensure you have:

- **Java 17** or higher
- **Maven 3.6+**
- **PostgreSQL 12+**
- **Redis 6+**
- **Apache Kafka 2.8+** (optional for full functionality)

## 🛠️ Quick Setup

### 1. Clone the Repository
```bash
git clone <repository-url>
cd smart-table-service
```

### 2. Database Setup

**PostgreSQL:**
```sql
-- Create database
CREATE DATABASE smarttable;

-- Create user
CREATE USER smarttable_user WITH PASSWORD 'smarttable_pass';
GRANT ALL PRIVILEGES ON DATABASE smarttable TO smarttable_user;
```

**Redis:**
```bash
# Start Redis server
redis-server

# Or using Docker
docker run --name smarttable-redis -p 6379:6379 -d redis:latest
```

### 3. Kafka Setup (Optional)
```bash
# Start Zookeeper
bin/zookeeper-server-start.sh config/zookeeper.properties

# Start Kafka
bin/kafka-server-start.sh config/server.properties

# Create topics
bin/kafka-topics.sh --create --topic service-requests --bootstrap-server localhost:9092
bin/kafka-topics.sh --create --topic cleaning-requests --bootstrap-server localhost:9092
bin/kafka-topics.sh --create --topic table-status-updates --bootstrap-server localhost:9092
```

### 4. Environment Configuration

Create an `application-dev.yml` file (optional):
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/smarttable
    username: smarttable_user
    password: smarttable_pass
  
  data:
    redis:
      host: localhost
      port: 6379
  
  kafka:
    bootstrap-servers: localhost:9092

smarttable:
  jwt:
    secret: your-secret-key-here-make-it-long-and-secure
    expiration: 86400000 # 24 hours
```

### 5. Build and Run
```bash
# Build the application
mvn clean install

# Run the application
mvn spring-boot:run

# Or run the JAR file
java -jar target/smart-table-service-1.0.0.jar
```

### 6. Access the Application

- **Customer Interface**: http://localhost:8080
- **API Base URL**: http://localhost:8080/api
- **Health Check**: http://localhost:8080/api/actuator/health

## 📱 Using the Application

### Customer Experience

1. **Book a Table**
   - Visit the homepage
   - Select "Book a Table"
   - Choose capacity and location preferences
   - Select from available tables
   - Confirm booking

2. **Call Service**
   - Enter your table number
   - Select service type (Waiter, Cleaning, Emergency)
   - Add optional message
   - Send request

3. **QR Code Booking**
   - Scan QR code at your table
   - Instant table booking
   - No manual selection needed

### Staff Features

**Login as staff member to access:**
- Real-time service request dashboard
- Table status management
- Request assignment and completion
- Cleaning workflow management
- Analytics and reporting

## 🔌 API Documentation

### Authentication Endpoints

```http
POST /api/auth/signin
Content-Type: application/json

{
  "username": "staff_user",
  "password": "password123"
}
```

```http
POST /api/auth/signup
Content-Type: application/json

{
  "username": "newuser",
  "email": "user@example.com",
  "password": "password123",
  "firstName": "John",
  "lastName": "Doe",
  "role": "WAITER"
}
```

### Table Management

```http
# Get available tables
GET /api/tables/available?capacity=4&location=AC Room

# Book a table
POST /api/tables/book
Content-Type: application/json

{
  "tableNumber": "T01",
  "capacity": 4,
  "location": "Window View"
}

# Release a table (Staff only)
POST /api/tables/manage/1/release
Authorization: Bearer <jwt-token>

# Mark table as cleaned (Cleaning staff only)
POST /api/tables/manage/1/clean
Authorization: Bearer <jwt-token>
```

### Service Requests

```http
# Create service request
POST /api/service-requests
Content-Type: application/json

{
  "tableId": 1,
  "requestType": "WAITER",
  "message": "Need menu assistance",
  "priority": "NORMAL"
}

# Quick waiter call
POST /api/service-requests/waiter?tableId=1&message=Check please

# Get pending requests (Staff only)
GET /api/service-requests/pending
Authorization: Bearer <jwt-token>

# Assign request to staff
POST /api/service-requests/123/assign/456
Authorization: Bearer <jwt-token>

# Update request status
PUT /api/service-requests/123/status?status=COMPLETED
Authorization: Bearer <jwt-token>
```

## 🔐 Security & Roles

### User Roles

- **CUSTOMER**: Anonymous access for booking and service requests
- **WAITER**: Manage tables, handle service requests
- **CLEANING_STAFF**: View and complete cleaning requests
- **ADMIN**: Full system access, user management, analytics

### Protected Endpoints

- `/api/admin/**` - Admin only
- `/api/staff/**` - Staff roles only
- `/api/tables/manage/**` - Waiter and Admin
- `/api/service-requests/assign/**` - All staff roles

## 🔄 Real-time Features

### WebSocket Endpoints

Connect to `/ws` for real-time updates:

- `/topic/waiter-requests` - New waiter requests
- `/topic/cleaning-requests` - Cleaning notifications
- `/topic/table-status` - Table status changes
- `/user/{username}/queue/requests` - Personal notifications

### Kafka Topics

- `service-requests` - All service requests
- `cleaning-requests` - Cleaning workflows
- `table-status-updates` - Table status changes

## 📊 Monitoring & Health

### Health Endpoints

```http
GET /api/actuator/health
GET /api/actuator/info
GET /api/actuator/metrics
```

### Table Statistics

```http
GET /api/tables/manage/stats
Authorization: Bearer <jwt-token>

Response:
{
  "totalTables": 20,
  "availableTables": 15,
  "occupiedTables": 3,
  "needsCleaningTables": 2,
  "outOfOrderTables": 0
}
```

## 🧪 Testing

### Sample Data

The application will create sample tables on startup. You can also add tables via API:

```http
POST /api/tables/manage/create?tableNumber=T01&capacity=4&location=Window View
Authorization: Bearer <jwt-token>
```

### Default Admin User

Create an admin user for testing:
```http
POST /api/auth/signup
{
  "username": "admin",
  "email": "admin@smarttable.com",
  "password": "admin123",
  "firstName": "Admin",
  "lastName": "User",
  "role": "ADMIN"
}
```

## 🚀 Production Deployment

### Environment Variables

```bash
export DB_USERNAME=your_db_user
export DB_PASSWORD=your_db_password
export REDIS_HOST=your_redis_host
export REDIS_PASSWORD=your_redis_password
export KAFKA_SERVERS=your_kafka_servers
export JWT_SECRET=your_very_long_and_secure_secret_key
```

### Docker Deployment

```yaml
# docker-compose.yml
version: '3.8'
services:
  smarttable-app:
    build: .
    ports:
      - "8080:8080"
    environment:
      - DB_USERNAME=smarttable_user
      - DB_PASSWORD=smarttable_pass
      - REDIS_HOST=redis
      - KAFKA_SERVERS=kafka:9092
    depends_on:
      - postgres
      - redis
      - kafka

  postgres:
    image: postgres:13
    environment:
      POSTGRES_DB: smarttable
      POSTGRES_USER: smarttable_user
      POSTGRES_PASSWORD: smarttable_pass
    ports:
      - "5432:5432"

  redis:
    image: redis:latest
    ports:
      - "6379:6379"
```

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 🔮 Future Enhancements

- **ML-Powered Analytics**: Table occupancy prediction
- **Push Notifications**: Mobile app with real-time alerts
- **Integration**: POS system integration
- **Advanced QR**: Dynamic QR codes with encryption
- **Voice Commands**: AI-powered voice service requests
- **Multi-language**: Internationalization support
- **IoT Integration**: Smart table sensors

## 📞 Support

For support and questions:
- Create an issue on GitHub
- Email: support@smarttable.com
- Documentation: [Wiki](https://github.com/your-repo/wiki)

---

**Built with ❤️ for modern restaurant management**
