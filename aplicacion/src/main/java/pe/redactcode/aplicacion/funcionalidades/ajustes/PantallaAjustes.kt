package pe.redactcode.aplicacion.funcionalidades.ajustes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.base_datos.PerfilEntidad
import pe.redactcode.aplicacion.base.diseno.ColoresIcono
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.aparicion
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.CampoBusqueda
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.ContenedorAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoBarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoEnCuadro
import pe.redactcode.aplicacion.base.diseno.componentes.TipoAviso
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion
import pe.redactcode.aplicacion.funcionalidades.ajustes.apariencia.PantallaApariencia
import pe.redactcode.aplicacion.funcionalidades.espacio.extensiones.ExtensionesViewModel

private fun tipoAvisoAjustes(texto: String): TipoAviso = when {
    texto.contains("no se pudo", ignoreCase = true) ||
        texto.contains("incorrecto", ignoreCase = true) ||
        texto.contains("demasiados", ignoreCase = true) ||
        texto.contains("error", ignoreCase = true) -> TipoAviso.Error
    texto.contains("guardada", ignoreCase = true) ||
        texto.contains("actualizado", ignoreCase = true) ||
        texto.contains("restablecidos", ignoreCase = true) ||
        texto.contains("copia creada", ignoreCase = true) ||
        texto.contains("restaurados", ignoreCase = true) -> TipoAviso.Exito
    else -> TipoAviso.Informativo
}

