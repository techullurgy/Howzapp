plugins {
    `kotlin-dsl`
}

group = "com.techullurgy.howzapp.build"

dependencies {
    // Gradle plugins the convention plugins apply by id. Their versions come from the shared libs.versions.toml.
    implementation(libs.gradle.plugin.kotlin)
    implementation(libs.gradle.plugin.kotlin.serialization)
    implementation(libs.gradle.plugin.kotlin.allopen)
    implementation(libs.gradle.plugin.compose.compiler)
    implementation(libs.gradle.plugin.compose)
    implementation(libs.gradle.plugin.android)
    implementation(libs.gradle.plugin.ksp)
    implementation(libs.gradle.plugin.room3)
    implementation(libs.gradle.plugin.koin.compiler)
    implementation(libs.gradle.plugin.mokkery)
    implementation(libs.gradle.plugin.spring.boot)
    implementation(libs.gradle.plugin.shadow)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "howzapp.kmp-library"
            implementationClass = "com.techullurgy.howzapp.build.KmpLibraryPlugin"
        }
        register("iosApp") {
            id = "howzapp.ios-app"
            implementationClass = "com.techullurgy.howzapp.build.IosAppPlugin"
        }
        register("compose") {
            id = "howzapp.compose"
            implementationClass = "com.techullurgy.howzapp.build.ComposePlugin"
        }
        register("koin") {
            id = "howzapp.koin"
            implementationClass = "com.techullurgy.howzapp.build.KoinPlugin"
        }
        register("mokkery") {
            id = "howzapp.mokkery"
            implementationClass = "com.techullurgy.howzapp.build.MokkeryPlugin"
        }
        register("composeUiTest") {
            id = "howzapp.compose-uitest"
            implementationClass = "com.techullurgy.howzapp.build.ComposeUiTestPlugin"
        }
        register("room") {
            id = "howzapp.room"
            implementationClass = "com.techullurgy.howzapp.build.RoomPlugin"
        }
        register("kotlinSerialization") {
            id = "howzapp.kotlin-serialization"
            implementationClass = "com.techullurgy.howzapp.build.KotlinSerializationPlugin"
        }
        register("androidApp") {
            id = "howzapp.android-app"
            implementationClass = "com.techullurgy.howzapp.build.AndroidAppPlugin"
        }
        register("jvmApp") {
            id = "howzapp.jvm-app"
            implementationClass = "com.techullurgy.howzapp.build.JvmAppPlugin"
        }
        register("jvmDesktopApp") {
            id = "howzapp.jvm-desktop-app"
            implementationClass = "com.techullurgy.howzapp.build.JvmDesktopAppPlugin"
        }
        register("springLibrary") {
            id = "howzapp.spring-library"
            implementationClass = "com.techullurgy.howzapp.build.SpringLibraryPlugin"
        }
        register("springApp") {
            id = "howzapp.spring-app"
            implementationClass = "com.techullurgy.howzapp.build.SpringAppPlugin"
        }
    }
}
