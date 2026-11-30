package com.example.alinea.core

/** Selecciones comprensibles que conectan con las categorías reales del catálogo. */
enum class TipoMomento(val titulo: String, val descripcion: String) {
    PAUSA("Pausa activa", "Movimientos breves para hacer una pausa"),
    YOGA("Yoga básico", "Una secuencia tranquila de posturas"),
    RETO("Fuerza y equilibrio", "Un pequeño reto con los ejercicios disponibles"),
}

data class SolicitudRutina(
    val duracionMinutos: Int,
    val tipoMomento: TipoMomento,
) {
    init { require(duracionMinutos in setOf(3, 5, 10, 15)) }
}

data class ElementoRutina(
    val ejercicioId: String,
    val segundosSostenidos: Int,
    val descansoSegundos: Int = 10,
)

data class Rutina(
    val id: String,
    val nombre: String,
    val elementos: List<ElementoRutina>,
    val creadaEnMs: Long,
) {
    val duracionSegundos: Int get() = duracionEstimadaSegundos(elementos)
}

fun duracionEstimadaSegundos(elementos: List<ElementoRutina>): Int =
    elementos.sumOf { it.segundosSostenidos }
