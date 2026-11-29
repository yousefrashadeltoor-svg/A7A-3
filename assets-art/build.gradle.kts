plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.dayflow.assets.art"
    compileSdk = 37
    defaultConfig { minSdk = 26 }
    // Occasion artwork (licensed illustrations and the designed fallback) lives here, isolated from
    // the season packs so a season update can never alter an occasion illustration.
    sourceSets["main"].res.srcDirs("src/main/res")
}
