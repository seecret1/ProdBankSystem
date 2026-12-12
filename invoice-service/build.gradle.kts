import org.springframework.boot.gradle.tasks.run.BootRun

val versions = mapOf(
	"mapstructVersion" to "1.5.5.Final",
	"commonVersion" to "1.0.0-SNAPSHOT",
	"springdocOpenapiStarterWebmvcUiVersion" to "2.8.17",
	"logbackClassicVersion" to "1.5.18",
	"hibernateVersion" to "6.5.2.Final",
	"feignMicrometerVersion" to "13.6"
)

plugins {
	java
	id("org.springframework.boot") version "3.5.8"
	id("io.spring.dependency-management") version "1.1.7"
	id("com.axelixlabs.axelix") version "1.3.1"
}

group = "com.github.seecret1"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(17)
	}
}

repositories {
	mavenCentral()
	mavenLocal()
}

dependencyManagement {
	imports {
		mavenBom("org.springframework.cloud:spring-cloud-dependencies:2025.0.0")
		mavenBom("io.opentelemetry.instrumentation:opentelemetry-instrumentation-bom:2.15.0")
	}
}

dependencies {
	implementation("com.github.seecret1:common:${versions["commonVersion"]}@jar")
	implementation("com.github.seecret1:jwt-common:${versions["commonVersion"]}")
	implementation("com.github.seecret1:kafka-common:${versions["commonVersion"]}")
	implementation("com.github.seecret1:notification-rabbit-client:${versions["commonVersion"]}")

	implementation("io.micrometer:micrometer-registry-prometheus")

	implementation("org.springframework.boot:spring-boot-starter")
	implementation("org.springframework.boot:spring-boot-starter-web")
	implementation("org.springframework.boot:spring-boot-starter-aop")
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")

	implementation("com.github.seecret1:cache-fallback-starter:1.0.0-SNAPSHOT")

	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("com.axelixlabs:axelix-spring-boot-3-starter:1.3.1")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:${versions["springdocOpenapiStarterWebmvcUiVersion"]}")

	implementation("io.github.openfeign:feign-micrometer:${versions["feignMicrometerVersion"]}")
	implementation("org.springframework.cloud:spring-cloud-starter-openfeign")
	// Spring Cloud Config client and Eureka client
	implementation("org.springframework.cloud:spring-cloud-starter-config")
	implementation("org.springframework.cloud:spring-cloud-starter-netflix-eureka-client")

	compileOnly("org.mapstruct:mapstruct:${versions["mapstructVersion"]}")
	annotationProcessor("org.mapstruct:mapstruct-processor:${versions["mapstructVersion"]}")

	implementation("ch.qos.logback:logback-classic:${versions["logbackClassicVersion"]}")
	implementation("org.springframework.kafka:spring-kafka")
	testImplementation("org.springframework.kafka:spring-kafka-test")

	compileOnly("org.projectlombok:lombok")
	annotationProcessor("org.projectlombok:lombok")
	testCompileOnly("org.projectlombok:lombok")
	testAnnotationProcessor("org.projectlombok:lombok")

	implementation("org.postgresql:postgresql")
	implementation("org.flywaydb:flyway-database-postgresql")
	runtimeOnly("com.h2database:h2")
	implementation("org.hibernate.orm:hibernate-core:${versions["hibernateVersion"]}")
	implementation("org.hibernate.orm:hibernate-envers:${versions["hibernateVersion"]}")

	testImplementation("org.springframework.boot:spring-boot-starter-test")
	testImplementation("org.springframework.security:spring-security-test")
	testImplementation("org.assertj:assertj-core")
	testImplementation("org.mockito:mockito-core")
	testImplementation("com.h2database:h2")
	testImplementation("org.testcontainers:junit-jupiter:1.19.8")
	testImplementation("org.testcontainers:postgresql:1.19.8")
	testImplementation("org.testcontainers:kafka:1.19.8")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
	useJUnitPlatform()
}

tasks.register<BootRun>("bootRunDev") {
	group = "application"
	description = "Runs invoice-service with the dev profile"
	classpath = sourceSets["main"].runtimeClasspath
	mainClass.set("com.github.seecret1.invoice_service.InvoiceServiceApplication")
	systemProperty("spring.profiles.active", "dev")
}


/*
──────────────────────────────────────────────────────
============== Resolve NEXUS credentials =============
──────────────────────────────────────────────────────
*/

file(".env").takeIf { it.exists() }?.readLines()?.forEach {
	val (k, v) = it.split("=", limit = 2)
	System.setProperty(k.trim(), v.trim())
	logger.lifecycle("Loaded env property: ${k.trim()}")
}

val nexusUrl = System.getenv("NEXUS_URL") ?: System.getProperty("NEXUS_URL")
val nexusUser = System.getenv("NEXUS_USERNAME") ?: System.getProperty("NEXUS_USERNAME")
val nexusPassword = System.getenv("NEXUS_PASSWORD") ?: System.getProperty("NEXUS_PASSWORD")

if (nexusUrl.isNullOrBlank() || nexusUser.isNullOrBlank() || nexusPassword.isNullOrBlank()) {
	throw GradleException(
		"NEXUS_URL or NEXUS_USER or NEXUS_PASSWORD not set. " +
				"Please create a .env file with these properties or set environment variables."
	)
}

repositories {
	mavenCentral()
	maven {
		url = uri(nexusUrl)
		isAllowInsecureProtocol = true
		credentials {
			username = nexusUser
			password = nexusPassword
		}
	}
}
