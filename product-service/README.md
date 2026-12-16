# Product Service

Manages the product catalog for the E-commerce microservices system—product
CRUD operations, stock updates, and product queries.

## Overview

The Product Service is the **source of truth for product data**. It exposes
RESTful endpoints for creating, reading, updating, and deleting products,
and provides stock-update capabilities used by the Order Service during
order creation.

## Tech Stack

- Java 17
- Spring Boot 3.4.3
- Spring Cloud 2024.0.1
- Spring Data JPA
- H2 in-memory database (development)
- Netflix Eureka Client
- Springdoc OpenAPI / Swagger UI
- Lombok
- Spring Validation
- Spring Boot Actuator
- Gradle 8.x

## Port

| Service | Port |
|---|---|
| Product Service | **8081** |

## Running the Service

### Prerequisites

- Java 17 JDK
- Gradle 8.x
- `service-registry` running on `:8761`

### Start the Service

```bash
cd product-service
./gradlew bootRun