@Composable
fun PantallaAjustes(
    alAbrirGitHub: () -> Unit,
    alReiniciar: () -> Unit,
    vm: AjustesViewModel = hiltViewModel(),
    extensionesVm: ExtensionesViewModel? = null
) {
    val p by vm.preferencias.collectAsStateWithLifecycle()
    val perfil by vm.perfil.collectAsStateWithLifecycle()
    val mensaje by vm.mensaje.collectAsStateWithLifecycle()
    val avisos = rememberEstadoAvisos()
    var seccionClave by rememberSaveable { mutableStateOf<String?>(null) }
    var consulta by rememberSaveable { mutableStateOf("") }
    val seccion = seccionClave?.let { c -> SeccionAjustes.entries.firstOrNull { it.name == c } }

    LaunchedEffect(mensaje) {
        mensaje?.let {
            avisos.mostrar(it, tipoAvisoAjustes(it))
            vm.mensaje.value = null
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val ancha = maxWidth >= 840.dp
        BackHandler(enabled = seccion != null && !ancha) { seccionClave = null }

        if (ancha) {
            val colores = Redact.colores
            val espacio = Redact.espacio
            val tipos = Redact.tipos
            val seccionActiva = seccion ?: SeccionAjustes.entries.first()

            AndamioRedact {
                Row(
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                ) {
                    Column(
                        Modifier
                            .width(320.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = espacio.dieciseis),
                        verticalArrangement = Arrangement.spacedBy(espacio.veinte)
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            BasicText(
                                "Ajustes",
                                modifier = Modifier
                                    .padding(horizontal = espacio.margenTituloGrande, vertical = espacio.ocho)
                                    .semantics { heading() },
                                style = tipos.tituloGrande.copy(color = colores.texto)
                            )
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = espacio.margenPantalla, vertical = espacio.cuatro)
                            ) {
                                CampoBusqueda(
                                    valor = consulta,
                                    alCambiar = { consulta = it },
                                    marcador = "Buscar"
                                )
                            }
                        }
                        ListaNavegacionAjustes(
                            perfil = perfil,
                            consulta = consulta,
                            seccionActiva = seccionActiva,
                            alSeleccionar = { seccionClave = it.name }
                        )
                    }
                    Box(Modifier.width(1.dp).fillMaxHeight().background(colores.separador))
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        ContenidoSeccion(
                            seccion = seccionActiva,
                            p = p,
                            vm = vm,
                            alAbrirGitHub = alAbrirGitHub,
                            alReiniciar = alReiniciar,
                            relleno = PaddingValues(top = espacio.ocho),
                            extensionesVm = extensionesVm,
                            mostrarEncabezadoSeccion = seccionActiva != SeccionAjustes.APARIENCIA && seccionActiva != SeccionAjustes.EXTENSIONES
                        )
                    }
                }
            }
        } else if (seccion == SeccionAjustes.APARIENCIA) {
            PantallaApariencia(
                preferencias = p,
                alCambiar = { vm.cambiar(it) },
                alVolver = { seccionClave = null },
                mostrarCabecera = true
            )
        } else if (seccion != null) {
            val estadoNavSeccion = rememberSaveable(seccion.name, saver = EstadoBarraNavegacion.Saver) {
                EstadoBarraNavegacion()
            }
            AndamioRedact(
                barraSuperior = {
                    BarraNavegacion(
                        titulo = seccion.titulo,
                        estado = estadoNavSeccion,
                        tituloAnterior = "Ajustes",
                        alVolver = { seccionClave = null },
                        tituloGrande = false
                    )
                }
            ) { relleno ->
                ContenidoSeccion(
                    seccion = seccion,
                    p = p,
                    vm = vm,
                    alAbrirGitHub = alAbrirGitHub,
                    alReiniciar = alReiniciar,
                    relleno = relleno,
                    extensionesVm = extensionesVm,
                    conexionDesplazamiento = estadoNavSeccion.conexionDesplazamiento
                )
            }
        } else {
            val estadoNav = rememberEstadoBarraNavegacion()
            val espacio = Redact.espacio
            val direccion = LocalLayoutDirection.current

            AndamioRedact(
                barraSuperior = {
                    BarraNavegacion(
                        titulo = "Ajustes",
                        estado = estadoNav,
                        tituloGrande = true,
                        busqueda = {
                            CampoBusqueda(
                                valor = consulta,
                                alCambiar = { consulta = it },
                                marcador = "Buscar"
                            )
                        }
                    )
                }
            ) { relleno ->
                Column(
                    Modifier
                        .fillMaxSize()
                        .nestedScroll(estadoNav.conexionDesplazamiento)
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = relleno.calculateStartPadding(direccion),
                            end = relleno.calculateEndPadding(direccion)
                        ),
                    verticalArrangement = Arrangement.spacedBy(espacio.veinte)
                ) {
                    Spacer(Modifier.height(relleno.calculateTopPadding() + espacio.ocho))
                    ListaNavegacionAjustes(
                        perfil = perfil,
                        consulta = consulta,
                        seccionActiva = null,
                        alSeleccionar = { seccionClave = it.name }
                    )
                    Spacer(Modifier.height(relleno.calculateBottomPadding() + espacio.veinticuatro))
                }
            }
        }

        ContenedorAvisos(avisos)
    }
}

