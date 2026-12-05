plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}
android {
    namespace = "me.nooteen.app"
    compileSdk = 36
    defaultConfig {
        applicationId = "me.nooteen.app"
        minSdk = 28
        targetSdk = 36
        versionCode = 11
        versionName = "0.11.0-preview"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    flavorDimensions += "edition"
    productFlavors {
        create("standard") { dimension = "edition" }
        create("advanced") { dimension = "edition"; applicationIdSuffix = ".advanced" }
    }
    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    buildFeatures { compose = true }
    testOptions { unitTests.isIncludeAndroidResources = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
kotlin { jvmToolchain(17) }
dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:storage"))
    implementation(project(":design-system"))
    implementation(project(":protection-network"))
    implementation(project(":protection-visual"))
    implementation(project(":protection-audio"))
    implementation(project(":protection-response"))
    implementation(project(":commitment"))
    implementation(project(":accountability"))
    implementation(project(":recovery"))
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.google.ai.edge.litert:litert:1.4.1")
    implementation("com.google.ai.edge.litert:litert-api:1.4.1")
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.ktx)
    implementation(libs.coroutines.core)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    testImplementation(libs.junit)
    testImplementation("org.robolectric:robolectric:4.16.1")
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.runner)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test)
    debugImplementation(libs.compose.test.manifest)
}

tasks.register("exportReleaseDependencies") {
    val output = layout.buildDirectory.file("reports/release-audit/maven-runtime.tsv")
    outputs.file(output)
    outputs.upToDateWhen { false }
    doLast {
        val modules = sortedSetOf<String>()
        for (name in listOf("standardReleaseRuntimeClasspath", "advancedReleaseRuntimeClasspath")) {
            configurations.getByName(name).incoming.resolutionResult.allComponents.forEach { component ->
                val id = component.id as? org.gradle.api.artifacts.component.ModuleComponentIdentifier
                if (id != null) modules.add("${id.group}:${id.module}\t${id.version}")
            }
        }
        check(modules.isNotEmpty())
        output.get().asFile.apply { parentFile.mkdirs(); writeText(modules.joinToString("\n", postfix = "\n")) }
    }
}
