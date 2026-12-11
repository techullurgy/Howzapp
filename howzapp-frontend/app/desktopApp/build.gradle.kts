import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id("howzapp.jvm-desktop-app")
    id("howzapp.compose")
}

compose.desktop {
    application {
        mainClass = "com.techullurgy.howzapp.MainKt"
        nativeDistributions {
            // packageMsi (Windows), packageDmg (macOS), packageDeb (Linux): each only runs on its own OS.
            targetFormats(TargetFormat.Msi, TargetFormat.Dmg, TargetFormat.Deb)
            includeAllModules = true // full JDK runtime image: no missing-module surprises at startup
            packageName = "Howzapp"
            packageVersion = "1.0.0"
            vendor = "Techullurgy"
            description = "Howzapp desktop app"
            windows { menuGroup = "Howzapp"; iconFile.set(project.file("packaging/app_icon.ico")) }
            linux { iconFile.set(project.file("packaging/app_icon.png")) }
            macOS { iconFile.set(project.file("packaging/app_icon.png")) }
        }
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.compose.preview)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.logback.classic)
}
