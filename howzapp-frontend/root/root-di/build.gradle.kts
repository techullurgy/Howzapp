plugins {
    id("howzapp.kmp-library")
    id("howzapp.koin")
}

extra["howzapp.namespace"] = "com.techullurgy.howzapp.root.di"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.koin.core)
            api(libs.koin.annotations)
            api(project(":users-di"))
            api(project(":users-domain-api"))
            api(project(":auth-di"))
            api(project(":auth-domain-api"))
            api(project(":profile-di"))
            api(project(":chats-di"))
            api(project(":chats-domain-api"))
            api(project(":status-di"))
            api(project(":status-domain-api"))
            api(project(":root-database"))
            api(project(":base-network"))
            api(project(":base-session"))
            api(project(":infra-sync-impl"))
            api(libs.kotlinx.coroutines.core)
        }
    }
}
