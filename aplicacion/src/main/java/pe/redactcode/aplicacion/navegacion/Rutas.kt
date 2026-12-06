package pe.redactcode.aplicacion.navegacion

import kotlinx.serialization.Serializable

@Serializable
data object Inicio

@Serializable
data object Proyectos

@Serializable
data object Aprender

@Serializable
data object Practica

@Serializable
data object Mas

@Serializable
data class Editor(val proyectoId: Long, val ruta: String? = null)

@Serializable
data class Reto(val retoId: String)

@Serializable
data class Guiado(val guiadoId: String)

@Serializable
data object Progreso

@Serializable
data object Mentor

@Serializable
data object Fragmentos

@Serializable
data class Fragmento(val fragmentoId: Long = 0)

@Serializable
data object Repaso

@Serializable
data object GitHub

@Serializable
data class Publicar(val proyectoId: Long, val ruta: String = "")

@Serializable
data object Ajustes

val destinosPestana: List<Any> = listOf(Inicio, Proyectos, Aprender, Practica, Mas)

private const val DESTINO_REPASO = "repaso"

fun destinoDeExtra(extra: String?): Any? = if (extra == DESTINO_REPASO) Repaso else null
