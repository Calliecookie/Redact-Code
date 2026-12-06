package pe.redactcode.aplicacion.funcionalidades.bienvenida

import android.Manifest
import android.animation.ValueAnimator
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.School
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.R
import pe.redactcode.aplicacion.base.diseno.EntradaMarca
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.ControlSegmentado
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoEnCuadro
import pe.redactcode.aplicacion.base.diseno.componentes.IconoRedact
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.entradaSuave
import pe.redactcode.aplicacion.base.diseno.formaParaCristal
import pe.redactcode.aplicacion.base.diseno.rememberTransicionesRedact
import pe.redactcode.aplicacion.base.preferencias.ModoTema
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.modelo.NivelExperiencia

private data class Diapositiva(val icono: ImageVector, val titulo: String, val texto: String)

private val diapositivasBienvenida = listOf(
    Diapositiva(
        Icons.Outlined.Code,
        "Un editor pensado para tu teléfono",
        "Resaltado de sintaxis, pestañas, autocompletado y un teclado de símbolos para escribir código cómodamente."
    ),
    Diapositiva(
        Icons.Outlined.Psychology,
        "Errores que se entienden",
        "Cada error se explica en español, con su causa probable, un ejemplo corregido y una recomendación."
    ),
    Diapositiva(
        Icons.Outlined.School,
        "Aprende creando",
        "Retos con pruebas automáticas, proyectos guiados y repaso espaciado de tus fragmentos de código."
    ),
    Diapositiva(
        Icons.Outlined.Insights,
        "Tu progreso, en tu dispositivo",
        "Redact Code detecta tus dificultades y te recomienda qué practicar. Todo se guarda localmente."
    )
)

@Composable
fun PantallaBienvenida(alTerminar: () -> Unit, vm: BienvenidaViewModel = hiltViewModel()) {
    var paso by remember { mutableIntStateOf(0) }
    val movimiento = Redact.movimiento
    val transiciones = rememberTransicionesRedact()

    AndamioRedact { relleno ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(relleno)
                .imePadding()
        ) {
            AnimatedContent(
                targetState = paso,
                transitionSpec = {
                    when {
                        !movimiento.animaciones -> EnterTransition.None togetherWith ExitTransition.None
                        movimiento.reducirMovimiento ->
                            fadeIn(movimiento.duracion()) togetherWith fadeOut(movimiento.duracion())
                        targetState >= initialState -> transiciones.empujar.entra togetherWith transiciones.empujar.sale
                        else -> transiciones.volver.entra togetherWith transiciones.volver.sale
                    }
                },
                label = "bienvenida"
            ) { actual ->
                if (actual < diapositivasBienvenida.size) {
                    Presentacion(
                        d = diapositivasBienvenida[actual],
                        indice = actual,
                        total = diapositivasBienvenida.size,
                        alSiguiente = { paso++ },
                        alAtras = { if (paso > 0) paso-- },
                        alOmitir = { paso = diapositivasBienvenida.size }
                    )
                } else {
                    FormularioPerfil(
                        vm = vm,
                        alAtras = { paso = diapositivasBienvenida.lastIndex },
                        alTerminar = alTerminar
                    )
                }
            }
        }
    }
}

