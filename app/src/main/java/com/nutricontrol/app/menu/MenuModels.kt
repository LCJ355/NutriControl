package com.nutricontrol.app.menu

/** Origen del texto analizado: pagina web o documento PDF. */
enum class MenuSource(val label: String) {
    WEB("Web"),
    PDF("PDF")
}

enum class MenuAlertLevel { DANGER, WARNING }

/** Estado de la pregunta de guardado al terminar de analizar una carta. */
enum class MenuSaveState { ASK, SAVED, DISMISSED }

/** Un aviso concreto sobre un plato de la carta. */
data class MenuAlert(
    val level: MenuAlertLevel,
    val title: String,
    val detail: String
)

/** Un plato detectado en la carta. */
data class MenuDish(
    val name: String,
    val section: String? = null,
    val alerts: List<MenuAlert> = emptyList()
) {
    val hasDanger: Boolean get() = alerts.any { it.level == MenuAlertLevel.DANGER }
    val hasWarning: Boolean get() = alerts.any { it.level == MenuAlertLevel.WARNING }

    val level: MenuAlertLevel?
        get() = when {
            hasDanger -> MenuAlertLevel.DANGER
            hasWarning -> MenuAlertLevel.WARNING
            else -> null
        }
}

/** Resultado completo del analisis de una carta. */
data class MenuAnalysis(
    val url: String,
    val domain: String,
    val source: MenuSource,
    val dishes: List<MenuDish>,
    val truncated: Boolean = false,
    val notes: List<String> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
) {
    val dangerCount: Int get() = dishes.count { it.hasDanger }
    val warningCount: Int get() = dishes.count { !it.hasDanger && it.hasWarning }
    val alertCount: Int get() = dangerCount + warningCount
}
