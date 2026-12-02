package com.example.vecinoszaror

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.vecinoszaror.model.uistate.LoginErrores
import com.example.vecinoszaror.model.uistate.LoginUiState
import com.example.vecinoszaror.ui.screens.login.LoginFormulario
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginFormularioTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun mostrar(estado: LoginUiState, onIngresar: () -> Unit = {}) {
        composeRule.setContent {
            MaterialTheme {
                LoginFormulario(
                    estado = estado,
                    onEmailChange = {},
                    onClaveChange = {},
                    onIngresar = onIngresar,
                    onOlvideClave = {}
                )
            }
        }
    }

    @Test
    fun muestra_los_campos_y_el_boton_ingresar() {
        mostrar(LoginUiState())

        composeRule.onNodeWithText("Correo electrónico").assertIsDisplayed()
        composeRule.onNodeWithText("Clave").assertIsDisplayed()
        composeRule.onNodeWithText("Ingresar").assertIsDisplayed()
    }

    @Test
    fun muestra_los_errores_de_validacion_de_cada_campo() {
        mostrar(LoginUiState(errores = LoginErrores(email = "Ingresa tu correo", clave = "Ingresa tu clave")))

        composeRule.onNodeWithText("Ingresa tu correo").assertIsDisplayed()
        composeRule.onNodeWithText("Ingresa tu clave").assertIsDisplayed()
    }

    @Test
    fun muestra_el_error_general_de_credenciales() {
        mostrar(LoginUiState(errores = LoginErrores(general = "Correo o clave incorrectos")))

        composeRule.onNodeWithText("Correo o clave incorrectos").assertIsDisplayed()
    }

    @Test
    fun al_presionar_ingresar_se_llama_al_callback() {
        var llamado = false
        mostrar(LoginUiState()) { llamado = true }

        composeRule.onNodeWithText("Ingresar").performClick()

        assertTrue(llamado)
    }

    @Test
    fun mientras_carga_el_boton_no_muestra_el_texto() {
        mostrar(LoginUiState(cargando = true))

        composeRule.onNodeWithText("Ingresar").assertDoesNotExist()
    }
}