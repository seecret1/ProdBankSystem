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
    api("jakarta.validation:jakarta.validation-api:3.1.1")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-starter-validation")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
    useJUnitPlatform()
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])

            pom {
                name.set(project.name)
                description.set("Shared notification contracts for ProdBankSystem")
            }
        }
    }

    val nexusUrl = System.getenv("NEXUS_URL")
    val nexusUser = System.getenv("NEXUS_USERNAME")
    val nexusPassword = System.getenv("NEXUS_PASSWORD")

    repositories {
        if (!nexusUrl.isNullOrBlank()) {
            maven {
                name = "nexus"
                url = uri(nexusUrl)
                isAllowInsecureProtocol = true
                credentials {
                    username = nexusUser
                    password = nexusPassword
                }
            }
        }
    }
}
