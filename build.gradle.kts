plugins {
    kotlin("jvm") version "2.0.20"
    kotlin("plugin.spring") version "2.0.20"
    id("org.springframework.boot") version "3.1.5"
    id("io.spring.dependency-management") version "1.1.4"
}

group = "org.deblock"
version = "0.0.1-SNAPSHOT"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

repositories {
    mavenCentral()
}

val wiremockVersion = "3.9.2"
val wiremock: Configuration by configurations.creating

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    
    testImplementation("org.springframework.boot:spring-boot-starter-test") {
        exclude(group = "org.junit.vintage", module = "junit-vintage-engine")
    }
    testImplementation("org.wiremock:wiremock-standalone:$wiremockVersion")
    wiremock("org.wiremock:wiremock-standalone:$wiremockVersion")
}

tasks.register<JavaExec>("wiremock") {
    group = "application"
    description = "Serves stub CrazyAir and ToughJet APIs from local/wiremock on port 8089"
    classpath = wiremock
    mainClass.set("wiremock.Run")
    args("--port", "8089", "--root-dir", "local/wiremock")
}

tasks.withType<Test> {
    useJUnitPlatform()
    systemProperty("user.timezone", "Europe/Paris")
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile> {
    compilerOptions {
        freeCompilerArgs.addAll("-Xjsr305=strict")
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    }
}
