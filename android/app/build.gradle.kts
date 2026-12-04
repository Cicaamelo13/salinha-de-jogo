plugins {
    id("com.android.application")
}

// O endereço do site e a versão vêm do GitHub Actions (veja .github/workflows/android.yml)
val salinhaUrl = (findProperty("salinhaUrl") as String?) ?: "https://cicaamelo13.github.io/salinha-de-jogo/"
val versao = ((findProperty("versao") as String?) ?: "1").toInt()

android {
    namespace = "io.github.salinha.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.salinha.app"
        minSdk = 26
        targetSdk = 35
        versionCode = versao
        versionName = "1.0.$versao"
        resValue("string", "salinha_url", salinhaUrl)
    }

    signingConfigs {
        create("salinha") {
            // chave só pra instalar e atualizar o app fora da Play Store
            storeFile = file("../salinha.jks")
            storePassword = "salinha-de-jogo"
            keyAlias = "salinha"
            keyPassword = "salinha-de-jogo"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("salinha")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.webkit:webkit:1.12.1")
}
