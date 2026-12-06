package pe.redactcode.aplicacion.datos.asistente

import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.base.preferencias.ProveedorAgenteTipo
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.base.seguridad.AlmacenCredenciales
import pe.redactcode.aplicacion.datos.asistente.local.AlmacenModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.ProveedorLocal
import pe.redactcode.nucleo.agentes.PermisosAgente
import pe.redactcode.nucleo.agentes.ProveedorCompatibleOpenAI
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FabricaProveedoresAsistente @Inject constructor(
    private val credenciales: AlmacenCredenciales,
    private val preferencias: RepositorioPreferencias,
    private val proveedorAnthropic: ProveedorAsistenteAnthropic,
    private val almacenModeloLocal: AlmacenModeloLocal,
    private val proveedorLocal: ProveedorLocal
) : FabricaAsistente {
    override suspend fun obtener(): EstadoProveedorAsistente {
        val modeloLocal = almacenModeloLocal.modelo()
        if (almacenModeloLocal.activo() && modeloLocal != null) {
            val nombreModelo = modeloLocal.nombre.replace(Regex("\\.gguf$", RegexOption.IGNORE_CASE), "")
            return EstadoProveedorAsistente(proveedorLocal, null, "Redact AI · $nombreModelo")
        }
        val p = preferencias.actuales()
        if (!p.consentimientoIA) {
            return EstadoProveedorAsistente(
                null,
                "Activa el consentimiento para enviar código a un proveedor de IA en Ajustes › Inteligencia artificial"
            )
        }
        return when (p.proveedorAgente) {
            ProveedorAgenteTipo.ANTHROPIC -> {
                credenciales.leer(AlmacenCredenciales.CLAVE_IA)
                    ?: return EstadoProveedorAsistente(
                        null,
                        "Configura tu clave de API de Anthropic en Ajustes › Inteligencia artificial"
                    )
                val modelo = p.modeloIA.ifBlank { PreferenciasUsuario.MODELO_IA_PREDETERMINADO }
                EstadoProveedorAsistente(proveedorAnthropic, null, "Claude · $modelo")
            }
            ProveedorAgenteTipo.COMPATIBLE_OPENAI -> {
                if (p.urlCompatible.isBlank() || p.modeloCompatible.isBlank()) {
                    return EstadoProveedorAsistente(
                        null,
                        "Configura la dirección y el modelo del proveedor compatible en Ajustes › Inteligencia artificial"
                    )
                }
                ProveedorCompatibleOpenAI.validarUrl(p.urlCompatible)?.let {
                    return EstadoProveedorAsistente(null, it)
                }
                val clave = credenciales.leer(AlmacenCredenciales.CLAVE_COMPATIBLE)
                val proveedor = ProveedorAsistenteCompatible(
                    ProveedorCompatibleOpenAI("${p.modeloCompatible} (compatible)", p.urlCompatible, { clave }, p.modeloCompatible),
                    p.modeloCompatible
                )
                EstadoProveedorAsistente(proveedor, null, proveedor.nombre)
            }
        }
    }

    override suspend fun permisos(): PermisosAgente {
        val p = preferencias.actuales()
        return PermisosAgente(
            p.agenteLeerProyecto,
            p.agenteCrear,
            p.agenteModificar,
            p.agenteEliminar,
            p.agenteMaxArchivos,
            ejecutarComandos = p.agenteEjecutarComandos
        )
    }
}
