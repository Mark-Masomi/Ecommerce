# Order Service

Handles order processing for the E-commerce microservices system—order
creation with stock validation, and resilience against downstream failures.

## Overview

The Order Service is responsible for the complete order lifecycle. When an
order is created, it:

1. Validates product stock by calling the **Product Service** (via OpenFeign).
2. Decrements stock through the same Product Service client.
3. Persists the order in its own H2 database.

It uses **Resilience4j** (circuit breaker, retry, timeout) to remain
resilient when the Product Service is slow or unavailable.

## Tech Stack

- Java 17
- Spring Boot 3.4.3
- Spring Cloud 2024.0.1
- Spring Data JPA
- H2 in-memory database (development)
- Netflix Eureka Client
- OpenFeign (inter-service communication)
- Resilience4j (circuit breaker, retry, timeout)
- Spring Retry
- Lombok
- Spring Validation
- Spring Boot Actuator
- Gradle 8.x

## Port

| Service | Port |
|---|---|
| Order Service | **8082** |

## Running the Service

### Prerequisites

- Java 17 JDK
- Gradle 8.x
- `service-registry` running on `:8761`
- `product-service` running on `:8081` (required for order creation)

### Start the Service

```bash
cd order-service
./gradlew bootRun
