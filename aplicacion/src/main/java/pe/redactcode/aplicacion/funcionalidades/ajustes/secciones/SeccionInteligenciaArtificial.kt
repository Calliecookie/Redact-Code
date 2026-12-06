package pe.redactcode.aplicacion.funcionalidades.ajustes.secciones

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.runtime.Composable
import pe.redactcode.aplicacion.base.diseno.ColoresIcono
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoEnCuadro
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.base.seguridad.AlmacenCredenciales
import pe.redactcode.aplicacion.funcionalidades.ajustes.AjustesViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.EdicionTexto
import pe.redactcode.aplicacion.funcionalidades.ajustes.NotaAjuste
import pe.redactcode.nucleo.agentes.ProveedorCompatibleOpenAI

@Composable
internal fun SeccionInteligenciaArtificial(
    p: PreferenciasUsuario,
    vm: AjustesViewModel,
    tieneClave: Boolean,
    tieneClaveCompatible: Boolean,
    alEditar: (EdicionTexto) -> Unit,
    alPedirConsentimiento: () -> Unit
) {
    NotaAjuste("El mentor funciona sin conexión con explicaciones locales. Opcionalmente puedes usar un proveedor de IA con tu propia clave: el código que consultes se enviará al proveedor, el uso puede tener costo y las claves se guardan cifradas en tu dispositivo.")

    GrupoLista(encabezado = "Claude (Anthropic)") {
        Celda(
            titulo = "Clave de API",
            subtitulo = if (tieneClave) "Configurada (cifrada)" else "Sin configurar",
            icono = { IconoEnCuadro(Icons.Rounded.Psychology, ColoresIcono.violeta) },
            final = FinalCelda.Chevron,
            separador = true,
            alPulsar = {
                alEditar(
                    EdicionTexto(
                        titulo = "Clave de API de Anthropic",
                        etiqueta = "Clave",
                        valor = "",
                        secreto = true,
                        validar = { if (it.length > 20) null else "La clave es demasiado corta" }
                    ) { vm.guardarClave(AlmacenCredenciales.CLAVE_IA, it) }
                )
            }
        )
        Celda(
            titulo = "Modelo",
            subtitulo = p.modeloIA,
            final = FinalCelda.Chevron,
            separador = tieneClave,
            alPulsar = {
                alEditar(
                    EdicionTexto("Modelo de Claude", "Identificador del modelo", p.modeloIA) { v ->
                        vm.cambiar { modeloIA(v) }
                    }
                )
            }
        )
        if (tieneClave) {
            Celda(
                titulo = "Eliminar clave",
                destructiva = true,
                separador = false,
                alPulsar = { vm.eliminarClaveIA() }
            )
        }
    }

    GrupoLista(
        encabezado = "Proveedor compatible con OpenAI",
        pie = "Se admite https://, o http:// solo para localhost, 127.0.0.1 o 10.0.2.2 (emulador). Funciona con servicios que implementan /chat/completions, incluidos servidores propios."
    ) {
        Celda(
            titulo = "Dirección del servicio",
            subtitulo = p.urlCompatible.ifBlank { "Sin configurar (ejemplo: https://api.ejemplo.com/v1)" },
            final = FinalCelda.Chevron,
            separador = true,
            alPulsar = {
                alEditar(
                    EdicionTexto(
                        titulo = "Dirección del servicio",
                        etiqueta = "URL base",
                        valor = p.urlCompatible,
                        validar = { ProveedorCompatibleOpenAI.validarUrl(it) }
                    ) { v -> vm.cambiar { urlCompatible(v) } }
                )
            }
        )
        Celda(
            titulo = "Modelo",
            subtitulo = p.modeloCompatible.ifBlank { "Sin configurar" },
            final = FinalCelda.Chevron,
            separador = true,
            alPulsar = {
                alEditar(
                    EdicionTexto("Modelo", "Identificador del modelo", p.modeloCompatible) { v ->
                        vm.cambiar { modeloCompatible(v) }
                    }
                )
            }
        )
        Celda(
            titulo = "Clave de API",
            subtitulo = if (tieneClaveCompatible) "Configurada (cifrada)" else "Sin configurar (opcional en servidores locales)",
            final = FinalCelda.Chevron,
            separador = tieneClaveCompatible,
            alPulsar = {
                alEditar(
                    EdicionTexto("Clave del proveedor", "Clave", "", secreto = true) {
                        vm.guardarClave(AlmacenCredenciales.CLAVE_COMPATIBLE, it)
                    }
                )
            }
        )
        if (tieneClaveCompatible) {
            Celda(
                titulo = "Eliminar clave",
                destructiva = true,
                separador = false,
                alPulsar = { vm.eliminarClaveCompatible() }
            )
        }
    }

    GrupoLista(encabezado = "Consentimiento") {
        Celda(
            titulo = "Permitir enviar código a proveedores de IA",
            subtitulo = if (p.consentimientoIA) "Consentimiento otorgado" else "Requiere tu consentimiento explícito",
            final = FinalCelda.Interruptor(
                marcado = p.consentimientoIA,
                alCambiar = { activo ->
                    if (activo) {
                        alPedirConsentimiento()
                    } else {
                        vm.cambiar {
                            consentimientoIA(false)
                            proveedorIA(PreferenciasUsuario.PROVEEDOR_IA_LOCAL)
                        }
                    }
                }
            ),
            separador = p.consentimientoIA,
            alPulsar = {
                if (!p.consentimientoIA) {
                    alPedirConsentimiento()
                } else {
                    vm.cambiar {
                        consentimientoIA(false)
                        proveedorIA(PreferenciasUsuario.PROVEEDOR_IA_LOCAL)
                    }
                }
            }
        )
        if (p.consentimientoIA) {
            val usandoClaude = p.proveedorIA == PreferenciasUsuario.PROVEEDOR_IA_ANTHROPIC && tieneClave
            Celda(
                titulo = "Usar Claude en el mentor",
                subtitulo = "Si no, el mentor usa explicaciones locales",
                final = FinalCelda.Interruptor(
                    marcado = usandoClaude,
                    alCambiar = { v ->
                        vm.cambiar {
                            proveedorIA(
                                if (v) PreferenciasUsuario.PROVEEDOR_IA_ANTHROPIC else PreferenciasUsuario.PROVEEDOR_IA_LOCAL
                            )
                        }
                    },
                    habilitado = tieneClave
                ),
                habilitado = tieneClave,
                separador = false,
                alPulsar = if (tieneClave) {
                    {
                        vm.cambiar {
                            proveedorIA(
                                if (p.proveedorIA != PreferenciasUsuario.PROVEEDOR_IA_ANTHROPIC) {
                                    PreferenciasUsuario.PROVEEDOR_IA_ANTHROPIC
                                } else {
                                    PreferenciasUsuario.PROVEEDOR_IA_LOCAL
                                }
                            )
                        }
                    }
                } else {
                    null
                }
            )
        }
    }
}
