package com.example.vecinoszaror

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.vecinoszaror.model.uistate.IndicadoresUiState
import com.example.vecinoszaror.remote.CotizacionDto
import com.example.vecinoszaror.ui.screens.finanzas.TarjetaIndicadores
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TarjetaIndicadoresTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun muestra_solo_dolar_y_euro_cuando_hay_datos() {
        val estado = IndicadoresUiState(
            cargando = false,
            indicadores = listOf(
                CotizacionDto(moneda = "USD", nombre = "Dólar", venta = 950.0),
                CotizacionDto(moneda = "EUR", nombre = "Euro", venta = 1020.5),
                CotizacionDto(moneda = "BRL", nombre = "Real", venta = 180.0)
            )
        )
        composeRule.setContent { MaterialTheme { TarjetaIndicadores(estado, onReintentar = {}) } }

        composeRule.onNodeWithText("Indicadores económicos").assertIsDisplayed()
        composeRule.onNodeWithText("Dólar").assertIsDisplayed()
        composeRule.onNodeWithText("Euro").assertIsDisplayed()
        composeRule.onNodeWithText("Real").assertDoesNotExist()
    }

    @Test
    fun muestra_el_error_y_reintentar_llama_al_callback() {
        var reintentos = 0
        val estado = IndicadoresUiState(cargando = false, error = "No se pudieron cargar los indicadores")
        composeRule.setContent { MaterialTheme { TarjetaIndicadores(estado, onReintentar = { reintentos++ }) } }

        composeRule.onNodeWithText("No se pudieron cargar los indicadores").assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").performClick()

        assertTrue(reintentos == 1)
    }
}