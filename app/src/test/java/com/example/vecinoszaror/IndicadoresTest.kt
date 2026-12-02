package com.example.vecinoszaror

import com.example.vecinoszaror.remote.CotizacionDto
import com.example.vecinoszaror.remote.IndicadoresApi
import com.example.vecinoszaror.repository.IndicadoresRepository
import com.example.vecinoszaror.viewmodel.IndicadoresViewModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import java.io.IOException

private val cotizaciones = listOf(
    CotizacionDto(moneda = "USD", nombre = "Dólar", compra = 940.0, venta = 950.0),
    CotizacionDto(moneda = "EUR", nombre = "Euro", compra = 1000.0, venta = 1020.5)
)

class IndicadoresRepositoryTest : FunSpec({

    test("devuelve success con la lista que entrega la API") {
        val api = mockk<IndicadoresApi>()
        coEvery { api.obtenerCotizaciones() } returns cotizaciones

        IndicadoresRepository(api).obtener().getOrNull() shouldBe cotizaciones
    }

    test("devuelve failure si la API lanza una excepción") {
        val api = mockk<IndicadoresApi>()
        coEvery { api.obtenerCotizaciones() } throws IOException("sin red")

        IndicadoresRepository(api).obtener().isFailure shouldBe true
    }
})

@OptIn(ExperimentalCoroutinesApi::class)
class IndicadoresViewModelTest : FunSpec({

    beforeEach { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterEach { Dispatchers.resetMain() }

    test("carga las cotizaciones al iniciar") {
        val repo = mockk<IndicadoresRepository>()
        coEvery { repo.obtener() } returns Result.success(cotizaciones)

        val vm = IndicadoresViewModel(repo)

        vm.estado.value.cargando shouldBe false
        vm.estado.value.indicadores shouldBe cotizaciones
        vm.estado.value.error.shouldBeNull()
    }

    test("si falla la red muestra el mensaje de error") {
        val repo = mockk<IndicadoresRepository>()
        coEvery { repo.obtener() } returns Result.failure(IOException("sin red"))

        val vm = IndicadoresViewModel(repo)

        vm.estado.value.cargando shouldBe false
        vm.estado.value.indicadores.shouldBeNull()
        vm.estado.value.error shouldBe "No se pudieron cargar los indicadores"
    }

    test("reintentar después de un error carga los datos") {
        val repo = mockk<IndicadoresRepository>()
        coEvery { repo.obtener() } returnsMany listOf(
            Result.failure(IOException("sin red")),
            Result.success(cotizaciones)
        )

        val vm = IndicadoresViewModel(repo)
        vm.estado.value.error shouldBe "No se pudieron cargar los indicadores"

        vm.cargar()

        vm.estado.value.error.shouldBeNull()
        vm.estado.value.indicadores shouldBe cotizaciones
    }
})