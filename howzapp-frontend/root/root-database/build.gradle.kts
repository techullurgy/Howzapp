plugins {
    id("howzapp.kmp-library")
    id("howzapp.koin")
    id("howzapp.kotlin-serialization")
    id("howzapp.room")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.root.database"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.koin.core)
            api(libs.koin.annotations)
            api(libs.kotlinx.serialization.json)
            api(project(":core-database"))
            api(project(":users-db"))
            api(project(":chats-db"))
            api(project(":status-db"))
            api(project(":profile-db"))
            api(libs.androidx.room3.runtime)
            api(libs.androidx.sqlite.bundled)
            api(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
        androidHostTest.dependencies {
            implementation(libs.junit)
            implementation(libs.robolectric)
        }
    }
}
