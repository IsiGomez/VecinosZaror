package com.example.vecinoszaror.ui.screens.finanzas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.vecinoszaror.model.uistate.IndicadoresUiState
import com.example.vecinoszaror.remote.CotizacionDto
import com.example.vecinoszaror.ui.components.Tarjeta
import java.util.Locale

private val MONEDAS_MOSTRADAS = listOf("USD", "EUR")

@Composable
fun TarjetaIndicadores(estado: IndicadoresUiState, onReintentar: () -> Unit) {
    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Indicadores económicos", style = MaterialTheme.typography.titleMedium)
            when {
                estado.cargando -> CircularProgressIndicator(modifier = Modifier.size(24.dp))
                estado.error != null -> {
                    Text(estado.error, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onReintentar) { Text("Reintentar") }
                }
                else -> estado.indicadores?.let { lista ->
                    MONEDAS_MOSTRADAS.forEach { codigo ->
                        FilaIndicador(lista.firstOrNull { it.moneda == codigo })
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaIndicador(cotizacion: CotizacionDto?) {
    val valor = cotizacion?.venta ?: return
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(cotizacion.nombre ?: cotizacion.moneda.orEmpty(), style = MaterialTheme.typography.bodyMedium)
        Text(
            "$ " + "%,.2f".format(Locale.forLanguageTag("es-CL"), valor),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}