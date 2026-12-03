// foundation-sdui-contract: the SDUI contract for Spring services — the spec (copied from the package by
// `syncSpec`), its rules (validation and rebase, languages, which release an app gets), the signed envelope
// (Signer, SduiEnvelopes), the error type (SduiException, SduiFault), the operations without paths
// (SduiOperation, RouteMap), the SpecContract bean (autoconfig) and, as test fixtures, the server conformance kit.
// Spring and Jackson are compileOnly: their versions are the service's. The rules stay pure functions
// (ContractPackagesTest: Spring only in config/ and exception/).
// Only Jackson 2 and the JSON Schema validator.
// foundation-sdui builds on it; anything else that must read or check SDUI JSON (a batch, a tool, a test) can
// use it alone.
// A standalone build: `./gradlew build publishToMavenLocal`.
plugins {
    `java-library`
    `java-test-fixtures`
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
    // the versions the services use (Spring, Jackson, JUnit, AssertJ); never bundled
    imports { mavenBom("org.springframework.boot:spring-boot-dependencies:3.3.13") }
}

dependencies {
    // the service's: Spring Boot brings both
    compileOnly("com.fasterxml.jackson.core:jackson-databind")
    compileOnly("org.springframework:spring-web")
    compileOnly("org.springframework.boot:spring-boot-autoconfigure")
    implementation("com.networknt:json-schema-validator:1.4.1")
    // the server conformance kit (src/testFixtures): JUnit 5 suites over HTTP (java.net.http), no Spring;
    // a service takes it with testImplementation(testFixtures("com.fajekrina.sduir:foundation-sdui-contract:<version>"))
    testFixturesApi("org.junit.jupiter:junit-jupiter-api")
    testFixturesCompileOnly("com.fasterxml.jackson.core:jackson-databind")
    testFixturesApi("org.assertj:assertj-core")
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("com.fasterxml.jackson.core:jackson-databind")
    testImplementation("org.springframework:spring-web")
    testImplementation("org.springframework.boot:spring-boot-autoconfigure")
    testImplementation("org.springframework.boot:spring-boot-test")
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

// The contract is the package's spec. `./gradlew syncSpec` copies it from ../../package/spec into this repo,
// so the repo builds on its own: the schema, bounds and content into the jar (src/main/resources), the
// operations, the fixtures and the shared cases for the tests (src/test/resources). SpecSyncTest fails when
// a package checked out next to this repo differs from the copy.
val packageSpec = file("../../package/spec")
tasks.register("syncSpec") {
    doLast {
        copy {
            from(packageSpec) { include("sdui.schema.json", "bounds.json", "content.json") }
            into(layout.projectDirectory.dir("src/main/resources/sdui-r/spec"))
        }
        delete(layout.projectDirectory.dir("src/test/resources/sdui-r/spec"))
        copy {
            from(packageSpec) { include("operations.json", "fixtures/**") }
            into(layout.projectDirectory.dir("src/test/resources/sdui-r/spec"))
        }
    }
}
