plugins {
    `kotlin-dsl`
}

group = "com.techullurgy.howzapp.ktcbuild"

dependencies {
    // Plugins the module plugin applies by id. Versions come from the shared libs.versions.toml.
    implementation(libs.gradle.plugin.kotlin)
    implementation(libs.gradle.plugin.kotlin.serialization)
    implementation(libs.gradle.plugin.compose.compiler)
    implementation(libs.gradle.plugin.compose)
    implementation(libs.gradle.plugin.android)
    implementation(libs.gradle.plugin.ksp)
    implementation(libs.gradle.plugin.room3)
    implementation(libs.gradle.plugin.koin.compiler)
    implementation(libs.gradle.plugin.mokkery)

    // module.yaml / project.yaml parsing
    implementation("org.yaml:snakeyaml:2.4")
}

gradlePlugin {
    plugins {
        register("howzappModule") {
            id = "howzapp.module"
            implementationClass = "com.techullurgy.ktcbuild.HowzappModulePlugin"
        }
    }
}
