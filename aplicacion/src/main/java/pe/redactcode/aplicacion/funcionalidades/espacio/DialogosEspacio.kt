package pe.redactcode.aplicacion.funcionalidades.espacio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import pe.redactcode.aplicacion.base.archivos.GestorArchivos
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Alerta
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.funcionalidades.editor.Comparacion
import pe.redactcode.aplicacion.funcionalidades.editor.ControladorEditores
import pe.redactcode.aplicacion.funcionalidades.editor.EditorViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.explorador.ExploradorEspacioViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.paleta.ComandoIde
import pe.redactcode.aplicacion.funcionalidades.espacio.paleta.ModoPaleta
import pe.redactcode.aplicacion.funcionalidades.espacio.paleta.PaletaComandos

@Composable
fun DialogosEspacio(
    paleta: ModoPaleta?,
    archivosProyecto: List<String>,
    comandos: List<ComandoIde>,
    comparacion: Comparacion?,
    dialogoFragmento: Boolean,
    dialogoNuevoArchivo: Boolean,
    confirmarSalida: Boolean,
    confirmarSalirSinGuardar: Boolean,
    archivosModificados: Int,
    vm: EditorViewModel,
    controlador: ControladorEditores,
    explorador: ExploradorEspacioViewModel,
    alCerrarPaleta: () -> Unit,
    alCerrarFragmento: () -> Unit,
    alCerrarNuevoArchivo: () -> Unit,
    alCerrarConfirmarSalida: () -> Unit,
    alGuardarYSalir: () -> Unit,
    alSolicitarSalirSinGuardar: () -> Unit,
    alCerrarConfirmarSalirSinGuardar: () -> Unit,
    alSalirSinGuardar: () -> Unit
) {
    paleta?.let { modo ->
        PaletaComandos(
            modoInicial = modo,
            archivos = archivosProyecto,
            comandos = comandos,
            simbolos = { vm.simbolosActivos() },
            alAbrirArchivo = { vm.abrir(it) },
            alIrALinea = { controlador.irA(it, 1) },
            alIrASimbolo = { controlador.irA(it.linea, it.columna) },
            alCerrar = alCerrarPaleta
        )
    }
    comparacion?.let { c ->
        DialogoPantallaCompleta("${c.izquierda} ↔ ${c.derecha}", vm::cerrarComparacion) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ResumenDiferencia(c.resultado.agregadas, c.resultado.eliminadas)
                }
                VisorDiferencias(c.resultado, Modifier.weight(1f))
            }
        }
    }
    if (dialogoFragmento) {
        val haySeleccion = remember { controlador.haySeleccion() || vm.cursor.value.seleccion.isNotBlank() }
        DialogoGuardarFragmento(
            haySeleccion = haySeleccion,
            alConfirmar = { titulo, etiquetas ->
                alCerrarFragmento()
                vm.guardarFragmento(titulo, etiquetas)
            },
            alCerrar = alCerrarFragmento
        )
    }
    if (dialogoNuevoArchivo) {
        DialogoNuevoArchivo(
            alConfirmar = { nombre ->
                alCerrarNuevoArchivo()
                explorador.crear("", nombre, false)
            },
            alCerrar = alCerrarNuevoArchivo
        )
    }
    AlertasSalidaEspacio(
        confirmarSalida = confirmarSalida,
        confirmarSalirSinGuardar = confirmarSalirSinGuardar,
        archivosModificados = archivosModificados,
        alCerrarConfirmarSalida = alCerrarConfirmarSalida,
        alGuardarYSalir = alGuardarYSalir,
        alSolicitarSalirSinGuardar = alSolicitarSalirSinGuardar,
        alCerrarConfirmarSalirSinGuardar = alCerrarConfirmarSalirSinGuardar,
        alSalirSinGuardar = alSalirSinGuardar
    )
}

