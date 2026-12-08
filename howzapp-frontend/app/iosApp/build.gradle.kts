plugins {
    id("howzapp.ios-app")
    id("howzapp.compose")
}

kotlin {
    sourceSets {
        iosMain.dependencies {
            implementation(project(":shared"))
            implementation(libs.compose.ui.asProvider())
        }
    }
}
