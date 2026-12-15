package com.example.vecinoszaror.model.uistate

import com.example.vecinoszaror.model.EstadoPago
import com.example.vecinoszaror.model.EstadoReserva
import com.example.vecinoszaror.model.ReservaConDetalle
import com.example.vecinoszaror.model.ResumenPago

/** Estado de la pantalla con el detalle de una reserva. */
data class DetalleReservaUiState(
    /** null: la reserva no existe o la sesión no puede verla. */
    val detalle: ReservaConDetalle? = null,
    val resumen: ResumenPago? = null,
    val resumenNoDisponible: Boolean = false,
    /** Nombre de quien confirmó/rechazó/canceló la reserva. */
    val gestionadaPor: String? = null,
    /** El rol puede cancelarla y su estado lo permite. */
    val puedeCancelar: Boolean = false,
    val cargando: Boolean = true
) {
    val pagado: Long
        get() = resumen?.pagado ?: 0L
    val devuelto: Long
        get() = resumen?.devuelto ?: 0L

    /** Lo que falta por pagar. */
    val pendiente: Long
        get() = resumen?.pendiente ?: ((detalle?.reserva?.montoTotal ?: 0L) - pagado).coerceAtLeast(0)

    val estadoPago: EstadoPago
        get() {
            val reserva = detalle?.reserva ?: return EstadoPago.NO_APLICA
            if (reserva.estado == EstadoReserva.RECHAZADA || reserva.estado == EstadoReserva.CANCELADA) {
                return EstadoPago.NO_APLICA
            }
            resumen?.let { return it.estadoPago }
            return when {
                reserva.montoTotal == 0L -> EstadoPago.SIN_COSTO
                pagado >= reserva.montoTotal -> EstadoPago.PAGADO
                pagado > 0 -> EstadoPago.ABONADO
                else -> EstadoPago.PENDIENTE
            }
        }
}
