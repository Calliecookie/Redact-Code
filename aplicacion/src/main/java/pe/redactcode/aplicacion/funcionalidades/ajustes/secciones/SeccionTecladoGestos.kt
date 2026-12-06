package pe.redactcode.aplicacion.funcionalidades.ajustes.secciones

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.ControlSegmentado
import pe.redactcode.aplicacion.base.diseno.componentes.Deslizador
import pe.redactcode.aplicacion.base.diseno.componentes.DeslizadorRedact
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.preferencias.AccionSoltarTexto
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.ajustes.AjustesViewModel
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.TecladoInteligente
import kotlin.math.roundToInt

private object SeccionTecladoGestosConstantes {
    const val TIEMPO_TOMAR_MIN_MS = 250
    const val TIEMPO_TOMAR_MAX_MS = 800
    const val PASO_TIEMPO_TOMAR_MS = 50
}

@Composable
internal fun SeccionTecladoGestos(p: PreferenciasUsuario, vm: AjustesViewModel) {
    ControlesTecladoGestos(
        p = p,
        alCambiarOcultar = { v -> vm.cambiar { ocultarTecladoInactivo(v) } },
        alCambiarEspera = { v -> vm.cambiar { esperaTecladoSegundos(v) } },
        alCambiarBoton = { v -> vm.cambiar { botonSeguirEscribiendo(v) } },
        alCambiarVibracion = { v -> vm.cambiar { vibracionGestos(v) } },
        alCambiarDobleToque = { v -> vm.cambiar { dobleToqueMantener(v) } },
        alCambiarAlSoltar = { v -> vm.cambiar { alSoltarTexto(v) } },
        alCambiarTiempoTomar = { v -> vm.cambiar { tiempoTomarMs(v) } },
        alCambiarAjustarSangria = { v -> vm.cambiar { ajustarSangriaAlSoltar(v) } },
        alCambiarBarraJoystick = { v -> vm.cambiar { barraJoystick(v) } },
        alCambiarSeleccionInteligente = { v -> vm.cambiar { seleccionInteligente(v) } }
    )
}

@Composable
internal fun ControlesTecladoGestos(
    p: PreferenciasUsuario,
    alCambiarOcultar: (Boolean) -> Unit,
    alCambiarEspera: (Int) -> Unit,
    alCambiarBoton: (Boolean) -> Unit,
    alCambiarVibracion: (Boolean) -> Unit,
    alCambiarDobleToque: (Boolean) -> Unit = {},
    alCambiarAlSoltar: (AccionSoltarTexto) -> Unit = {},
    alCambiarTiempoTomar: (Int) -> Unit = {},
    alCambiarAjustarSangria: (Boolean) -> Unit = {},
    alCambiarBarraJoystick: (Boolean) -> Unit = {},
    alCambiarSeleccionInteligente: (Boolean) -> Unit = {}
) {
    val ocultar = p.ocultarTecladoInactivo
    val dobleToque = p.dobleToqueMantener
    val espacio = Redact.espacio
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(espacio.veinte)
    ) {
        GrupoLista(
            encabezado = "Teclado",
            pie = "Con un teclado físico conectado no se oculta nada."
        ) {
            Celda(
                titulo = "Ocultar al dejar de escribir",
                subtitulo = "El teclado se oculta solo y el cursor se queda donde estaba",
                final = FinalCelda.Interruptor(
                    marcado = ocultar,
                    alCambiar = alCambiarOcultar
                ),
                separador = true,
                alPulsar = { alCambiarOcultar(!ocultar) }
            )
            DeslizadorEspera(
                segundos = p.esperaTecladoSegundos,
                habilitado = ocultar,
                alCambiar = alCambiarEspera
            )
            Celda(
                titulo = "Botón «Seguir escribiendo»",
                subtitulo = "Aparece al ocultar el teclado y te devuelve a la misma línea",
                habilitado = ocultar,
                final = FinalCelda.Interruptor(
                    marcado = p.botonSeguirEscribiendo,
                    alCambiar = alCambiarBoton
                ),
                separador = true,
                alPulsar = { alCambiarBoton(!p.botonSeguirEscribiendo) }
            )
            Celda(
                titulo = "Vibración en gestos",
                subtitulo = "Una vibración suave al tomar o soltar texto",
                final = FinalCelda.Interruptor(
                    marcado = p.vibracionGestos,
                    alCambiar = alCambiarVibracion
                ),
                separador = false,
                alPulsar = { alCambiarVibracion(!p.vibracionGestos) }
            )
        }

        GrupoLista(
            encabezado = "Arrastrar texto",
            pie = "Un toque con otro dedo mientras arrastras cambia entre Mover y Copiar."
        ) {
            Celda(
                titulo = "Doble toque y mantener",
                subtitulo = "Toma una palabra o la selección actual para moverla o copiarla",
                final = FinalCelda.Interruptor(
                    marcado = dobleToque,
                    alCambiar = alCambiarDobleToque
                ),
                separador = true,
                alPulsar = { alCambiarDobleToque(!dobleToque) }
            )
            SelectorAlSoltar(
                actual = p.alSoltarTexto,
                habilitado = dobleToque,
                alCambiar = alCambiarAlSoltar
            )
            DeslizadorTiempoTomar(
                milisegundos = p.tiempoTomarMs,
                habilitado = dobleToque,
                alCambiar = alCambiarTiempoTomar
            )
            Celda(
                titulo = "Ajustar sangría al soltar",
                subtitulo = "Alinea las líneas completas al nivel de la línea de destino",
                habilitado = dobleToque,
                final = FinalCelda.Interruptor(
                    marcado = p.ajustarSangriaAlSoltar,
                    alCambiar = alCambiarAjustarSangria
                ),
                separador = false,
                alPulsar = { alCambiarAjustarSangria(!p.ajustarSangriaAlSoltar) }
            )
        }

        GrupoLista(
            encabezado = "Cursor y selección",
            pie = "Mantén la barra de símbolos medio segundo para mover el cursor; usa dos dedos para extender la selección."
        ) {
            Celda(
                titulo = "Barra de símbolos como joystick",
                subtitulo = "Convierte la barra en un panel táctil para mover el cursor con precisión",
                final = FinalCelda.Interruptor(
                    marcado = p.barraJoystick,
                    alCambiar = alCambiarBarraJoystick
                ),
                separador = true,
                alPulsar = { alCambiarBarraJoystick(!p.barraJoystick) }
            )
            Celda(
                titulo = "Selección inteligente",
                subtitulo = "Muestra botones para ampliar o reducir la selección por niveles",
                final = FinalCelda.Interruptor(
                    marcado = p.seleccionInteligente,
                    alCambiar = alCambiarSeleccionInteligente
                ),
                separador = false,
                alPulsar = { alCambiarSeleccionInteligente(!p.seleccionInteligente) }
            )
        }
    }
}

