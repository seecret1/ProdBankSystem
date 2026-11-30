import org.springframework.boot.gradle.tasks.run.BootRun

val versions = mapOf(
	"commonVersion" to "1.0.0-SNAPSHOT"
)

plugins {
	java
	id("org.springframework.boot") version "3.5.8"
	id("io.spring.dependency-management") version "1.1.7"
	id("com.axelixlabs.axelix") version "1.3.1"
}

group = "com.github.seecet1"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(17)
	}
}

repositories {
	mavenCentral()
	mavenLocal()
	maven {
		url = uri(System.getenv("NEXUS_URL") ?: "http://localhost:8081/repository/maven-snapshots")
		isAllowInsecureProtocol = true
		credentials {
			username = System.getenv("NEXUS_USERNAME")
			password = System.getenv("NEXUS_PASSWORD")
		}
	}
}

dependencyManagement {
	imports {
		mavenBom("org.springframework.cloud:spring-cloud-dependencies:2025.0.0")
	}
}

dependencies {
	implementation("com.github.seecret1:kafka-common:${versions["commonVersion"]}")
	implementation("org.springframework.boot:spring-boot-starter")
	implementation("org.springframework.boot:spring-boot-starter-jdbc")

	implementation("org.springframework.kafka:spring-kafka")

	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("io.micrometer:micrometer-registry-prometheus")
	implementation("io.micrometer:micrometer-tracing-bridge-otel")
	implementation("io.opentelemetry:opentelemetry-exporter-otlp")
	implementation("com.axelixlabs:axelix-spring-boot-3-starter:1.3.1")
	implementation("org.springframework.cloud:spring-cloud-starter-config")
	implementation("org.springframework.cloud:spring-cloud-starter-netflix-eureka-client")

	implementation("org.springframework.boot:spring-boot-starter-json")
	implementation("com.fasterxml.jackson.core:jackson-databind")

	compileOnly("org.projectlombok:lombok")
	annotationProcessor("org.projectlombok:lombok")
	testCompileOnly("org.projectlombok:lombok")
	testAnnotationProcessor("org.projectlombok:lombok")

	implementation("org.postgresql:postgresql")

	testImplementation("org.springframework.boot:spring-boot-starter-test")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
	useJUnitPlatform()
}

tasks.register<BootRun>("bootRunDev") {
	group = "application"
	description = "Runs outbox-service with the dev profile"
	classpath = sourceSets["main"].runtimeClasspath
	mainClass.set("com.github.seecet1.outbox_service.OutboxServiceApplication")
	systemProperty("spring.profiles.active", "dev")
}