@Composable
fun AlertasSalidaEspacio(
    confirmarSalida: Boolean,
    confirmarSalirSinGuardar: Boolean,
    archivosModificados: Int,
    alCerrarConfirmarSalida: () -> Unit,
    alGuardarYSalir: () -> Unit,
    alSolicitarSalirSinGuardar: () -> Unit,
    alCerrarConfirmarSalirSinGuardar: () -> Unit,
    alSalirSinGuardar: () -> Unit
) {
    Alerta(
        visible = confirmarSalida,
        titulo = "Cambios sin guardar",
        mensaje = "Hay archivos con cambios sin guardar. ¿Quieres guardarlos antes de salir?",
        alCerrar = alCerrarConfirmarSalida,
        botones = listOf(
            BotonAlerta("Guardar y salir", alGuardarYSalir, EstiloBotonAlerta.Principal),
            BotonAlerta("Salir sin guardar", alSolicitarSalirSinGuardar, EstiloBotonAlerta.Destructivo),
            BotonAlerta("Cancelar", alCerrarConfirmarSalida)
        )
    )
    Alerta(
        visible = confirmarSalirSinGuardar,
        titulo = "¿Salir sin guardar?",
        mensaje = "Se perderán los cambios de $archivosModificados archivo(s).",
        alCerrar = alCerrarConfirmarSalirSinGuardar,
        botones = listOf(
            BotonAlerta("Cancelar", alCerrarConfirmarSalirSinGuardar),
            BotonAlerta("Salir sin guardar", alSalirSinGuardar, EstiloBotonAlerta.Destructivo)
        )
    )
}

@Composable
fun DialogoNuevoArchivo(
    alConfirmar: (String) -> Unit,
    alCerrar: () -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    val error = if (nombre.isEmpty()) null else GestorArchivos.validarNombre(nombre, esArchivo = true)
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val forma = Redact.formas.tarjeta

    Dialog(
        onDismissRequest = alCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = espacio.veinticuatro)
                .widthIn(max = 420.dp)
                .shadow(16.dp, forma)
                .clip(forma)
                .background(colores.celda, forma)
                .border(1.dp, colores.separador, forma)
                .verticalScroll(rememberScrollState())
                .padding(espacio.veinte),
            verticalArrangement = Arrangement.spacedBy(espacio.doce)
        ) {
            BasicText(
                "Nuevo archivo",
                style = tipos.titulo3.copy(color = colores.texto),
                modifier = Modifier.semantics { heading() }
            )
            CampoTexto(
                valor = nombre,
                alCambiar = { nombre = it },
                marcador = "Nombre con extensión (por ejemplo main.py)",
                error = error
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                Boton(
                    texto = "Cancelar",
                    alPulsar = alCerrar,
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Secundario,
                    tamano = TamanoBoton.Mediano
                )
                Boton(
                    texto = "Aceptar",
                    alPulsar = { alConfirmar(nombre.trim()) },
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Principal,
                    tamano = TamanoBoton.Mediano,
                    habilitado = nombre.isNotBlank() && error == null
                )
            }
        }
    }
}

@Composable
fun DialogoGuardarFragmento(
    haySeleccion: Boolean,
    alConfirmar: (String, String) -> Unit,
    alCerrar: () -> Unit
) {
    var etiquetas by remember { mutableStateOf("") }
    var titulo by remember { mutableStateOf("") }
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val forma = Redact.formas.tarjeta

    Dialog(
        onDismissRequest = alCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = espacio.veinticuatro)
                .widthIn(max = 420.dp)
                .shadow(16.dp, forma)
                .clip(forma)
                .background(colores.celda, forma)
                .border(1.dp, colores.separador, forma)
                .verticalScroll(rememberScrollState())
                .padding(espacio.veinte),
            verticalArrangement = Arrangement.spacedBy(espacio.doce)
        ) {
            BasicText(
                "Guardar como fragmento",
                style = tipos.titulo3.copy(color = colores.texto),
                modifier = Modifier.semantics { heading() }
            )
            BasicText(
                if (haySeleccion) "Se guardará el texto seleccionado." else "Se guardará el archivo completo.",
                style = tipos.nota.copy(color = colores.textoSecundario)
            )
            CampoTexto(titulo, { titulo = it }, marcador = "Título")
            CampoTexto(etiquetas, { etiquetas = it }, marcador = "Etiquetas separadas por comas")
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                Boton(
                    texto = "Cancelar",
                    alPulsar = alCerrar,
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Secundario,
                    tamano = TamanoBoton.Mediano
                )
                Boton(
                    texto = "Guardar",
                    alPulsar = { alConfirmar(titulo, etiquetas) },
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Principal,
                    tamano = TamanoBoton.Mediano,
                    habilitado = titulo.isNotBlank()
                )
            }
        }
    }
}
