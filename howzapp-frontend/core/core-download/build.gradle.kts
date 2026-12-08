plugins {
    id("howzapp.kmp-library")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.core.download"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            api(libs.androidx.startup.runtime)
            api(libs.androidx.core.ktx)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
