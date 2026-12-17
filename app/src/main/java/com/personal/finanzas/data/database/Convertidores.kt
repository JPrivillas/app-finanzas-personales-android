package com.personal.finanzas.data.database

import androidx.room.TypeConverter
import java.time.LocalDate

/**
 * Room solo sabe guardar tipos simples (números, texto...).
 * Estos convertidores le enseñan a guardar un LocalDate (fecha)
 * como un número: la cantidad de días desde el 01/01/1970.
 *
 * Ventaja: comparar fechas y filtrar por rangos es tan fácil como comparar números.
 */
class Convertidores {

    @TypeConverter
    fun fechaANumero(fecha: LocalDate?): Long? = fecha?.toEpochDay()

    @TypeConverter
    fun numeroAFecha(dias: Long?): LocalDate? = dias?.let { LocalDate.ofEpochDay(it) }
}
