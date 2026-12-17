// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
// Les imports d'un script sont compilés comme ceux d'un fichier Kotlin : en tête, avant `plugins`.
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Properties

plugins {
    id("com.android.application")
    // Kotlin est **intégré à AGP** depuis la 9.0 (KGP 2.2.10) : appliquer
    // `org.jetbrains.kotlin.android` échoue (« Cannot add extension with name 'kotlin' »).
    // Le plugin Compose reste nécessaire, à la version du KGP apporté par AGP.
    id("org.jetbrains.kotlin.plugin.compose")
    // Indispensable : sans lui aucun @Serializable n'a de serializer généré et les appels
    // Retrofit (Feedly, Inoreader) échouent au runtime avec « Serializer not found ».
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

/*
 * Version automatique (voir AGENTS.md, « Version et journal des modifications »).
 *
 * L'empreinte des sources de l'application (`src/main` + ce script) est comparée à celle
 * enregistrée dans `version.properties` : si elle a changé, la version mineure (1.x) et
 * `versionCode` sont incrémentés **avant** la lecture par `defaultConfig`.
 *
 * Un incrément = une **évolution terminée**, pas une compilation. Pendant qu'on travaille on
 * recompile plusieurs fois (corriger, rebuilder, revérifier) : la version ne doit avancer
 * qu'une fois. Le signal est le commit — `version.properties` est le seul fichier qui porte la
 * version, donc **tant que ce fichier n'est pas commité, le bump en cours est celui de
 * l'évolution en cours** et on ne l'incrémente plus. Après le commit, le fichier redevient
 * propre et la modification suivante ouvre la version suivante.
 *
 * L'empreinte est en revanche réécrite **à chaque** build, même sans incrément : le fichier
 * commité doit décrire exactement les sources commitées, sinon le build suivant prendrait le
 * travail déjà livré pour une nouvelle modification et incrémenterait à tort.
 */
val versionFile = rootProject.file("version.properties")
val versionProps = Properties().apply {
    if (versionFile.exists()) versionFile.inputStream().use { load(it) }
}

/**
 * `local.properties` (gitignoré) : Gradle ne le charge pas lui-même — seul AGP y lit
 * `sdk.dir`. `findProperty` l'ignorait donc, et les identifiants OAuth qu'on y mettait ne
 * servaient à rien. Il passe en première source, avant `gradle.properties` et l'environnement.
 */
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun localProp(name: String): String? =
    localProps.getProperty(name) ?: project.findProperty(name)?.toString() ?: System.getenv(name)

/** `version.properties` porte-t-il un incrément non commité (évolution en cours) ? */
fun versionFileIsDirty(): Boolean = try {
    val proc = ProcessBuilder("git", "diff", "--quiet", "HEAD", "--", versionFile.name)
        .directory(rootDir)
        .redirectErrorStream(true)
        .start()
    // Vider la sortie avant d'attendre : un tampon plein bloquerait le processus.
    proc.inputStream.readBytes()
    proc.waitFor() == 1
} catch (e: Exception) {
    // Pas de git (ou pas de dépôt) : on retombe sur l'ancien comportement, un incrément par
    // modification constatée.
    false
}
val sourceHash = run {
    val md = MessageDigest.getInstance("SHA-256")
    val base = projectDir
    fileTree(base) {
        include("src/main/**")
        include("build.gradle.kts")
    }.files.sortedBy { it.relativeTo(base).path }.forEach { f ->
        md.update(f.relativeTo(base).path.toByteArray(Charsets.UTF_8))
        md.update(0.toByte())
        md.update(f.readBytes())
        md.update(0.toByte())
    }
    md.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
}
val storedSourceHash = versionProps.getProperty("sourceHash", "")
var appVersionCode = versionProps.getProperty("versionCode", "1").toIntOrNull() ?: 1
var appVersionName = versionProps.getProperty("versionName", "1.0.0")
val sourcesChanged = storedSourceHash.isNotBlank() && storedSourceHash != sourceHash
if (sourcesChanged) {
    if (versionFileIsDirty()) {
        // Évolution en cours : la version a déjà été incrémentée pour ce travail, on la garde.
        logger.lifecycle(
            "PressIA : sources modifiées, version $appVersionName ($appVersionCode) conservée " +
                "(incrément en attente de commit)"
        )
    } else {
        appVersionCode += 1
        val parts = appVersionName.split(".").map { it.toIntOrNull() ?: 0 }.toMutableList()
        while (parts.size < 2) parts += 0
        // Version mineure seule, deux composants : 1.0.53 → 1.1, puis 1.2, 1.3…
        parts[1] += 1
        appVersionName = parts.take(2).joinToString(".")
        logger.lifecycle("PressIA : modification terminée, nouvelle version $appVersionName ($appVersionCode)")
    }
}
if (storedSourceHash != sourceHash || versionProps.getProperty("versionName") != appVersionName) {
    versionFile.writeText(
        "versionCode=$appVersionCode\nversionName=$appVersionName\nsourceHash=$sourceHash\n",
        Charsets.UTF_8
    )
}

android {
    namespace = "com.pressia"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.pressia"
        minSdk = 26
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // OAuth placeholders - surchargeables via local.properties ou variables d'env.
        // Utiles seulement au flux OAuth générique (Inoreader via OAuthWebViewScreen).
        // Feedly : https://feedly.com/v3/auth/dev - renseignez FEEDLY_CLIENT_ID / FEEDLY_CLIENT_SECRET
        // uniquement si vous passez par ce flux ; la connexion Feedly normale (FeedlySignInScreen :
        // page officielle intégrée, jeton de session récupéré) utilise le client_id=feedly public.
        // Inoreader : https://www.inoreader.com/developers/register-app
        //
        // Identifiants Inoreader par défaut : ceux de l'extension officielle du navigateur
        // (Inoreader Browser Extension, « Innologica »), identiques dans tous ses bundles :
        //   APP_ID  = 1000001524
        //   APP_KEY = uxILTlPQilTphfcf4xwBEspL_0EDaUZL
        // Ils sont publics par construction (l'extension est du JavaScript côté client) et
        // servent d'« authentification applicative » : l'API les exige sur CHAQUE appel,
        // à côté de l'authentification utilisateur. Sans eux, Inoreader répond 403.
        // Un compte de l'application (identifiants déclarés par le développeur) reste
        // prioritaire : renseignez INOREADER_APP_ID / INOREADER_APP_KEY dans
        // local.properties ou l'environnement pour le remplacer.
        buildConfigField("String", "FEEDLY_CLIENT_ID", "\"${localProp("FEEDLY_CLIENT_ID") ?: ""}\"")
        buildConfigField("String", "FEEDLY_CLIENT_SECRET", "\"${localProp("FEEDLY_CLIENT_SECRET") ?: ""}\"")
        buildConfigField("String", "FEEDLY_REDIRECT_URI", "\"pressia://oauth/feedly\"")
        buildConfigField("String", "INOREADER_APP_ID", "\"${localProp("INOREADER_APP_ID") ?: "1000001524"}\"")
        buildConfigField("String", "INOREADER_APP_KEY", "\"${localProp("INOREADER_APP_KEY") ?: "uxILTlPQilTphfcf4xwBEspL_0EDaUZL"}\"")
        buildConfigField("String", "INOREADER_REDIRECT_URI", "\"pressia://oauth/inoreader\"")
        val buildTime = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        buildConfigField("String", "BUILD_TIME", "\"$buildTime\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            // Le rétrécisseur de ressources ne garde que ce que le code référence nommément :
            // rien ici n'est chargé par son nom (aucun getIdentifier, cf. lint NotShrinkingResources).
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    lint {
        // Règle Compose récente qui signale chaque ctx.getString des composables : la langue
        // passe par AppLanguage et un changement recrée l'activité, pas par stringResource seul.
        disable += "LocalContextGetResourceValueCall"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // `kotlinOptions { jvmTarget }` a disparu avec le Kotlin intégré : `jvmTarget` suit
    // désormais `compileOptions.targetCompatibility` (17).
    // Nommage personnalisé des APK : PressIA-<version>-<type>-<date>.apk
    // Une tâche **par variante** : copier l'APK de l'autre variante (resté d'un build antérieur)
    // le nommait avec la version courante — un APK qui ne contenait donc pas ce code, par
    // exemple après un build release suivi d'un build debug qui incrémente la version.
    fun registerRenameTask(taskName: String, variant: String, apk: String) {
        tasks.register(taskName) {
            group = "build"
            description = "Renomme l'APK $variant en PressIA-<version>-$variant-<date>.apk"
            // `finalizedBy` s'exécute aussi après un échec : sans ce garde-fou, l'APK de la
            // compilation précédente était recopié sous le numéro de la version cassée.
            onlyIf { tasks.named("assemble${variant.replaceFirstChar { it.uppercase() }}").get().state.failure == null }
            doLast {
                val date = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
                val source = layout.buildDirectory.file("outputs/apk/$variant/$apk").get().asFile
                if (source.exists()) {
                    // Copie (et non `renameTo`) : déplacer l'APK hors de son dossier faisait
                    // reconstruire `packageDebug` en incrémental **sans** son fichier de base, et
                    // l'APK produit était tronqué (1,2 Mo au lieu de 20). Une copie laisse
                    // l'original en place, ce dont l'empaquetage incrémental a besoin.
                    source.copyTo(
                        source.parentFile.resolve("PressIA-${appVersionName}-$variant-$date.apk"),
                        overwrite = true
                    )
                }
            }
        }
    }
    registerRenameTask("renameDebugApk", "debug", "app-debug.apk")
    registerRenameTask("renameReleaseApk", "release", "app-release.apk")
    afterEvaluate {
        tasks.named("assembleRelease") { finalizedBy("renameReleaseApk") }
        tasks.named("assembleDebug") { finalizedBy("renameDebugApk") }
    }
}

dependencies {
    // Compose 2026.09.00 (UI 1.12.1, Material3 1.4.0), même BOM qu'Etwow. Compose 1.12 exige
    // `compileSdk 37` **et** AGP 9.1+ : c'est ce qui a levé le plafond du SDK 34.
    val composeBom = platform("androidx.compose:compose-bom:2026.09.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    // Core
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.navigation:navigation-compose:2.10.2")
    implementation("androidx.browser:browser:1.10.0")

    // Compose Material3 : la version vient du BOM (1.4.0)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    // Épinglé : cette bibliothèque n'est plus publiée au-delà de 1.7.8 (elle n'est plus dans le
    // BOM). Ses icônes sont des ImageVector, sans dépendance runtime au reste de Compose.
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.compose.foundation:foundation")
    debugImplementation("androidx.compose.ui:ui-tooling")
    // Tests instrumentés (androidTest) : navigation, retour, sélection, gestes.
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    // Espresso 3.8 : sur l'API 37 de l'émulateur, `InputManager.getInstance()` n'existe plus
    // (NoSuchMethodException, Compose appelle Espresso.onIdle à chaque synchronisation) ; 3.8
    // passe par `getSystemService`. Version alpha assujettie aux tests seulement.
    androidTestImplementation("androidx.test.espresso:espresso-core:3.8.0-alpha04")

    // Room (offline) — 2.8.x : Room 2.7+ est le premier à comprendre KSP2, seul mode supporté
    // par le Kotlin intégré d'AGP 9 (Room 2.6.1 échouait sur les processeurs KSP2).
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.3.0")

    // WorkManager : synchronisation en arrière-plan (réglage « toutes les X heures »)
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    // Session média de la lecture d'article : commandes sur l'écran verrouillé et dans le volet,
    // sans service de premier plan (la lecture ne survit pas à la mort du processus).
    implementation("androidx.media:media:1.7.0")

    // Réseau
    implementation("com.squareup.retrofit2:retrofit:3.0.0")
    implementation("com.squareup.retrofit2:converter-kotlinx-serialization:3.0.0")
    implementation("com.squareup.okhttp3:okhttp:5.5.1")
    implementation("com.squareup.okhttp3:logging-interceptor:5.5.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")

    // Images offline
    implementation("io.coil-kt:coil-compose:2.7.0")
    // SVG : décodeur Coil (corps, favicons) et AndroidSVG pour les miniatures
    implementation("io.coil-kt:coil-svg:2.7.0")
    // coil-svg ne l'expose pas : AndroidSVG pour rasteriser une miniature dans ThumbStore
    implementation("com.caverock:androidsvg-aar:1.4")

    // Contenu article (Readability maison via Jsoup)
    implementation("org.jsoup:jsoup:1.24.1")

    // Tests
    testImplementation("junit:junit:4.13.2")
    // org.json n'existe que comme stub Android dans les tests unitaires JVM : la bibliothèque
    // réelle est nécessaire pour tester le registre de comptes (et la sauvegarde).
    testImplementation("org.json:json:20260814")
}

ksp {
    // Schémas Room exportés : base de référence pour les migrations et leurs tests.
    arg("room.schemaLocation", "$projectDir/schemas")
}
