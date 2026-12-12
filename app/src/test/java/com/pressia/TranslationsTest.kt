// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Toutes les chaînes de `values/` ont leur traduction dans chaque `values-xx`, avec le même
 * contenu utile : clés, pluriels, arguments de format (y compris dans les pluriels) et texte non
 * vide. Une traduction **identique au français** est refusée sauf liste blanche (noms propres et
 * mots identiques dans la langue). Vérifie aussi que la liste des langues, `locales_config.xml`
 * et les dossiers de ressources ne divergent pas.
 */
class TranslationsTest {

    private data class Entry(val text: String?, val plurals: Map<String, String>)

    private fun resDir(): File {
        val local = File("src/main/res")
        return if (local.isDirectory) local else File("app/src/main/res")
    }

    private fun entries(locale: String): Map<String, Entry> {
        val dir = if (locale.isEmpty()) "values" else "values-$locale"
        val f = File(resDir(), "$dir/strings.xml")
        assertTrue("fichier manquant : ${f.path}", f.isFile)
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(f)
        val out = LinkedHashMap<String, Entry>()
        val nodes = doc.getElementsByTagName("*")
        for (i in 0 until nodes.length) {
            val e = nodes.item(i) as? Element ?: continue
            val name = e.getAttribute("name")
            if (name.isBlank()) continue
            when (e.tagName) {
                "string" -> {
                    if (e.getAttribute("translatable") == "false") continue
                    out[name] = Entry(e.textContent, emptyMap())
                }
                "plurals" -> {
                    val items = LinkedHashMap<String, String>()
                    val nodes2 = e.getElementsByTagName("item")
                    for (j in 0 until nodes2.length) {
                        val it = nodes2.item(j) as? Element ?: continue
                        items[it.getAttribute("quantity")] = it.textContent
                    }
                    out[name] = Entry(null, items)
                }
            }
        }
        return out
    }

    /** `%1$s`, `%d`, `%1$.2f`, `%%`… : tout ce qu'Android sait formater. */
    private fun formatSpecifiers(text: String): List<String> =
        Regex("""%(?:\d+\$)?[-#+0,(]*\d*(?:\.\d+)?[a-zA-Z%]""")
            .findAll(text).map { it.value }.sorted().toList()

    /** Noms propres, sigles et mots réellement identiques dans la langue. */
    private val sameIn = mapOf(
        "en" to setOf(
            "ui_menu", "ui_pressia", "ui_pause", "ui_app_id", "ui_app_key",
            "ui_al_ssid", "ui_tags", "ui_inoreader_app_id", "ui_inoreader_app_key",
            "ui_instapaper", "nav_stats", "settings_favicons", "opt_view_magazine",
            "feed_info_site", "opt_readability", "nav_journal", "about_version",
            "service_local", "image_clip_label", "changelog_version",
            "duration_hours", "duration_minutes", "duration_seconds"
        ),
        "es" to setOf(
            "ui_pressia", "ui_app_id", "ui_app_key", "ui_al_ssid",
            "ui_inoreader_app_id", "ui_inoreader_app_key", "ui_instapaper",
            "settings_favicons", "opt_readability", "service_local", "service_rss_local",
            "duration_hours", "duration_minutes", "duration_seconds"
        ),
        "it" to setOf(
            "ui_menu", "ui_pressia", "ui_app_id", "ui_app_key", "ui_al_ssid",
            "ui_inoreader_app_id", "ui_inoreader_app_key", "ui_instapaper",
            "opt_readability", "duration_hours", "duration_minutes", "duration_seconds"
        ),
        "pt" to setOf(
            "ui_menu", "ui_pressia", "ui_app_id", "ui_app_key", "ui_al_ssid",
            "ui_inoreader_app_id", "ui_inoreader_app_key", "ui_instapaper",
            "settings_favicons", "feed_info_site", "opt_readability", "service_local",
            "service_rss_local", "duration_hours", "duration_minutes", "duration_seconds"
        ),
        "de" to setOf(
            "ui_pressia", "ui_al_ssid", "ui_tags", "ui_instapaper",
            "settings_favicons", "opt_view_list", "opt_readability", "nav_journal",
            "about_version", "changelog_version"
        )
    )

    @Test fun `toutes les chaines sont traduites`() {
        val reference = entries("")
        assertTrue("aucune chaîne lue", reference.isNotEmpty())
        // `fr` est la référence `values/` : il n'existe pas de `values-fr`.
        for (locale in SUPPORTED_LANGUAGES.filter { it != "fr" }) {
            val translated = entries(locale)
            val missing = reference.keys - translated.keys
            val extra = translated.keys - reference.keys
            assertTrue("$locale : clés manquantes $missing", missing.isEmpty())
            assertTrue("$locale : clés inconnues de values/ $extra", extra.isEmpty())
            val identical = ArrayList<String>()
            for ((key, ref) in reference) {
                val got = translated.getValue(key)
                if (ref.text != null) {
                    val value = got.text.orEmpty()
                    assertTrue("$locale : $key vide", value.isNotBlank())
                    assertEquals(
                        "$locale : arguments de $key",
                        formatSpecifiers(ref.text),
                        formatSpecifiers(value)
                    )
                    if (value == ref.text && key !in sameIn.getValue(locale)) identical += key
                } else {
                    assertEquals("$locale : quantités de $key", ref.plurals.keys, got.plurals.keys)
                    for ((quantity, refText) in ref.plurals) {
                        val value = got.plurals.getValue(quantity)
                        assertTrue("$locale : $key/$quantity vide", value.isNotBlank())
                        assertEquals(
                            "$locale : arguments de $key/$quantity",
                            formatSpecifiers(refText),
                            formatSpecifiers(value)
                        )
                    }
                }
            }
            assertTrue(
                "$locale : traductions identiques au français (traduire ou ajouter à sameIn) : " +
                    identical.joinToString(", "),
                identical.isEmpty()
            )
        }
    }

    @Test fun `liste des langues coherente`() {
        val android = "http://schemas.android.com/apk/res/android"
        val cfg = File(resDir(), "xml/locales_config.xml")
        assertTrue("locales_config.xml manquant", cfg.isFile)
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val doc = factory.newDocumentBuilder().parse(cfg)
        val nodes = doc.getElementsByTagName("locale")
        val fromConfig = LinkedHashSet<String>()
        for (i in 0 until nodes.length) {
            val e = nodes.item(i) as? Element ?: continue
            fromConfig += e.getAttributeNS(android, "name")
        }
        assertEquals("locales_config.xml != SUPPORTED_LANGUAGES", SUPPORTED_LANGUAGES.toSet(), fromConfig)

        val fromDirs = resDir().listFiles()
            ?.filter { it.isDirectory && it.name.startsWith("values-") }
            ?.map { it.name.removePrefix("values-") }
            ?.filter { it.length == 2 && it.all { c -> c.isLetter() } }
            ?.toSet()
            .orEmpty()
        // Le français est la ressource par défaut (`values/`), pas `values-fr`.
        assertEquals(
            "dossiers values-* != SUPPORTED_LANGUAGES",
            SUPPORTED_LANGUAGES.filter { it != "fr" }.toSet(),
            fromDirs
        )
    }
}
