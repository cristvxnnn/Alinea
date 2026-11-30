package com.example.alinea.data

import com.example.alinea.core.ElementoRutina
import com.example.alinea.core.Rutina
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

/** Serializa la secuencia de ejercicios conservando orden y tiempos individuales. */
class RutinasRepositorio(private val dao: RutinasDao) {
    fun observar(): Flow<List<Rutina>> = dao.observar().map { lista -> lista.map(::aModelo) }

    suspend fun guardar(rutina: Rutina) {
        val arreglo = JSONArray()
        rutina.elementos.forEach { e ->
            arreglo.put(
                JSONObject()
                    .put("ejercicioId", e.ejercicioId)
                    .put("segundosSostenidos", e.segundosSostenidos)
                    .put("descansoSegundos", e.descansoSegundos),
            )
        }
        dao.guardar(RutinaEntity(rutina.id, rutina.nombre, arreglo.toString(), rutina.creadaEnMs))
    }

    suspend fun eliminar(id: String) = dao.eliminar(id)

    private fun aModelo(e: RutinaEntity): Rutina {
        val arreglo = JSONArray(e.elementosJson)
        val elementos = (0 until arreglo.length()).map { i ->
            val o = arreglo.getJSONObject(i)
            ElementoRutina(
                ejercicioId = o.getString("ejercicioId"),
                segundosSostenidos = o.getInt("segundosSostenidos"),
                descansoSegundos = o.optInt("descansoSegundos", 10),
            )
        }
        return Rutina(e.id, e.nombre, elementos, e.creadaEnMs)
    }
}
