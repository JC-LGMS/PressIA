// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Règle : une recherche enregistrée (mots-clés, portée, option « texte ») qui s'applique **toute
 * seule** après chaque synchronisation quand elle est active, et peut prévenir des nouveaux
 * articles dans un bandeau.
 *
 * [lastRunAt] borne la notification : les articles dont la date de publication lui est antérieure
 * ont déjà été vus par une passe précédente. Une règle neuve part à l'heure de sa création, pour
 * que ses résultats existants ne soient pas annoncés comme nouveaux.
 */
data class Rule(
    val id: String,
    val name: String,
    val query: String,
    val feedId: String? = null,
    val categoryId: String? = null,
    val scopeLabel: String = "Tous les articles",
    val withBody: Boolean = false,
    val markRead: Boolean = false,
    val star: Boolean = false,
    val highlight: Boolean = false,
    val notify: Boolean = false,
    /** Notification système en plus du bandeau (les deux se cochent séparément). */
    val systemNotify: Boolean = false,
    val active: Boolean = true,
    val lastRunAt: Long = 0L
)

/**
 * Bandeau des règles : la règle notifiante avec le nombre d'articles qu'elle vient d'annoncer.
 * La règle elle-même est gardée pour que « Voir » ouvre **sa** recherche.
 */
data class RuleNotice(val rule: Rule, val fresh: Int)

/** Résumé des critères de la règle, affiché tel quel sur la page Règles. */
fun ruleSearchLabel(rule: Rule): String {
    // Le libellé « tous les articles » est une chaîne d'interface, pas une donnée : il est relu
    // dans la langue courante, y compris pour une règle enregistrée avant un changement de langue.
    val scope = if (rule.feedId == null && rule.categoryId == null) {
        com.pressia.AppLanguage.stringOr(com.pressia.R.string.nav_all_articles, "Tous les articles")
    } else rule.scopeLabel
    return "« ${rule.query} » · $scope · " + if (rule.withBody) com.pressia.AppLanguage.stringOr(com.pressia.R.string.rule_scope_body, "titre + texte")
    else com.pressia.AppLanguage.stringOr(com.pressia.R.string.rule_scope_title, "titre seul")
}

/** Résumé des actions automatiques, `null` quand la règle ne fait rien d'autre que chercher. */
fun ruleActionsLabel(rule: Rule): String? =
    listOfNotNull(
        com.pressia.AppLanguage.stringOr(com.pressia.R.string.rule_action_read, "Marquer lu").takeIf { rule.markRead },
        com.pressia.AppLanguage.stringOr(com.pressia.R.string.rule_action_star, "Favori").takeIf { rule.star },
        com.pressia.AppLanguage.stringOr(com.pressia.R.string.rule_action_highlight, "Surbrillance").takeIf { rule.highlight },
        com.pressia.AppLanguage.stringOr(com.pressia.R.string.rule_action_banner, "Bandeau").takeIf { rule.notify },
        com.pressia.AppLanguage.stringOr(com.pressia.R.string.rule_action_notify, "Notifier").takeIf { rule.systemNotify }
    ).takeIf { it.isNotEmpty() }?.joinToString(" · ")

fun encodeRules(rules: List<Rule>): String = JSONArray().apply {
    rules.forEach { r ->
        put(
            JSONObject()
                .put("i", r.id).put("n", r.name).put("q", r.query)
                .put("f", r.feedId.orEmpty()).put("c", r.categoryId.orEmpty())
                .put("s", r.scopeLabel).put("b", r.withBody)
                .put("r", r.markRead).put("t", r.star).put("h", r.highlight)
                .put("o", r.notify).put("sn", r.systemNotify).put("a", r.active).put("l", r.lastRunAt)
        )
    }
}.toString()

fun decodeRules(raw: String?): List<Rule> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            Rule(
                id = o.optString("i"),
                name = o.optString("n"),
                query = o.optString("q"),
                feedId = o.optString("f").takeIf { it.isNotBlank() },
                categoryId = o.optString("c").takeIf { it.isNotBlank() },
                scopeLabel = o.optString("s", "Tous les articles"),
                withBody = o.optBoolean("b"),
                markRead = o.optBoolean("r"),
                star = o.optBoolean("t"),
                highlight = o.optBoolean("h"),
                notify = o.optBoolean("o"),
                systemNotify = o.optBoolean("sn"),
                active = o.optBoolean("a", true),
                lastRunAt = o.optLong("l")
            )
        }.filter { it.id.isNotBlank() && it.query.isNotBlank() }
    }.getOrDefault(emptyList())
}

/**
 * Fusion d'une sauvegarde dans les règles en place : les règles du fichier remplacent celles de
 * même identifiant, celles qui ne sont que locales sont conservées (comme les favoris à
 * l'import). Une restauration ne doit pas effacer les règles créées depuis la sauvegarde.
 */
fun mergeRules(current: List<Rule>, imported: List<Rule>): List<Rule> {
    val byId = LinkedHashMap<String, Rule>()
    current.forEach { byId[it.id] = it }
    imported.forEach { byId[it.id] = it }
    return byId.values.toList()
}
