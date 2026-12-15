package com.example.vecinoszaror.remote

import com.example.vecinoszaror.model.EstadoReserva
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private val dto = ReservaDto(
    id = 7, usuarioId = 3, recintoId = 2, fechaHoraInicio = 1_000, fechaHoraFin = 2_000,
    motivo = "Cumpleaños", numeroAsistentes = 10, estado = "CONFIRMADA", montoTotal = 15_000,
    solicitante = SolicitanteDto(3, "Ana", "Pérez", "VECINO"),
    recinto = RecintoDto(2, "Sala", null, 20, 15_000)
)

class ReservasApiTest : FunSpec({

    test("aReserva convierte el estado y respeta los campos del servidor") {
        val r = dto.aReserva()
        r.id shouldBe 7
        r.estado shouldBe EstadoReserva.CONFIRMADA
        r.montoTotal shouldBe 15_000
    }

    test("un estado desconocido se trata como PENDIENTE") {
        dto.copy(estado = "OTRO").aReserva().estado shouldBe EstadoReserva.PENDIENTE
    }

    test("aDetalle usa solicitante y recinto del servidor") {
        val d = dto.aDetalle()
        d.solicitante.nombre shouldBe "Ana"
        d.recinto.nombre shouldBe "Sala"
    }

    test("aDetalle no falla si el servidor no trajo solicitante ni recinto") {
        val d = dto.copy(solicitante = null, recinto = null).aDetalle()
        d.solicitante.id shouldBe 3
        d.recinto.id shouldBe 2
    }
})
