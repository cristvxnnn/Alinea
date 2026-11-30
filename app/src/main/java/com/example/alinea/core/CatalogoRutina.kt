package com.example.alinea.core

/** Une el texto sencillo de la pantalla con los ejercicios que realmente existen. */
object CatalogoRutina {
    fun disponibles(retos: List<Reto>, tipo: TipoMomento): List<Reto> {
        val catalogo = retosConEspejos(retos)
        return when (tipo) {
            TipoMomento.PAUSA -> catalogo.filter { it.categoria == "Pausas Activas" }
            TipoMomento.YOGA -> catalogo.filter { it.categoria == "Yoga Básico" }
            TipoMomento.RETO -> catalogo.filter {
                it.categoria == "Fuerza" || it.id.startsWith("yoga_arbol_") ||
                    it.id.startsWith("yoga_guerrero_ii_")
            }
        }
    }

    fun categoriaDerivada(rutina: Rutina, categorias: Map<String, String>): String {
        val conteo = rutina.elementos.mapNotNull { categorias[it.ejercicioId] }.groupingBy { it }.eachCount()
        val maximo = conteo.values.maxOrNull() ?: return "Mixta"
        return conteo.filterValues { it == maximo }.keys.singleOrNull() ?: "Mixta"
    }

    /** Espejo temporal del árbol: transforma sus landmarks hasta que exista la entrada en JSON. */
    fun retosConEspejos(retos: List<Reto>): List<Reto> {
        if (retos.any { it.id == "yoga_arbol_derecho" }) return retos
        val izquierdo = retos.firstOrNull { it.id == "yoga_arbol_izquierdo" } ?: return retos
        val espejo = mapOf(
            11 to 12, 12 to 11, 13 to 14, 14 to 13, 15 to 16, 16 to 15,
            17 to 18, 18 to 17, 19 to 20, 20 to 19, 21 to 22, 22 to 21,
            23 to 24, 24 to 23, 25 to 26, 26 to 25, 27 to 28, 28 to 27,
            29 to 30, 30 to 29, 31 to 32, 32 to 31,
        )
        return retos + izquierdo.copy(
            id = "yoga_arbol_derecho",
            nombre = "Postura del Árbol (lado derecho)",
            instrucciones = "Apoya la pierna izquierda, sube el pie derecho al muslo y lleva los brazos arriba.",
            imagen = null,
            criterios = izquierdo.criterios.map { c -> c.copy(indices = c.indices.map { espejo[it] ?: it }) },
            pasos = izquierdo.pasos.map { paso ->
                paso.replace("izquierdo", "TEMP").replace("izquierda", "TEMP")
                    .replace("derecho", "izquierdo").replace("derecha", "izquierda")
                    .replace("TEMP", "derecho")
            },
        )
    }
}
