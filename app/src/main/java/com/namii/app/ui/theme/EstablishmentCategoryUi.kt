package com.namii.app.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocalDining
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SoupKitchen
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import com.namii.app.features.client.establishments.domain.entities.EstablishmentCategory

val EstablishmentCategory.color: Color
    get() = when (this) {
        EstablishmentCategory.RESTAURANTES -> CatRestaurantes
        EstablishmentCategory.CAFETERIAS -> CatCafeterias
        EstablishmentCategory.TAQUERIAS -> CatTaquerias
        EstablishmentCategory.PANADERIAS -> CatPanaderias
        EstablishmentCategory.REPOSTERIAS -> CatReposterias
        EstablishmentCategory.PIZZERIAS -> CatPizzerias
        EstablishmentCategory.FONDAS -> CatFondas
        EstablishmentCategory.COMIDA_RAPIDA -> CatComidaRapida
        EstablishmentCategory.BEBIDAS -> CatBebidas
        EstablishmentCategory.POSTRES -> CatPostres
    }

val EstablishmentCategory.icon: ImageVector
    get() = when (this) {
        EstablishmentCategory.RESTAURANTES -> Icons.Rounded.Restaurant
        EstablishmentCategory.CAFETERIAS -> Icons.Rounded.Coffee
        EstablishmentCategory.TAQUERIAS -> Icons.Rounded.LocalDining
        EstablishmentCategory.PANADERIAS -> Icons.Rounded.BakeryDining
        EstablishmentCategory.REPOSTERIAS -> Icons.Rounded.Cookie
        EstablishmentCategory.PIZZERIAS -> Icons.Rounded.LocalPizza
        EstablishmentCategory.FONDAS -> Icons.Rounded.SoupKitchen
        EstablishmentCategory.COMIDA_RAPIDA -> Icons.Rounded.Fastfood
        EstablishmentCategory.BEBIDAS -> Icons.Rounded.LocalBar
        EstablishmentCategory.POSTRES -> Icons.Rounded.Cake
    }

val EstablishmentCategory.colorInt: Int
    get() = color.toArgb()

val EstablishmentCategory.softColor: Color
    get() = color.copy(alpha = 0.14f)
