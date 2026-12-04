import org.gradle.api.publish.maven.MavenPublication

plugins {
    `java-library`
    `maven-publish`
    id("io.spring.dependency-management") version "1.1.7"
}

group = "com.github.seecret1"
version = "1.0.0-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
    withSourcesJar()
}

repositories {
    mavenCentral()
}

dependencyManagement {
    imports {
        mavenBom("org.springframework.boot:spring-boot-dependencies:3.5.8")
    }
}

dependencies {
    api("org.springframework.boot:spring-boot-starter-cache")
    api("org.springframework.boot:spring-boot-starter-data-redis")
    api("com.github.ben-manes.caffeine:caffeine")
    api("io.github.resilience4j:resilience4j-circuitbreaker:2.4.0")

    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")
    annotationProcessor("org.springframework.boot:spring-boot-configuration-processor")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
    useJUnitPlatform()
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }

    val nexusUrl = providers.environmentVariable("NEXUS_URL")
        .orElse(providers.systemProperty("NEXUS_URL"))
        .orNull
    val nexusUsername = providers.environmentVariable("NEXUS_USERNAME")
        .orElse(providers.systemProperty("NEXUS_USERNAME"))
        .orNull
    val nexusPassword = providers.environmentVariable("NEXUS_PASSWORD")
        .orElse(providers.systemProperty("NEXUS_PASSWORD"))
        .orNull

    if (!nexusUrl.isNullOrBlank()) {
        repositories {
            maven {
                name = "nexus"
                url = uri(nexusUrl)
                isAllowInsecureProtocol = nexusUrl.startsWith("http://")
                credentials {
                    username = nexusUsername
                    password = nexusPassword
                }
            }
        }
    }
}
