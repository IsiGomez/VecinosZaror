package com.example.vecinoszaror.viewmodel

import com.example.vecinoszaror.model.Recinto
import com.example.vecinoszaror.repository.RecintoRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class RecintosViewModelTest : FunSpec({

    beforeEach { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterEach { Dispatchers.resetMain() }

    val lista = listOf(Recinto(1, "Salón Multiuso", "", 80, 45_000))

    test("al iniciar muestra los recintos guardados y sincroniza sin avisos") {
        val repo = mockk<RecintoRepository>()
        every { repo.observarTodos() } returns flowOf(lista)
        coEvery { repo.sincronizar() } returns true

        val vm = RecintosViewModel(repo)

        vm.estado.value.recintos shouldBe lista
        vm.estado.value.cargando shouldBe false
        vm.estado.value.sinConexion shouldBe false
    }

    test("si el servidor no responde sigue mostrando la caché y marca sinConexion") {
        val repo = mockk<RecintoRepository>()
        every { repo.observarTodos() } returns flowOf(lista)
        coEvery { repo.sincronizar() } returns false

        val vm = RecintosViewModel(repo)

        vm.estado.value.recintos shouldBe lista
        vm.estado.value.sinConexion shouldBe true
    }
})