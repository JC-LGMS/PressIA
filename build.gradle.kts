// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
// Top-level build file for PressIA
plugins {
    // AGP 9.5.1 : Kotlin intégré (KGP 2.2.10) — comme Etwow. Ne jamais appliquer
    // `org.jetbrains.kotlin.android`, AGP fournit le compilateur Kotlin.
    id("com.android.application") version "9.5.1" apply false
    // Compose et sérialisation suivent la version du KGP. AGP 9.5 en apporte 2.2.10 par défaut,
    // mais KSP refuse le Kotlin intégré avant la 2.3.1 (« Using kotlin.sourceSets DSL ... is not
    // allowed ») : KSP 2.3.x exige KGP ≥ 2.3.20, d'où ces deux plugins en 2.4.20 (le KGP qu'AGP
    // 9.6 prend par défaut). AGP 9.5 accepte tout KGP ≥ 2.2.10.
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.20" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.4.20" apply false
    // KSP 2.3+ : versions découplées de Kotlin, et seul mode compatible avec le Kotlin intégré.
    id("com.google.devtools.ksp") version "2.3.15" apply false
}
