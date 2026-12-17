package com.personal.finanzas.util

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Utilidades para mostrar fechas y convertirlas para el calendario (DatePicker). */
object FormatoFecha {

    private val formatoCorto = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    // Nombres escritos a mano para que siempre salgan igual en cualquier teléfono
    private val MESES = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )
    private val MESES_CORTOS = listOf(
        "Ene", "Feb", "Mar", "Abr", "May", "Jun",
        "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"
    )

    /** 2026-09-18 -> "18/09/2026" */
    fun formatear(fecha: LocalDate): String = fecha.format(formatoCorto)

    /** 2026-09-18 -> "18 Sep" */
    fun diaMes(fecha: LocalDate): String = "${fecha.dayOfMonth} ${MESES_CORTOS[fecha.monthValue - 1]}"

    /**
     * Igual que diaMes, pero más cercano en el día a día:
     * "Hoy", "Ayer", "Mañana" y, para el resto, "18 Sep".
     */
    fun diaRelativo(fecha: LocalDate, hoy: LocalDate = LocalDate.now()): String = when (fecha) {
        hoy -> "Hoy"
        hoy.minusDays(1) -> "Ayer"
        hoy.plusDays(1) -> "Mañana"
        else -> diaMes(fecha)
    }

    /** 9 -> "Septiembre" */
    fun nombreMes(mes: Int): String = MESES[mes - 1]

    /** 2026-09-18 -> "Septiembre 2026" */
    fun mesAnio(fecha: LocalDate): String = "${nombreMes(fecha.monthValue)} ${fecha.year}"

    /** YearMonth(2026, 9) -> "Septiembre 2026" */
    fun mesAnio(mes: YearMonth): String = "${nombreMes(mes.monthValue)} ${mes.year}"

    /**
     * El calendario de Material 3 trabaja con milisegundos en hora UTC.
     * Estas dos funciones convierten entre LocalDate y esos milisegundos.
     */
    fun aMilisegundos(fecha: LocalDate): Long =
        fecha.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun desdeMilisegundos(milisegundos: Long): LocalDate =
        Instant.ofEpochMilli(milisegundos).atZone(ZoneOffset.UTC).toLocalDate()
}
