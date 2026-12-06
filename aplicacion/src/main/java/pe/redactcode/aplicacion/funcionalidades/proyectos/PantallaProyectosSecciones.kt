package pe.redactcode.aplicacion.funcionalidades.proyectos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.ControlSegmentado
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.EtiquetasRedact
import pe.redactcode.aplicacion.base.diseno.componentes.HojaInferior
import pe.redactcode.aplicacion.base.diseno.componentes.ListasRedact
import pe.redactcode.aplicacion.base.diseno.componentes.MenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.OpcionMenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.PosicionHoja
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoMenuContextual
import pe.redactcode.aplicacion.datos.PlantillaProyecto
import pe.redactcode.nucleo.modelo.Lenguaje
import java.text.DateFormat
import java.util.Date

private const val MAXIMO_CARACTERES_NOMBRE = 60
private const val MAXIMO_CARACTERES_DESCRIPCION = 140

private fun etiquetaCortaPlantilla(plantilla: PlantillaProyecto): String = when (plantilla) {
    PlantillaProyecto.PYTHON -> "Python"
    PlantillaProyecto.WEB -> "Web"
    PlantillaProyecto.JAVASCRIPT -> "JS"
    PlantillaProyecto.VACIO -> "Vacío"
}

@Composable
internal fun FilaProyecto(
    proyecto: ProyectoEntidad,
    cantidadArchivos: Int?,
    escalaAlta: Boolean,
    separador: Boolean,
    alAbrir: () -> Unit,
    alRenombrar: () -> Unit,
    alEliminar: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val lenguaje = Lenguaje.desdeClave(proyecto.lenguajePrincipal)
    val estadoMenu = rememberEstadoMenuContextual()
    val formatoFecha = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    val fechaTexto = remember(proyecto.modificadoEn) { formatoFecha.format(Date(proyecto.modificadoEn)) }
    val archivosTexto = cantidadArchivos?.takeIf { it > 0 }?.let {
        if (it == 1) "1 archivo" else "$it archivos"
    }
    val detalle = listOfNotNull(fechaTexto, archivosTexto).joinToString(" · ")
    val etiquetaOrigen = when (proyecto.origen) {
        ProyectoEntidad.ORIGEN_GUIADO -> "Guiado"
        ProyectoEntidad.ORIGEN_GITHUB -> "GitHub"
        else -> null
    }
    val opciones = remember(proyecto.id, proyecto.nombre) {
        listOf(
            OpcionMenuContextual(
                texto = "Renombrar",
                icono = Icons.Rounded.DriveFileRenameOutline,
                alPulsar = alRenombrar
            ),
            OpcionMenuContextual(
                texto = "Eliminar",
                icono = Icons.Rounded.Delete,
                destructiva = true,
                separadorAntes = true,
                alPulsar = alEliminar
            )
        )
    }

    Column(Modifier.fillMaxWidth()) {
        MenuContextual(
            opciones = opciones,
            estado = estadoMenu,
            alPulsar = alAbrir
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = ListasRedact.altoMinimoCelda)
                    .padding(
                        start = espacio.dieciseis,
                        end = espacio.ocho,
                        top = espacio.doce,
                        bottom = espacio.doce
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InsigniaLenguaje(lenguaje)
                Spacer(Modifier.width(espacio.doce))
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    BasicText(
                        proyecto.nombre,
                        style = tipos.destacado.copy(color = colores.texto),
                        maxLines = if (escalaAlta) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (proyecto.descripcion.isNotBlank()) {
                        BasicText(
                            proyecto.descripcion,
                            style = tipos.nota.copy(color = colores.textoSecundario),
                            maxLines = if (escalaAlta) 2 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicText(
                        detalle,
                        style = tipos.nota.copy(color = colores.textoSecundario)
                    )
                    if (etiquetaOrigen != null) {
                        Spacer(Modifier.height(espacio.cuatro))
                        Etiqueta(etiquetaOrigen)
                    }
                }
                Spacer(Modifier.width(espacio.cuatro))
                BotonIcono(
                    icono = Icons.Rounded.MoreVert,
                    descripcion = "Opciones de ${proyecto.nombre}",
                    alPulsar = { estadoMenu.abrir() }
                )
            }
        }
        if (separador) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = espacio.dieciseis + EtiquetasRedact.tamanoCuadro + espacio.doce)
                    .height(0.5.dp)
                    .background(colores.separador)
            )
        }
    }
}

