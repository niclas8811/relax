plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ktor)
    alias(libs.plugins.kotlinter)
}

dependencies {
    // Keep transitive runtime dependencies on versions with security fixes.
    implementation(platform(libs.jackson.bom))
    implementation(platform(libs.opentelemetry.bom))

    implementation(libs.kotlin.logging)
    implementation(libs.bundles.ktor.server)
    implementation(libs.bundles.ktor.client)
    implementation(libs.bundles.koog)

    compileOnly(libs.logback)
    runtimeOnly(libs.logback)
    testImplementation(libs.logback)

    testImplementation(libs.bundles.test)
    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        freeCompilerArgs.addAll("-Xjsr305=strict")
    }
}

application {
    mainClass.set("nu.relax.ApplicationKt")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

tasks.shadowJar {
    mergeServiceFiles()
    isZip64 = true
    duplicatesStrategy = DuplicatesStrategy.INCLUDE
}
