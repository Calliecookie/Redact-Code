package pe.redactcode.aplicacion.datos

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

fun LocalDate.comoDia(): Long = toEpochDay()
fun Long.comoFecha(): LocalDate = LocalDate.ofEpochDay(this)
fun Long.fechaDeMarca(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()
