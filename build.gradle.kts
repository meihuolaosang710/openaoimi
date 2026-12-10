plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.baselineprofile) apply false
    alias(libs.plugins.ktlint) apply false
}

subprojects {
    plugins.withId("com.android.library") {
        apply(plugin = "org.jlleitschuh.gradle.ktlint")
        extensions.configure<org.jlleitschuh.gradle.ktlint.KtlintExtension>("ktlint") {
            filter {
                exclude("**/*.kts")
                exclude("**/thirdparty/**")
            }
        }
        dependencies {
            add("testImplementation", "junit:junit:4.13.2")
            
            add("testImplementation", "org.json:json:20240303")
        }
    }

    plugins.withId("com.android.test") {
        apply(plugin = "org.jlleitschuh.gradle.ktlint")
        extensions.configure<org.jlleitschuh.gradle.ktlint.KtlintExtension>("ktlint") {
            filter {
                exclude("**/*.kts")
            }
        }
    }
}
