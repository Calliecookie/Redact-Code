package pe.redactcode.aplicacion.funcionalidades.ajustes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.HojaInferior
import pe.redactcode.aplicacion.base.diseno.componentes.PosicionHoja

@Composable
internal fun DialogoEdicion(e: EdicionTexto, alCerrar: () -> Unit) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    var valor by remember(e) { mutableStateOf(e.valor) }
    val error = if (valor.isEmpty()) null else e.validar(valor)
    val valido = (valor.isNotBlank() || (!e.secreto && e.valor.isNotEmpty())) && error == null

    Dialog(
        onDismissRequest = alCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        HojaInferior(
            visible = true,
            alCerrar = alCerrar,
            posicionInicial = PosicionHoja.Media,
            permitirCompleta = true
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    e.titulo,
                    style = tipos.titulo3.copy(color = colores.texto),
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                BotonIcono(Icons.Rounded.Close, "Cerrar", alCerrar)
            }
            Spacer(Modifier.height(espacio.doce))
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(espacio.dieciseis)
            ) {
                CampoTexto(
                    valor = valor,
                    alCambiar = { valor = it.let { v -> if (e.secreto) v.trim() else v } },
                    etiqueta = e.etiqueta,
                    error = error,
                    transformacionVisual = if (e.secreto) PasswordVisualTransformation() else VisualTransformation.None
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                ) {
                    Boton(
                        texto = "Cancelar",
                        alPulsar = alCerrar,
                        modifier = Modifier.weight(1f),
                        estilo = EstiloBoton.Secundario
                    )
                    Boton(
                        texto = "Guardar",
                        alPulsar = {
                            e.guardar(valor.trim())
                            alCerrar()
                        },
                        modifier = Modifier.weight(1f),
                        estilo = EstiloBoton.Principal,
                        habilitado = valido
                    )
                }
            }
        }
    }
}

@Composable
internal fun DialogoPin(vm: AjustesViewModel, alCerrar: () -> Unit) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val pedirActual = remember { vm.tienePin }
    var actual by remember { mutableStateOf("") }
    var nuevo by remember { mutableStateOf("") }
    var confirmacion by remember { mutableStateOf("") }
    var errorPin by remember { mutableStateOf<String?>(null) }
    var espera by remember { mutableLongStateOf(0L) }
    val alcance = rememberCoroutineScope()

    LaunchedEffect(pedirActual) {
        if (pedirActual) espera = vm.consultarSegundosBloqueo()
    }
    LaunchedEffect(espera > 0L) {
        while (espera > 0L) {
            delay(1_000)
            espera = vm.consultarSegundosBloqueo()
        }
    }
    val mensajeError = if (espera > 0L) "Demasiados intentos. Espera $espera s." else errorPin
    val titulo = if (pedirActual) "Cambiar PIN" else "Establecer PIN"
    val valido = vm.pinValido(nuevo) && nuevo == confirmacion && (!pedirActual || (actual.length >= 4 && espera == 0L))

    Dialog(
        onDismissRequest = alCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        HojaInferior(
            visible = true,
            alCerrar = alCerrar,
            posicionInicial = PosicionHoja.Media,
            permitirCompleta = true
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    titulo,
                    style = tipos.titulo3.copy(color = colores.texto),
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                BotonIcono(Icons.Rounded.Close, "Cerrar", alCerrar)
            }
            Spacer(Modifier.height(espacio.doce))
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(espacio.doce)
            ) {
                if (pedirActual) {
                    CampoTexto(
                        valor = actual,
                        alCambiar = { actual = it.filter(Char::isDigit).take(8); errorPin = null },
                        etiqueta = "PIN actual",
                        error = mensajeError,
                        opcionesTeclado = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        transformacionVisual = PasswordVisualTransformation()
                    )
                }
                CampoTexto(
                    valor = nuevo,
                    alCambiar = { nuevo = it.filter(Char::isDigit).take(8) },
                    etiqueta = "PIN (4 a 8 dígitos)",
                    opcionesTeclado = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    transformacionVisual = PasswordVisualTransformation()
                )
                CampoTexto(
                    valor = confirmacion,
                    alCambiar = { confirmacion = it.filter(Char::isDigit).take(8) },
                    etiqueta = "Confirmar PIN",
                    error = if (confirmacion.isNotEmpty() && confirmacion != nuevo) "No coincide" else null,
                    opcionesTeclado = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    transformacionVisual = PasswordVisualTransformation()
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                ) {
                    Boton(
                        texto = "Cancelar",
                        alPulsar = alCerrar,
                        modifier = Modifier.weight(1f),
                        estilo = EstiloBoton.Secundario
                    )
                    Boton(
                        texto = "Guardar",
                        alPulsar = {
                            alcance.launch {
                                if (vm.establecerPin(nuevo, actual)) {
                                    alCerrar()
                                } else if (pedirActual) {
                                    espera = vm.consultarSegundosBloqueo()
                                    errorPin = if (espera > 0L) null else "PIN incorrecto"
                                    actual = ""
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        estilo = EstiloBoton.Principal,
                        habilitado = valido
                    )
                }
            }
        }
    }
}

@Composable
internal fun DialogoQuitarPin(vm: AjustesViewModel, alCerrar: () -> Unit) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    var actual by remember { mutableStateOf("") }
    var errorPin by remember { mutableStateOf<String?>(null) }
    var espera by remember { mutableLongStateOf(0L) }
    val alcance = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        espera = vm.consultarSegundosBloqueo()
    }
    LaunchedEffect(espera > 0L) {
        while (espera > 0L) {
            delay(1_000)
            espera = vm.consultarSegundosBloqueo()
        }
    }
    val mensajeError = if (espera > 0L) "Demasiados intentos. Espera $espera s." else errorPin

    Dialog(
        onDismissRequest = alCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        HojaInferior(
            visible = true,
            alCerrar = alCerrar,
            posicionInicial = PosicionHoja.Media,
            permitirCompleta = true
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    "Desactivar PIN",
                    style = tipos.titulo3.copy(color = colores.texto),
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                BotonIcono(Icons.Rounded.Close, "Cerrar", alCerrar)
            }
            Spacer(Modifier.height(espacio.doce))
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(espacio.dieciseis)
            ) {
                CampoTexto(
                    valor = actual,
                    alCambiar = { actual = it.filter(Char::isDigit).take(8); errorPin = null },
                    etiqueta = "PIN actual",
                    error = mensajeError,
                    opcionesTeclado = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    transformacionVisual = PasswordVisualTransformation()
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                ) {
                    Boton(
                        texto = "Cancelar",
                        alPulsar = alCerrar,
                        modifier = Modifier.weight(1f),
                        estilo = EstiloBoton.Secundario
                    )
                    Boton(
                        texto = "Desactivar",
                        alPulsar = {
                            alcance.launch {
                                if (vm.quitarPin(actual)) {
                                    alCerrar()
                                } else {
                                    espera = vm.consultarSegundosBloqueo()
                                    errorPin = if (espera > 0L) null else "PIN incorrecto"
                                    actual = ""
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        estilo = EstiloBoton.Destructivo,
                        habilitado = actual.length >= 4 && espera == 0L
                    )
                }
            }
        }
    }
}