@Composable
internal fun HojaNuevoProyecto(
    alCerrar: () -> Unit,
    alCrear: (String, String, PlantillaProyecto) -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    var nombre by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var plantilla by remember { mutableStateOf(PlantillaProyecto.PYTHON) }
    val plantillas = remember { PlantillaProyecto.entries }
    val opcionesPlantilla = remember { plantillas.map(::etiquetaCortaPlantilla) }
    val errorNombre = if (nombre.length > MAXIMO_CARACTERES_NOMBRE) "Máximo $MAXIMO_CARACTERES_NOMBRE caracteres" else null

    HojaInferior(
        visible = true,
        alCerrar = alCerrar,
        posicionInicial = PosicionHoja.Media,
        permitirCompleta = true
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                "Nuevo proyecto",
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
            CampoTexto(
                valor = nombre,
                alCambiar = { nombre = it },
                etiqueta = "Nombre",
                marcador = "Mi proyecto",
                error = errorNombre,
                maximoCaracteres = MAXIMO_CARACTERES_NOMBRE
            )
            CampoTexto(
                valor = descripcion,
                alCambiar = { descripcion = it },
                etiqueta = "Descripción (opcional)",
                marcador = "Para qué sirve este proyecto",
                maximoCaracteres = MAXIMO_CARACTERES_DESCRIPCION
            )
            Column(verticalArrangement = Arrangement.spacedBy(espacio.cuatro)) {
                BasicText(
                    "Plantilla",
                    modifier = Modifier.padding(start = espacio.cuatro),
                    style = tipos.nota.copy(color = colores.textoSecundario, fontWeight = FontWeight.SemiBold)
                )
                ControlSegmentado(
                    opciones = opcionesPlantilla,
                    seleccionada = plantillas.indexOf(plantilla),
                    alSeleccionar = { indice -> plantilla = plantillas[indice] }
                )
                BasicText(
                    plantilla.nombreVisible,
                    modifier = Modifier.padding(start = espacio.cuatro),
                    style = tipos.nota.copy(color = colores.textoSecundario)
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = espacio.cuatro),
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                Boton(
                    texto = "Cancelar",
                    alPulsar = alCerrar,
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Secundario
                )
                Boton(
                    texto = "Crear",
                    alPulsar = { alCrear(nombre, descripcion, plantilla) },
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Principal,
                    habilitado = nombre.isNotBlank() && errorNombre == null
                )
            }
        }
    }
}

@Composable
internal fun HojaRenombrarProyecto(
    nombreActual: String,
    alCerrar: () -> Unit,
    alRenombrar: (String) -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    var nombre by remember(nombreActual) { mutableStateOf(nombreActual) }
    val errorNombre = if (nombre.length > MAXIMO_CARACTERES_NOMBRE) "Máximo $MAXIMO_CARACTERES_NOMBRE caracteres" else null

    HojaInferior(
        visible = true,
        alCerrar = alCerrar,
        posicionInicial = PosicionHoja.Media,
        permitirCompleta = true
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                "Renombrar proyecto",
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
            CampoTexto(
                valor = nombre,
                alCambiar = { nombre = it },
                etiqueta = "Nombre",
                marcador = "Nombre del proyecto",
                error = errorNombre,
                maximoCaracteres = MAXIMO_CARACTERES_NOMBRE
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = espacio.cuatro),
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                Boton(
                    texto = "Cancelar",
                    alPulsar = alCerrar,
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Secundario
                )
                Boton(
                    texto = "Renombrar",
                    alPulsar = { alRenombrar(nombre.trim()) },
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Principal,
                    habilitado = nombre.isNotBlank() && errorNombre == null
                )
            }
        }
    }
}
