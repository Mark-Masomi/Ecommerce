plugins {
	java
	id("org.springframework.boot") version "3.4.3"
	id("io.spring.dependency-management") version "1.1.7"
}

group = "com.ecommerce"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(17)
	}
}

configurations.compileOnly {
	extendsFrom(configurations.annotationProcessor.get())
}

repositories {
	mavenCentral()
}

extra["springCloudVersion"] = "2024.0.1"
extra["commons-lang3.version"] = "3.22.0"

dependencies {
	// --- Web / JPA / Validation ---
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-web")
	implementation("org.springframework.boot:spring-boot-starter-validation")

	// --- Security ---
	implementation("org.springframework.boot:spring-boot-starter-security")

	// --- Eureka client ---
	implementation("org.springframework.cloud:spring-cloud-starter-netflix-eureka-client")

	// --- JWT ---
	implementation("io.jsonwebtoken:jjwt-api:0.13.0")
	runtimeOnly("io.jsonwebtoken:jjwt-impl:0.13.0")
	runtimeOnly("io.jsonwebtoken:jjwt-jackson:0.13.0")

	// --- H2 for local dev / tests ---
	runtimeOnly("com.h2database:h2")

	// --- Lombok (compileOnly inherits from annotationProcessor) ---
	annotationProcessor("org.projectlombok:lombok")
	testAnnotationProcessor("org.projectlombok:lombok")

	// --- Testing ---
	testImplementation("org.springframework.boot:spring-boot-starter-test")
	testImplementation("org.springframework.security:spring-security-test")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")

	// --- OpenAPI / Swagger UI ---
	implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.8.14")

	implementation("com.bucket4j:bucket4j_jdk17-core:8.14.0")
}

dependencyManagement {
	imports {
		mavenBom("org.springframework.cloud:spring-cloud-dependencies:${property("springCloudVersion")}")
	}
}

tasks.withType<Test> {
	useJUnitPlatform()
}