@Composable
private fun ListaNavegacionAjustes(
    perfil: PerfilEntidad?,
    consulta: String,
    seccionActiva: SeccionAjustes?,
    alSeleccionar: (SeccionAjustes) -> Unit
) {
    val colores = Redact.colores

    if (consulta.isNotBlank()) {
        val resultados = remember(consulta) { buscarEnAjustes(consulta) }
        if (resultados.vacio) {
            EstadoVacio(
                icono = Icons.Rounded.SearchOff,
                titulo = "Sin resultados",
                descripcion = "No hay ajustes que coincidan con «${consulta.trim()}»."
            )
            return
        }
        if (resultados.secciones.isNotEmpty()) {
            GrupoLista(encabezado = "Secciones") {
                resultados.secciones.forEachIndexed { indice, s ->
                    FilaSeccionAjuste(
                        seccion = s,
                        activa = seccionActiva == s,
                        fondoActivo = colores.acentoSuave,
                        primero = indice == 0,
                        ultimo = indice == resultados.secciones.lastIndex,
                        separador = indice < resultados.secciones.lastIndex,
                        alPulsar = { alSeleccionar(s) }
                    )
                }
            }
        }
        if (resultados.opciones.isNotEmpty()) {
            val radio = Redact.formas.celda.radio
            GrupoLista(encabezado = "Opciones") {
                resultados.opciones.forEachIndexed { indice, opcion ->
                    val s = opcion.seccion
                    val activa = seccionActiva == s
                    val primero = indice == 0
                    val ultimo = indice == resultados.opciones.lastIndex
                    val formaFondo = RoundedCornerShape(
                        topStart = if (primero) radio else 0.dp,
                        topEnd = if (primero) radio else 0.dp,
                        bottomStart = if (ultimo) radio else 0.dp,
                        bottomEnd = if (ultimo) radio else 0.dp
                    )
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(formaFondo)
                            .background(if (activa) colores.acentoSuave else Color.Transparent)
                    ) {
                        Celda(
                            titulo = opcion.titulo,
                            subtitulo = s.titulo,
                            icono = { IconoEnCuadro(s.icono, s.color) },
                            final = FinalCelda.Chevron,
                            separador = !ultimo,
                            alPulsar = { alSeleccionar(s) }
                        )
                    }
                }
            }
        }
        return
    }

    val nombrePerfil = perfil?.nombre?.ifBlank { "Tu perfil" } ?: "Tu perfil"
    GrupoLista(modifier = Modifier.aparicion(0)) {
        val activa = seccionActiva == SeccionAjustes.GENERAL
        val formaPerfil = RoundedCornerShape(Redact.formas.celda.radio)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(formaPerfil)
                .background(if (activa) colores.acentoSuave else Color.Transparent)
        ) {
            Celda(
                titulo = nombrePerfil,
                subtitulo = "Perfil, racha y copias de seguridad",
                icono = { IconoEnCuadro(Icons.Rounded.Person, ColoresIcono.azul) },
                final = FinalCelda.Chevron,
                separador = false,
                alPulsar = { alSeleccionar(SeccionAjustes.GENERAL) }
            )
        }
    }

    GrupoAjustes.entries.forEachIndexed { indiceGrupo, grupo ->
        val secciones = SeccionAjustes.entries.filter { it.grupo == grupo }
        GrupoLista(
            modifier = Modifier.aparicion(indiceGrupo + 1),
            encabezado = grupo.titulo
        ) {
            secciones.forEachIndexed { indice, s ->
                FilaSeccionAjuste(
                    seccion = s,
                    activa = seccionActiva == s,
                    fondoActivo = colores.acentoSuave,
                    primero = indice == 0,
                    ultimo = indice == secciones.lastIndex,
                    separador = indice < secciones.lastIndex,
                    alPulsar = { alSeleccionar(s) }
                )
            }
        }
    }
}

@Composable
private fun FilaSeccionAjuste(
    seccion: SeccionAjustes,
    activa: Boolean,
    fondoActivo: Color,
    primero: Boolean,
    ultimo: Boolean,
    separador: Boolean,
    alPulsar: () -> Unit
) {
    val radio = Redact.formas.celda.radio
    val formaFondo = RoundedCornerShape(
        topStart = if (primero) radio else 0.dp,
        topEnd = if (primero) radio else 0.dp,
        bottomStart = if (ultimo) radio else 0.dp,
        bottomEnd = if (ultimo) radio else 0.dp
    )
    Box(
        Modifier
            .fillMaxWidth()
            .clip(formaFondo)
            .background(if (activa) fondoActivo else Color.Transparent)
            .semantics { if (activa) selected = true }
    ) {
        Celda(
            titulo = seccion.titulo,
            subtitulo = seccion.descripcion,
            icono = { IconoEnCuadro(seccion.icono, seccion.color) },
            final = FinalCelda.Chevron,
            separador = separador,
            alPulsar = alPulsar
        )
    }
}
