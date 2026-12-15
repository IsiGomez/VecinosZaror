package com.example.vecinoszaror.model

data class ResumenPago(
    val reservaId: Long,
    val montoTotal: Long,
    val pagado: Long,
    val devuelto: Long,
    val pendiente: Long,
    val estadoPago: EstadoPago
)
