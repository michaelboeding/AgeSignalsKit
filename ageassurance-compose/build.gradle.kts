plugins { id("org.jetbrains.kotlin.plugin.compose") }

android { buildFeatures { compose = true } }

dependencies {
    api("androidx.compose.material3:material3:1.4.0")
}
