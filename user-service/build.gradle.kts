import org.springframework.boot.gradle.tasks.run.BootRun

val versions = mapOf(
	"mapstructVersion" to "1.5.5.Final",
	"commonVersion" to "1.0.0-SNAPSHOT",
	"springCloudStarterOpenfeign" to "4.1.1",
	"springdocOpenapiStarterWebmvcUiVersion" to "3.0.2",
	"logbackClassicVersion" to "1.5.18",
	"hibernateVersion" to "7.2.0.Final",
	"jsonwebtokenVersion" to "0.12.6",
	"feignMicrometerVersion" to "13.6"
)

plugins {
	java
	id("org.springframework.boot") version "4.0.1"
	id("io.spring.dependency-management") version "1.1.7"
	id("com.axelixlabs.axelix") version "1.3.1"
}

group = "com.github.seecret1"
version = "0.0.1-SNAPSHOT"
description = "user-service"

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
		mavenBom("org.springframework.cloud:spring-cloud-dependencies:2025.1.0")
		mavenBom("io.opentelemetry.instrumentation:opentelemetry-instrumentation-bom:2.15.0")
	}
}

dependencies {
	implementation("com.github.seecret1:common:${versions["commonVersion"]}@jar")

	implementation("io.micrometer:micrometer-registry-prometheus")

	implementation("org.springframework.boot:spring-boot-starter")
	implementation("org.springframework.boot:spring-boot-starter-aop:3.5.16")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("com.github.seecret1:cache-fallback-starter:1.0.0-SNAPSHOT")
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-security")
	implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:${versions["springdocOpenapiStarterWebmvcUiVersion"]}")
	implementation("org.springframework.cloud:spring-cloud-starter-openfeign:${versions["springCloudStarterOpenfeign"]}")
	implementation("org.springframework.cloud:spring-cloud-starter-config")
	implementation("org.springframework.cloud:spring-cloud-starter-netflix-eureka-client")

	implementation("com.axelixlabs:axelix-spring-boot-4-starter:1.3.1")

	implementation("io.github.openfeign:feign-micrometer:${versions["feignMicrometerVersion"]}")

	implementation("ch.qos.logback:logback-classic:${versions["logbackClassicVersion"]}")

	compileOnly("org.projectlombok:lombok")
	annotationProcessor("org.projectlombok:lombok")
	testCompileOnly("org.projectlombok:lombok")
	testAnnotationProcessor("org.projectlombok:lombok")

	compileOnly("org.mapstruct:mapstruct:${versions["mapstructVersion"]}")
	annotationProcessor("org.mapstruct:mapstruct-processor:${versions["mapstructVersion"]}")

	implementation("org.postgresql:postgresql")
	implementation("org.flywaydb:flyway-database-postgresql")
	implementation("org.springframework.boot:spring-boot-starter-flyway")
	runtimeOnly("com.h2database:h2")
	implementation("org.hibernate.orm:hibernate-core:${versions["hibernateVersion"]}")
	implementation("org.hibernate.orm:hibernate-envers:${versions["hibernateVersion"]}")

	implementation("io.jsonwebtoken:jjwt-api:${versions["jsonwebtokenVersion"]}")
	runtimeOnly("io.jsonwebtoken:jjwt-impl:${versions["jsonwebtokenVersion"]}")
	runtimeOnly("io.jsonwebtoken:jjwt-jackson:${versions["jsonwebtokenVersion"]}")
	implementation("com.fasterxml.jackson.core:jackson-databind")
	implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310")
	testImplementation("org.springframework.boot:spring-boot-starter-test")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
	useJUnitPlatform()
}

tasks.register<BootRun>("bootRunDev") {
	group = "application"
	description = "Runs user-service with the dev profile"
	classpath = sourceSets["main"].runtimeClasspath
	mainClass.set("com.github.seecret1.userservice.UserServiceApplication")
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
