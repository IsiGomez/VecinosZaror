package com.example.vecinoszaror.ui.components

import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.vecinoszaror.navigation.OpcionMenu
import com.example.vecinoszaror.navigation.Screen

/** En "Avisos" muestra cuántos faltan por leer. */
@Composable
fun IconoMenu(opcion: OpcionMenu, avisosSinLeer: Int) {
    if (opcion.pantalla == Screen.Avisos && avisosSinLeer > 0) {
        BadgedBox(
            badge = { Badge { Text(if (avisosSinLeer > 99) "99+" else avisosSinLeer.toString()) } }
        ) {
            Icon(imageVector = opcion.icono, contentDescription = "${opcion.etiqueta}, $avisosSinLeer sin leer")
        }
    } else {
        Icon(imageVector = opcion.icono, contentDescription = opcion.etiqueta)
    }
}
