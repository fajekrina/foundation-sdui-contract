// foundation-sdui-contract: the SDUI contract without any framework — the spec (copied from the package by
// `syncSpec`), its validator (SpecContract), the error type (SduiProblem), the JSON rules (SduiJson), the
// signed envelope check (SduiEnvelopes) and the request names a document calls (SduiNames).
// Only Jackson 2 and the JSON Schema validator.
// foundation-sdui builds on it; anything else that must read or check SDUI JSON (a batch, a tool, a test) can
// use it alone.
// A standalone build: `./gradlew build publishToMavenLocal`.
plugins {
    `java-library`
    `maven-publish`
    id("io.spring.dependency-management") version "1.1.7"
}

group = "com.fajekrina.sduir"
version = findProperty("version") as String

java {
    toolchain { languageVersion = JavaLanguageVersion.of(17) }
    withSourcesJar()
}

repositories {
    mavenCentral()
}

dependencyManagement {
    // only for aligned versions (Jackson, JUnit, AssertJ): the same BOM the services use, nothing of Spring is used
    imports { mavenBom("org.springframework.boot:spring-boot-dependencies:3.3.13") }
}

dependencies {
    api("com.fasterxml.jackson.core:jackson-databind")
    implementation("com.networknt:json-schema-validator:1.4.1")
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.assertj:assertj-core")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile> { options.encoding = "UTF-8"; options.compilerArgs.add("-parameters") }
tasks.withType<Test> { useJUnitPlatform() }

publishing {
    publications {
        create<MavenPublication>("library") {
            from(components["java"])
            // the versions the BOM resolves, written into the published metadata
            versionMapping { allVariants { fromResolutionResult() } }
        }
    }
}

// the contract is the package's spec: `./gradlew syncSpec` copies it from ../../package/spec;
// ContractTest fails when the copy and the package differ.
tasks.register<Copy>("syncSpec") {
    from(file("../../package/spec")) { include("sdui.schema.json", "bounds.json", "content.json") }
    into(layout.projectDirectory.dir("src/main/resources/sdui-r/spec"))
}
