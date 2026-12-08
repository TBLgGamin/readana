import dev.readana.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.dependencies

/** `readana.hilt`: Dagger Hilt via KSP. Works for both Android and pure-JVM modules. */
class HiltConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            apply(plugin = "com.google.devtools.ksp")
            dependencies {
                "ksp"(libs.findLibrary("hilt-compiler").get())
            }

            // Dagger reads Kotlin metadata with kotlin-metadata-jvm, which only understands metadata
            // up to one minor past its own version (Dagger 2.61 ships 2.3.21). Keep it at the Kotlin
            // compiler's version so a Kotlin bump does not have to wait for a Dagger release.
            val kotlinVersion = libs.findVersion("kotlin").get().requiredVersion
            configurations.configureEach {
                resolutionStrategy.eachDependency {
                    if (requested.group == "org.jetbrains.kotlin" && requested.name == "kotlin-metadata-jvm") {
                        useVersion(kotlinVersion)
                        because("Dagger's bundled kotlin-metadata-jvm cannot read newer Kotlin metadata")
                    }
                }
            }

            // Android modules get the full Hilt runtime + Gradle plugin; JVM modules only Dagger core.
            pluginManager.withPlugin("com.android.base") {
                apply(plugin = "dagger.hilt.android.plugin")
                dependencies {
                    "implementation"(libs.findLibrary("hilt-android").get())
                }
            }
            pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
                dependencies {
                    "implementation"(libs.findLibrary("hilt-core").get())
                }
            }
        }
    }
}
