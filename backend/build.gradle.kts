import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    java
    war
    alias(libs.plugins.spring.boot)
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(platform(SpringBootPlugin.BOM_COORDINATES))

    implementation(libs.spring.boot.starter.webmvc)
    implementation(libs.spring.boot.starter.validation)
    implementation(libs.spring.boot.starter.data.jpa)
    implementation(libs.eclipse.link)
    implementation(libs.postgresql)
    implementation("org.springframework.boot:spring-boot-starter-actuator")

    compileOnly(libs.lombok)
    annotationProcessor(platform(SpringBootPlugin.BOM_COORDINATES))
    annotationProcessor(libs.lombok)

    providedRuntime(platform(SpringBootPlugin.BOM_COORDINATES))
    providedRuntime(libs.spring.boot.starter.tomcat)
}

configurations.all {
    exclude(group = "org.springframework.boot", module = "spring-boot-hibernate")
    exclude(group = "org.hibernate.orm")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(libs.versions.java.get())
    }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-parameters")
}

tasks.test {
    useJUnitPlatform()
}

tasks.jar {
    enabled = false
}

val frontendBuild = layout.projectDirectory.dir("../frontend/.output/public")

tasks.processResources {
    from(frontendBuild) {
        into("static")
    }
}

tasks.war {
    archiveFileName = "ROOT.war"
}
