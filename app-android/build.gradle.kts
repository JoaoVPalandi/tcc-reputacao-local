// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

// Evita bloqueios de OneDrive/ReparsePoint e caminhos com acento em qualquer PC
allprojects {
    layout.buildDirectory.set(
        file("${System.getProperty("java.io.tmpdir")}/tcc_reputacao_android_build/${project.name}")
    )
}