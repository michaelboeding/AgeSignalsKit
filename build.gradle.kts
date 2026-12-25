import com.android.build.api.dsl.LibraryExtension

plugins {
    id("com.android.library") version "8.13.2" apply false
    id("com.android.application") version "8.13.2" apply false
    id("org.jetbrains.kotlin.android") version "2.2.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.20" apply false
    `maven-publish`
}

subprojects {
    group = "io.github.michaelboeding"
    version = "0.1.0"

    if (name != "demo") {
        apply(plugin = "com.android.library")
        apply(plugin = "org.jetbrains.kotlin.android")
        apply(plugin = "maven-publish")

        extensions.configure<LibraryExtension> {
            namespace = "io.github.michaelboeding." + project.name.replace("-", ".")
            compileSdk = 36
            defaultConfig { minSdk = 24 }
            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }
            publishing {
                singleVariant("release") { withSourcesJar() }
            }
        }

        extensions.configure<PublishingExtension> {
            repositories {
                maven {
                    name = "distribution"
                    url = rootProject.layout.buildDirectory.dir("maven").get().asFile.toURI()
                }
            }
            val module = project.name
            val library = publications.create<MavenPublication>("release") {
                pom {
                    name.set("AgeAssuranceKit • $module")
                    description.set("Privacy-conscious access to Google Play Age Signals for Android.")
                    url.set("https://github.com/michaelboeding/AgeAssuranceKit-Android")
                    licenses {
                        license {
                            name.set("MIT")
                            url.set("https://opensource.org/license/mit")
                        }
                    }
                }
            }
            afterEvaluate { library.from(components["release"]) }
        }
    }
}
