// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Garde-fou de la règle « tout texte français a sa traduction » : un littéral accentué passé
 * directement à un composable (`Text`, `Icon`, `AsyncImage`…) ou à un message de la couche
 * données (`error =`, `throw`, `onStep`…) doit passer par une ressource.
 * Volontairement simple et grossier : il ne remplace pas une revue, il attrape les régressions
 * évidentes. Les journaux, commentaires et lignes `appString`/`R.string` sont ignorés.
 */
class NoHardcodedFrenchTest {

    private fun root(): File {
        val local = File("src/main/java/com/pressia")
        return if (local.isDirectory) local else File("app/src/main/java/com/pressia")
    }

    private fun files(): List<File> = root().walkTopDown()
        .filter { it.isFile && it.name.endsWith(".kt") && !it.name.startsWith("Changelog") }
        .toList()

    @Test fun `aucun texte francais en dur`() {
        val uiCall = Regex("""\bText\(|\bIcon\(|\bAsyncImage\(|\bTextButton\(|\btoast\(|\bonToast\(|\bMenuRow\(|\bSectionTitle\(|\bFavChoiceRow\(|\bStatCard\(|contentDescription\s*=|label\s*=\s*"|title\s*=\s*"|text\s*=\s*"|message\s*=\s*"|placeholder\s*=|supportingText|syncMsg\s*=|value\s*=|description\s*=|hint\s*=|mutableStateOf\s*\(\s*"|remember\s*\{\s*"""")
        val dataCall = Regex("""\b(error|message|msg)\s*=|\bonStep\b|IllegalStateException\(|IOException\(|LocalFeedFetch\(|\brequire\(|\bthrow\b|return@\w+\s+""")
        val literal = Regex("""\"((?:[^"\\]|\\.)*)\"""")
        val interpolation = Regex("""\$[A-Za-z_][A-Za-z0-9_]*|\$\{[^}]*\}""")
        val technical = Regex("""[a-z0-9_./:#{}@-]+""")
        val french = Regex("""[àâäçéèêëîïôöùûüÿœ]|\b(le|la|les|un|une|des|du|de|pour|avec|sans|dans|sur|est|sont|pas|plus|tout|tous|toute|article|flux|dossier|compte|règle|recherche|lecture|ajouter|supprimer|fermer|annuler|enregistrer|actualiser|aucun|aucune|rien|voir|ouvrir|partager|copier|déplacer|connecter|déconnecter|synchronisation|erreur|échec|image|miniature|langue|voix|thème|réglage|calcul|accueil|favoris?)\b""", RegexOption.IGNORE_CASE)
        val allowed = setOf("PressIA", "AMOLED", "Instapaper", "Readability", "Tags", "App ID", "App Key", "Français", "Español", "Deutsch", "Local", "Stats", "Journal")
        val hits = ArrayList<String>()
        for (file in files()) {
            val inUi = file.path.replace('\\', '/').contains("/ui/") || file.name == "MainActivity.kt"
            val gate = if (inUi) uiCall else dataCall
            file.readLines().forEachIndexed { index, line ->
                val s = line.trim()
                if (s.startsWith("//") || s.startsWith("*") || s.startsWith("/*")) return@forEachIndexed
                if ("stringResource" in line || "getString" in line || "appString" in line || "stringOr" in line) return@forEachIndexed
                if ("android.util.Log" in line || "Log." in line) return@forEachIndexed
                // Une ligne qui commence par une chaîne est la suite d'une expression (message
                // concaténé, `Text(\n "...")`) : la porte d'entrée est alors sur la ligne d'avant.
                val continuation = inUi && s.startsWith("\"")
                if (!gate.containsMatchIn(line) && !continuation) return@forEachIndexed
                for (m in literal.findAll(line)) {
                    // Les interpolations sont retirées : c'est le texte fixe qui doit être traduit.
                    val text = m.groupValues[1].replace(interpolation, "")
                    if (text.length < 3) continue
                    if (text in allowed) continue
                    if (text.matches(technical)) continue
                    if (french.containsMatchIn(text)) {
                        hits += "${file.name}:${index + 1}  ${m.groupValues[1]}"
                    }
                }
            }
        }
        assertTrue("Textes français en dur (passer par R.string) :\n" + hits.joinToString("\n"), hits.isEmpty())
    }
}
