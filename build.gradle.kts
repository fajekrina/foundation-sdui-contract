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
    imports { mavenBom("org.springframework.boot:spring-boot-dependencies:3.3.13") }
}

dependencies {
    compileOnly("com.fasterxml.jackson.core:jackson-databind")
    compileOnly("org.springframework:spring-web")
    compileOnly("org.springframework.boot:spring-boot-autoconfigure")
    implementation("com.networknt:json-schema-validator:1.4.1")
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
            versionMapping { allVariants { fromResolutionResult() } }
        }
    }
}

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
