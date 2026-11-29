plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.dayflow.assets.seasons"
    compileSdk = 37
    defaultConfig { minSdk = 26 }
    // Decoration artwork lives in res/drawable-season-<season>/ as vector XML, one directory per
    // season pack, which is what makes per-pack isolation hashable by the build script.
    sourceSets["main"].res.srcDirs(
        "src/main/res",
        "src/main/res-season-packs",
    )
}
