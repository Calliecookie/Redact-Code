package pe.redactcode.aplicacion.navegacion.acceso

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.R
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonesRedact
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.rememberCristalDisponible

private const val LONGITUD_MINIMA_PIN = 4
private const val LONGITUD_MAXIMA_PIN = 8

@Composable
fun PantallaBloqueo(usarBiometria: Boolean, alDesbloquear: () -> Unit, vm: BloqueoViewModel = hiltViewModel()) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var espera by remember { mutableLongStateOf(0L) }
    var verificando by remember { mutableStateOf(false) }
    val alcance = rememberCoroutineScope()
    val actividad = LocalActivity.current as? FragmentActivity
    val biometriaDisponible = usarBiometria && vm.biometria.disponible()
    val intentarBiometria = {
        if (actividad != null && biometriaDisponible) {
            vm.biometria.autenticar(actividad, alDesbloquear) { }
        }
    }
    LaunchedEffect(Unit) {
        espera = vm.segundosBloqueo()
        if (espera == 0L) intentarBiometria()
    }
    LaunchedEffect(espera > 0L) {
        while (espera > 0L) {
            delay(1_000)
            espera = vm.segundosBloqueo()
        }
    }
    val mensajeError = if (espera > 0L) "Demasiados intentos. Espera $espera s." else error
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos

    AndamioRedact { relleno ->
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(relleno)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = espacio.veinticuatro, vertical = espacio.dieciseis),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painterResource(R.drawable.logo_redact_baldosa),
                    contentDescription = "Logo de Redact Code",
                    modifier = Modifier
                        .size(72.dp)
                        .clip(Redact.formas.tarjeta)
                )
                Spacer(Modifier.height(espacio.doce))
                BasicText(
                    "Redact Code",
                    style = tipos.nota.copy(
                        color = colores.texto,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                )
                Spacer(Modifier.height(espacio.cuatro))
                BasicText(
                    "Ingresa tu PIN",
                    style = tipos.titulo2.copy(
                        color = colores.texto,
                        textAlign = TextAlign.Center
                    )
                )
                Spacer(Modifier.height(espacio.veinte))
                IndicadorPuntosPin(cantidadIngresada = pin.length)
                Spacer(Modifier.height(espacio.doce))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (mensajeError != null) {
                        MensajeErrorPin(mensajeError)
                    }
                }
                Spacer(Modifier.height(espacio.doce))
                TecladoNumericoPin(
                    puedeAgregar = !verificando && pin.length < LONGITUD_MAXIMA_PIN,
                    puedeBorrar = !verificando && pin.isNotEmpty(),
                    mostrarBiometria = biometriaDisponible,
                    alPulsarDigito = { digito ->
                        if (pin.length < LONGITUD_MAXIMA_PIN) {
                            pin += digito
                            error = null
                        }
                    },
                    alBorrar = {
                        if (pin.isNotEmpty()) {
                            pin = pin.dropLast(1)
                            error = null
                        }
                    },
                    alPulsarBiometria = { intentarBiometria() }
                )
                Spacer(Modifier.height(espacio.dieciseis))
                Box(
                    Modifier
                        .widthIn(max = 300.dp)
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = BotonesRedact.altoGrande),
                    contentAlignment = Alignment.Center
                ) {
                    if (pin.length >= LONGITUD_MINIMA_PIN) {
                        Boton(
                            texto = "Desbloquear",
                            alPulsar = {
                                if (!verificando) {
                                    verificando = true
                                    alcance.launch {
                                        if (vm.verificar(pin)) {
                                            alDesbloquear()
                                        } else {
                                            espera = vm.segundosBloqueo()
                                            error = if (espera > 0L) null else "PIN incorrecto"
                                            pin = ""
                                            verificando = false
                                        }
                                    }
                                }
                            },
                            estilo = EstiloBoton.Principal,
                            tamano = TamanoBoton.Grande,
                            habilitado = espera == 0L && !verificando,
                            cargando = verificando
                        )
                    }
                }
                Spacer(Modifier.height(espacio.dieciseis))
                Box(
                    Modifier
                        .widthIn(max = 320.dp)
                        .cristal(Redact.formas.celda, NivelCristal.Panel, conSombra = false)
                        .padding(horizontal = espacio.dieciseis, vertical = espacio.ocho)
                ) {
                    BasicText(
                        "Si olvidaste tu PIN, deberás borrar los datos de la aplicación desde los ajustes de Android.",
                        style = tipos.nota.copy(
                            color = colores.textoSecundario,
                            textAlign = TextAlign.Center
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun IndicadorPuntosPin(cantidadIngresada: Int) {
    val colores = Redact.colores
    val cristal = Redact.cristal
    val usarCristal = rememberCristalDisponible()
    val movimiento = Redact.movimiento
    val totalPuntos = maxOf(LONGITUD_MINIMA_PIN, cantidadIngresada).coerceAtMost(LONGITUD_MAXIMA_PIN)
    val formaPunto = CircleShape

    Row(
        Modifier
            .testTag("indicadorPin")
            .defaultMinSize(minHeight = 24.dp)
            .semantics {
                contentDescription = "$cantidadIngresada de $totalPuntos dígitos"
                stateDescription = "$cantidadIngresada dígitos ingresados"
            },
        horizontalArrangement = Arrangement.spacedBy(Redact.espacio.doce),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(totalPuntos) { indice ->
            val activo = indice < cantidadIngresada
            val tamano by animateDpAsState(
                targetValue = if (activo) 16.dp else 12.dp,
                animationSpec = if (movimiento.reducirMovimiento) snap() else movimiento.rebote(),
                label = "tamanoPuntoPin_$indice"
            )
            val relleno by animateColorAsState(
                targetValue = when {
                    activo -> colores.acento
                    usarCristal -> cristal.control
                    else -> colores.celdaAlta
                },
                animationSpec = movimiento.rapido(),
                label = "rellenoPuntoPin_$indice"
            )
            val borde = if (activo) colores.acento else colores.textoSecundario.copy(alpha = 0.55f)
            Box(
                Modifier
                    .testTag("puntoPin_$indice")
                    .size(tamano)
                    .background(relleno, formaPunto)
                    .border(1.dp, borde, formaPunto)
                    .semantics { selected = activo }
            )
        }
    }
}

@Composable
private fun MensajeErrorPin(mensaje: String) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val forma = Redact.formas.capsula
    Box(
        Modifier
            .cristal(
                forma = forma,
                nivel = NivelCristal.Panel,
                conSombra = false,
                alfaMinimaSinDesenfoque = 0.95f
            )
            .border(1.dp, colores.error.copy(alpha = 0.45f), forma)
            .padding(horizontal = espacio.dieciseis, vertical = espacio.ocho),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            mensaje,
            style = Redact.tipos.nota.copy(
                color = colores.error,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        )
    }
}