@Composable
private fun Presentacion(
    d: Diapositiva,
    indice: Int,
    total: Int,
    alSiguiente: () -> Unit,
    alAtras: () -> Unit,
    alOmitir: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val movimiento = Redact.movimiento
    val animarMarca = EntradaMarca.debeAnimarEntrada(
        true,
        movimiento.animaciones && !movimiento.reducirMovimiento,
        ValueAnimator.areAnimatorsEnabled()
    )

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = espacio.veinticuatro, vertical = espacio.dieciseis),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (indice > 0) {
                Boton(
                    texto = "Atrás",
                    alPulsar = alAtras,
                    estilo = EstiloBoton.Secundario,
                    tamano = TamanoBoton.Pequeno
                )
            } else {
                Spacer(Modifier)
            }
            Boton(
                texto = "Omitir",
                alPulsar = alOmitir,
                estilo = EstiloBoton.Secundario,
                tamano = TamanoBoton.Pequeno
            )
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(Modifier.height(espacio.dieciseis))
            if (indice == 0) {
                Image(
                    painterResource(R.drawable.logo_redact_baldosa),
                    contentDescription = "Logo de Redact Code",
                    modifier = Modifier
                        .size(116.dp)
                        .clip(Redact.formas.tarjeta)
                        .entradaSuave(
                            animarMarca,
                            duracionMs = 320,
                            desplazamiento = 0.dp,
                            escalaInicial = 0.94f,
                            clave = "bienvenida_logo"
                        )
                )
                Spacer(Modifier.height(espacio.dieciseis))
                BasicText(
                    "Redact Code",
                    style = tipos.tituloGrande.copy(color = colores.texto, textAlign = TextAlign.Center),
                    modifier = Modifier.entradaSuave(
                        animarMarca,
                        retardoMs = 80,
                        duracionMs = 240,
                        desplazamiento = 6.dp,
                        clave = "bienvenida_titulo"
                    )
                )
                Spacer(Modifier.height(espacio.cuatro))
                BasicText(
                    "Programa, aprende y crea desde cualquier lugar.",
                    style = tipos.subtitulo.copy(color = colores.texto, textAlign = TextAlign.Center),
                    modifier = Modifier.entradaSuave(
                        animarMarca,
                        retardoMs = 160,
                        duracionMs = 240,
                        desplazamiento = 6.dp,
                        clave = "bienvenida_lema"
                    )
                )
                Spacer(Modifier.height(espacio.veinticuatro))
            }
            Tarjeta(Modifier.widthIn(max = 440.dp)) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier
                            .size(56.dp)
                            .cristal(Redact.formas.tarjeta, NivelCristal.Control, conSombra = false),
                        contentAlignment = Alignment.Center
                    ) {
                        IconoRedact(d.icono, colores.acento, 28.dp)
                    }
                    Spacer(Modifier.height(espacio.dieciseis))
                    BasicText(
                        d.titulo,
                        style = tipos.titulo2.copy(color = colores.texto, textAlign = TextAlign.Center)
                    )
                    Spacer(Modifier.height(espacio.ocho))
                    BasicText(
                        d.texto,
                        style = tipos.cuerpo.copy(color = colores.textoSecundario, textAlign = TextAlign.Center)
                    )
                }
            }
            Spacer(Modifier.height(espacio.dieciseis))
        }
        Row(
            Modifier
                .testTag("indicadorPaginaBienvenida")
                .semantics { contentDescription = "Página ${indice + 1} de $total" },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(total) { i ->
                val seleccionada = i == indice
                val ancho by animateDpAsState(
                    targetValue = if (seleccionada) 20.dp else 6.dp,
                    animationSpec = if (movimiento.reducirMovimiento) snap() else movimiento.suave(),
                    label = "anchoIndicador_$i"
                )
                val color by animateColorAsState(
                    targetValue = if (seleccionada) colores.acento else colores.textoSecundario.copy(alpha = 0.45f),
                    animationSpec = movimiento.rapido(),
                    label = "colorIndicador_$i"
                )
                Box(
                    Modifier
                        .size(width = ancho, height = 6.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }
        Spacer(Modifier.height(espacio.veinte))
        Boton(
            texto = if (indice == total - 1) "Crear mi perfil" else "Continuar",
            alPulsar = alSiguiente,
            estilo = EstiloBoton.Principal,
            tamano = TamanoBoton.Grande,
            modifier = Modifier.widthIn(max = 440.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormularioPerfil(
    vm: BienvenidaViewModel,
    alAtras: () -> Unit,
    alTerminar: () -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var nivel by remember { mutableStateOf(NivelExperiencia.PRINCIPIANTE) }
    val lenguajes = remember { mutableStateListOf(Lenguaje.PYTHON) }
    var tema by remember { mutableStateOf(ModoTema.OSCURO) }
    var usarPin by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var confirmacion by remember { mutableStateOf("") }
    var biometria by remember { mutableStateOf(false) }
    var recordatorios by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var guardando by remember { mutableStateOf(false) }
    val permisoNotificaciones = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val alcance = rememberCoroutineScope()

    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val biometriaDisponible = vm.biometria.disponible()

    val errorPin = when {
        !usarPin -> null
        pin.isNotEmpty() && !vm.pinValido(pin) -> "Usa entre 4 y 8 dígitos"
        confirmacion.isNotEmpty() && confirmacion != pin -> "Los PIN no coinciden"
        else -> null
    }
    val valido = nombre.isNotBlank() && lenguajes.isNotEmpty() && (!usarPin || (vm.pinValido(pin) && pin == confirmacion))
    val opcionesTema = remember { listOf(ModoTema.OSCURO to "Oscuro", ModoTema.CLARO to "Claro", ModoTema.SISTEMA to "Sistema") }
    val indiceTema = opcionesTema.indexOfFirst { it.first == tema }.coerceAtLeast(0)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = espacio.dieciseis),
        verticalArrangement = Arrangement.spacedBy(espacio.dieciseis)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = espacio.margenPantalla),
            horizontalArrangement = Arrangement.Start
        ) {
            Boton(
                texto = "Atrás",
                alPulsar = alAtras,
                estilo = EstiloBoton.Secundario,
                tamano = TamanoBoton.Pequeno
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = espacio.margenPantalla),
            verticalArrangement = Arrangement.spacedBy(espacio.ocho)
        ) {
            BasicText(
                "Tu perfil",
                style = tipos.titulo1.copy(color = colores.texto)
            )
            BasicText(
                "Se guarda solo en este dispositivo. No necesitas crear una cuenta.",
                style = tipos.subtitulo.copy(color = colores.texto)
            )
        }
        CampoTexto(
            valor = nombre,
            alCambiar = { nombre = it },
            modifier = Modifier.padding(horizontal = espacio.margenPantalla),
            etiqueta = "¿Cómo te llamamos?",
            marcador = "Tu nombre",
            maximoCaracteres = 40
        )
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = espacio.margenPantalla),
            verticalArrangement = Arrangement.spacedBy(espacio.ocho)
        ) {
            BasicText(
                "EXPERIENCIA",
                modifier = Modifier.semantics { heading() },
                style = tipos.encabezadoSeccion.copy(color = colores.texto)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                verticalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                NivelExperiencia.entries.forEach { elemento ->
                    Etiqueta(
                        texto = elemento.nombreVisible,
                        activa = nivel == elemento,
                        alPulsar = { nivel = elemento }
                    )
                }
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = espacio.margenPantalla),
            verticalArrangement = Arrangement.spacedBy(espacio.ocho)
        ) {
            BasicText(
                "LENGUAJES QUE TE INTERESAN",
                modifier = Modifier.semantics { heading() },
                style = tipos.encabezadoSeccion.copy(color = colores.texto)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                verticalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                listOf(Lenguaje.PYTHON, Lenguaje.JAVASCRIPT, Lenguaje.HTML, Lenguaje.CSS).forEach { lenguaje ->
                    Etiqueta(
                        texto = lenguaje.nombreVisible,
                        activa = lenguaje in lenguajes,
                        alPulsar = {
                            if (lenguaje in lenguajes) {
                                lenguajes.remove(lenguaje)
                            } else {
                                lenguajes.add(lenguaje)
                            }
                        }
                    )
                }
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = espacio.margenPantalla),
            verticalArrangement = Arrangement.spacedBy(espacio.ocho)
        ) {
            BasicText(
                "TEMA",
                modifier = Modifier.semantics { heading() },
                style = tipos.encabezadoSeccion.copy(color = colores.texto)
            )
            ControlSegmentado(
                opciones = opcionesTema.map { it.second },
                seleccionada = indiceTema,
                alSeleccionar = { indice -> tema = opcionesTema[indice].first }
            )
        }
        GrupoLista(encabezado = "Seguridad y recordatorios") {
            Celda(
                titulo = "Proteger con PIN",
                subtitulo = "Opcional. Se pedirá al abrir la aplicación.",
                icono = { IconoEnCuadro(Icons.Outlined.Lock, colores.acento) },
                final = FinalCelda.Interruptor(
                    marcado = usarPin,
                    alCambiar = { usarPin = it }
                ),
                separador = true,
                alPulsar = { usarPin = !usarPin }
            )
            if (usarPin) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = espacio.dieciseis, vertical = espacio.doce),
                    verticalArrangement = Arrangement.spacedBy(espacio.doce)
                ) {
                    CampoTexto(
                        valor = pin,
                        alCambiar = { pin = it.filter(Char::isDigit).take(8) },
                        etiqueta = "PIN (4 a 8 dígitos)",
                        opcionesTeclado = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        transformacionVisual = PasswordVisualTransformation()
                    )
                    CampoTexto(
                        valor = confirmacion,
                        alCambiar = { confirmacion = it.filter(Char::isDigit).take(8) },
                        etiqueta = "Confirma tu PIN",
                        error = errorPin,
                        opcionesTeclado = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        transformacionVisual = PasswordVisualTransformation()
                    )
                }
                Celda(
                    titulo = "Desbloqueo biométrico",
                    subtitulo = if (biometriaDisponible) {
                        "Usa tu huella o rostro además del PIN"
                    } else {
                        "Este dispositivo no tiene biometría configurada"
                    },
                    final = FinalCelda.Interruptor(
                        marcado = biometria && biometriaDisponible,
                        alCambiar = { biometria = it },
                        habilitado = biometriaDisponible
                    ),
                    habilitado = biometriaDisponible,
                    separador = true,
                    alPulsar = if (biometriaDisponible) ({ biometria = !biometria }) else null
                )
            }
            Celda(
                titulo = "Recordatorios de repaso",
                subtitulo = "Una notificación diaria cuando tengas fragmentos por repasar",
                final = FinalCelda.Interruptor(
                    marcado = recordatorios,
                    alCambiar = { recordatorios = it }
                ),
                separador = false,
                alPulsar = { recordatorios = !recordatorios }
            )
        }
        error?.let { mensaje ->
            Box(
                Modifier
                    .padding(horizontal = espacio.margenPantalla)
                    .fillMaxWidth()
                    .cristal(Redact.formas.capsula, NivelCristal.Panel, conSombra = false, alfaMinimaSinDesenfoque = 0.95f)
                    .border(1.dp, colores.error.copy(alpha = 0.45f), formaParaCristal(Redact.formas.capsula))
                    .padding(horizontal = espacio.dieciseis, vertical = espacio.ocho)
            ) {
                BasicText(
                    mensaje,
                    style = tipos.nota.copy(color = colores.error, fontWeight = FontWeight.SemiBold)
                )
            }
        }
        Boton(
            texto = if (guardando) "Guardando…" else "Empezar",
            alPulsar = {
                guardando = true
                if (recordatorios && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                alcance.launch {
                    vm.finalizar(
                        nombre = nombre,
                        nivel = nivel,
                        lenguajes = lenguajes.toList(),
                        tema = tema,
                        pinNuevo = if (usarPin) pin else null,
                        usarBiometria = biometria,
                        recordatorios = recordatorios,
                        alTerminar = alTerminar,
                        alError = {
                            error = it
                            guardando = false
                        }
                    )
                }
            },
            estilo = EstiloBoton.Principal,
            tamano = TamanoBoton.Grande,
            habilitado = valido && !guardando,
            cargando = guardando,
            modifier = Modifier.padding(horizontal = espacio.margenPantalla)
        )
        Spacer(Modifier.height(espacio.ocho))
    }
}