@Composable
private fun SelectorAlSoltar(
    actual: AccionSoltarTexto,
    habilitado: Boolean,
    alCambiar: (AccionSoltarTexto) -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val opciones = AccionSoltarTexto.entries
    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = if (habilitado) 1f else DeslizadorRedact.OPACIDAD_DESHABILITADO }
                .padding(horizontal = espacio.dieciseis, vertical = espacio.doce),
            verticalArrangement = Arrangement.spacedBy(espacio.ocho)
        ) {
            BasicText(
                "Al soltar",
                style = tipos.cuerpo.copy(color = colores.texto)
            )
            ControlSegmentado(
                opciones = opciones.map { it.nombreVisible },
                seleccionada = opciones.indexOf(actual).coerceAtLeast(0),
                alSeleccionar = { indice -> alCambiar(opciones[indice]) },
                habilitado = habilitado
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(start = espacio.dieciseis)
                .height(1.dp)
                .background(colores.separador)
        )
    }
}

@Composable
private fun DeslizadorTiempoTomar(
    milisegundos: Int,
    habilitado: Boolean,
    alCambiar: (Int) -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val pasos = (SeccionTecladoGestosConstantes.TIEMPO_TOMAR_MAX_MS - SeccionTecladoGestosConstantes.TIEMPO_TOMAR_MIN_MS) /
        SeccionTecladoGestosConstantes.PASO_TIEMPO_TOMAR_MS - 1
    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = if (habilitado) 1f else DeslizadorRedact.OPACIDAD_DESHABILITADO }
                .padding(horizontal = espacio.dieciseis, vertical = espacio.doce)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    "Tiempo para tomar",
                    modifier = Modifier.weight(1f),
                    style = tipos.cuerpo.copy(color = colores.texto)
                )
                Spacer(Modifier.width(espacio.ocho))
                BasicText(
                    "$milisegundos ms",
                    style = tipos.llamada.copy(color = colores.textoSecundario, fontWeight = FontWeight.SemiBold)
                )
            }
            Spacer(Modifier.height(espacio.cuatro))
            Deslizador(
                valor = milisegundos.toFloat(),
                alCambiar = { v ->
                    val redondeado = ((v / SeccionTecladoGestosConstantes.PASO_TIEMPO_TOMAR_MS).roundToInt() *
                        SeccionTecladoGestosConstantes.PASO_TIEMPO_TOMAR_MS)
                        .coerceIn(
                            SeccionTecladoGestosConstantes.TIEMPO_TOMAR_MIN_MS,
                            SeccionTecladoGestosConstantes.TIEMPO_TOMAR_MAX_MS
                        )
                    alCambiar(redondeado)
                },
                rango = SeccionTecladoGestosConstantes.TIEMPO_TOMAR_MIN_MS.toFloat()..SeccionTecladoGestosConstantes.TIEMPO_TOMAR_MAX_MS.toFloat(),
                pasos = pasos,
                habilitado = habilitado,
                descripcion = "Tiempo para tomar"
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(start = espacio.dieciseis)
                .height(1.dp)
                .background(colores.separador)
        )
    }
}

@Composable
private fun DeslizadorEspera(
    segundos: Int,
    habilitado: Boolean,
    alCambiar: (Int) -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    Column(
        Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (habilitado) 1f else DeslizadorRedact.OPACIDAD_DESHABILITADO }
            .padding(horizontal = espacio.dieciseis, vertical = espacio.doce)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                "Esperar",
                modifier = Modifier.weight(1f),
                style = tipos.cuerpo.copy(color = colores.texto)
            )
            Spacer(Modifier.width(espacio.ocho))
            BasicText(
                "$segundos s",
                style = tipos.llamada.copy(color = colores.textoSecundario, fontWeight = FontWeight.SemiBold)
            )
        }
        Spacer(Modifier.height(espacio.cuatro))
        Deslizador(
            valor = segundos.toFloat(),
            alCambiar = { alCambiar(it.toInt()) },
            rango = TecladoInteligente.ESPERA_MINIMA_SEGUNDOS.toFloat()..TecladoInteligente.ESPERA_MAXIMA_SEGUNDOS.toFloat(),
            pasos = TecladoInteligente.ESPERA_MAXIMA_SEGUNDOS - TecladoInteligente.ESPERA_MINIMA_SEGUNDOS - 1,
            habilitado = habilitado,
            descripcion = "Esperar"
        )
    }
}
