package com.namii.app.features.client.establishments.domain.entities

enum class EstablishmentCategory(
    val apiKey: String,
    val displayName: String
) {
    RESTAURANTES(
        apiKey = "RESTAURANTES",
        displayName = "Restaurantes"
    ),
    CAFETERIAS(
        apiKey = "CAFETERIAS",
        displayName = "Cafeterías"
    ),
    TAQUERIAS(
        apiKey = "TAQUERIAS",
        displayName = "Taquerías"
    ),
    PANADERIAS(
        apiKey = "PANADERIAS",
        displayName = "Panaderías"
    ),
    REPOSTERIAS(
        apiKey = "REPOSTERIAS",
        displayName = "Reposterías"
    ),
    PIZZERIAS(
        apiKey = "PIZZERIAS",
        displayName = "Pizzerías"
    ),
    FONDAS(
        apiKey = "FONDAS",
        displayName = "Fondas"
    ),
    COMIDA_RAPIDA(
        apiKey = "COMIDA_RAPIDA",
        displayName = "Comida rápida"
    ),
    BEBIDAS(
        apiKey = "BEBIDAS",
        displayName = "Bebidas"
    ),
    POSTRES(
        apiKey = "POSTRES",
        displayName = "Postres"
    );

    companion object {
        fun fromRaw(raw: String?): EstablishmentCategory {
            if (raw.isNullOrBlank()) return RESTAURANTES
            val normalized = raw.trim().lowercase()
                .replace("í", "i")
                .replace("á", "a")
                .replace("é", "e")
                .replace("_", " ")
            return entries.firstOrNull { cat ->
                val catNorm = cat.displayName.lowercase()
                    .replace("í", "i")
                    .replace("á", "a")
                    .replace("é", "e")
                cat.name.equals(raw.trim(), ignoreCase = true) || catNorm == normalized
            } ?: RESTAURANTES
        }
    }
}
