// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    // AGP applies its built-in Kotlin support, this only sets the Kotlin version it uses
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.google.services) apply false
}
