$features = @("setup", "auth", "dashboard", "profiles", "policies", "devices", "schedules", "activity", "settings")
$domains = @("profile", "policy", "schedule", "activity", "health")

# Create feature modules
foreach ($f in $features) {
    $dir = "feature/$f"
    New-Item -ItemType Directory -Force -Path $dir | Out-Null
    $pkg = "com.vibedevs3.netnest.feature.$f"
    $pkgPath = $pkg -replace '\.', '/'
    New-Item -ItemType Directory -Force -Path "$dir/src/main/java/$pkgPath" | Out-Null
    New-Item -ItemType Directory -Force -Path "$dir/src/test/java/$pkgPath" | Out-Null
    
    $content = @"
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
}

android {
    namespace = "$pkg"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:ui"))
    
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    
    testImplementation(libs.junit)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.test.runner)
}
"@
    Set-Content -Path "$dir/build.gradle.kts" -Value $content
}

# Create domain/data modules
foreach ($d in $domains) {
    # Domain
    $dirDom = "domain/$d"
    New-Item -ItemType Directory -Force -Path $dirDom | Out-Null
    $pkgDom = "com.vibedevs3.netnest.domain.$d"
    $pkgPathDom = $pkgDom -replace '\.', '/'
    New-Item -ItemType Directory -Force -Path "$dirDom/src/main/java/$pkgPathDom" | Out-Null
    New-Item -ItemType Directory -Force -Path "$dirDom/src/test/java/$pkgPathDom" | Out-Null
    
    $contentDom = @"
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "$pkgDom"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(libs.kotlinx.coroutines.core)
    
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.test.runner)
}
"@
    Set-Content -Path "$dirDom/build.gradle.kts" -Value $contentDom

    # Data
    $dirDat = "data/$d"
    New-Item -ItemType Directory -Force -Path $dirDat | Out-Null
    $pkgDat = "com.vibedevs3.netnest.data.$d"
    $pkgPathDat = $pkgDat -replace '\.', '/'
    New-Item -ItemType Directory -Force -Path "$dirDat/src/main/java/$pkgPathDat" | Out-Null
    New-Item -ItemType Directory -Force -Path "$dirDat/src/test/java/$pkgPathDat" | Out-Null
    
    $contentDat = @"
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
}

android {
    namespace = "$pkgDat"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:network"))
    implementation(project(":core:database"))
    implementation(project(":$dirDom"))
    
    implementation(libs.retrofit)
    implementation(libs.kotlinx.serialization.json)
    
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.test.runner)
}
"@
    Set-Content -Path "$dirDat/build.gradle.kts" -Value $contentDat
}
