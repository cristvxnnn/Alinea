package com.example.alinea

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.alinea.core.CatalogoRutina
import com.example.alinea.core.ElementoRutina
import com.example.alinea.core.Reto
import com.example.alinea.core.Rutina
import com.example.alinea.core.ResumenProgreso
import com.example.alinea.core.SolicitudRutina
import com.example.alinea.data.ProgresoAlcance
import com.example.alinea.data.ProgresoRepositorio
import com.example.alinea.data.RegistroSesion
import com.example.alinea.data.RutinasRepositorio
import com.example.alinea.core.EstadoEjercicio
import com.example.alinea.data.AppDatabase
import kotlinx.coroutines.launch
import java.util.UUID

private enum class VistaRutinas { LISTA, CRITERIOS, EDITOR, DETALLE, EJECUCION }

@Composable
fun RutinasRoute(
    repositorio: RutinasRepositorio,
    retos: List<Reto>,
    onEjecucionChanged: (Boolean) -> Unit,
    resumenHoy: ResumenProgreso,
    metas: com.example.alinea.core.MetasDiarias,
) {
    val contexto = LocalContext.current
    val rutinas by repositorio.observar().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val ejercicios = remember(retos) { CatalogoRutina.retosConEspejos(retos) }
    val nombres = remember(ejercicios) { ejercicios.associate { it.id to it.nombre } }
    val categorias = remember(ejercicios) { ejercicios.associate { it.id to it.categoria } }
    var vista by remember { mutableStateOf(VistaRutinas.LISTA) }
    var solicitud by remember { mutableStateOf<SolicitudRutina?>(null) }
    var disponibles by remember { mutableStateOf(emptyList<Reto>()) }
    var seleccionados by remember { mutableStateOf(emptyList<ElementoRutina>()) }
    var seleccionada by remember { mutableStateOf<Rutina?>(null) }
    var sesion by remember { mutableStateOf<RegistroSesion?>(null) }
    var sesionCerrada by remember { mutableStateOf(false) }

    SideEffect { onEjecucionChanged(vista == VistaRutinas.EJECUCION) }
    DisposableEffect(Unit) { onDispose { onEjecucionChanged(false) } }
    when (vista) {
        VistaRutinas.LISTA -> PantallaRutinas(
            rutinas = rutinas,
            nombresEjercicios = nombres,
            categoriasEjercicios = categorias,
            onArmarConAyuda = { vista = VistaRutinas.CRITERIOS },
            onAbrir = { seleccionada = it; vista = VistaRutinas.DETALLE },
            onEliminar = { rutina -> scope.launch { repositorio.eliminar(rutina.id) } },
        )
        VistaRutinas.CRITERIOS -> PantallaCriteriosRutina(
            retos = ejercicios,
            onContinuar = { peticion ->
                solicitud = peticion
                disponibles = CatalogoRutina.disponibles(ejercicios, peticion.tipoMomento)
                seleccionados = emptyList()
                vista = VistaRutinas.EDITOR
            },
            onVolver = { vista = VistaRutinas.LISTA },
        )
        VistaRutinas.EDITOR -> {
            val actual = solicitud
            if (actual == null) vista = VistaRutinas.CRITERIOS
            else PantallaEditorRutina(
                solicitud = actual,
                ejerciciosDisponibles = disponibles.filterNot { reto -> seleccionados.any { it.ejercicioId == reto.id } },
                seleccionados = seleccionados,
                nombres = nombres,
                onAgregar = { reto ->
                    seleccionados = seleccionados + ElementoRutina(
                        ejercicioId = reto.id,
                        segundosSostenidos = reto.tiempoObjetivo.toInt().coerceIn(5, 60),
                    )
                },
                onQuitar = { id -> seleccionados = seleccionados.filterNot { it.ejercicioId == id } },
                onAjustarTiempo = { id, cambio ->
                    seleccionados = seleccionados.map {
                        if (it.ejercicioId == id) it.copy(segundosSostenidos = (it.segundosSostenidos + cambio).coerceIn(5, 60)) else it
                    }
                },
                onMover = { desde, hasta ->
                    if (desde in seleccionados.indices && hasta in seleccionados.indices) {
                        val mutable = seleccionados.toMutableList()
                        val movido = mutable.removeAt(desde)
                        mutable.add(hasta, movido)
                        seleccionados = mutable
                    }
                },
                onGuardar = { nombre ->
                    val nueva = Rutina(UUID.randomUUID().toString(), nombre, seleccionados, System.currentTimeMillis())
                    scope.launch {
                        repositorio.guardar(nueva)
                        seleccionada = nueva
                        vista = VistaRutinas.DETALLE
                    }
                },
                onVolver = { vista = VistaRutinas.CRITERIOS },
            )
        }
        VistaRutinas.DETALLE -> {
            val actual = seleccionada
            if (actual == null) vista = VistaRutinas.LISTA
            else PantallaDetalleRutina(
                rutina = actual,
                nombresEjercicios = nombres,
                categoriasEjercicios = categorias,
                onVolver = { vista = VistaRutinas.LISTA },
                onEliminar = {
                    scope.launch { repositorio.eliminar(actual.id) }
                    seleccionada = null
                    vista = VistaRutinas.LISTA
                },
                onIniciar = {
                    sesion = RegistroSesion(
                        ProgresoRepositorio(AppDatabase.obtener(contexto).progresoDao()),
                        ProgresoAlcance.alcance,
                    )
                    sesionCerrada = false
                    vista = VistaRutinas.EJECUCION
                },
            )
        }
        VistaRutinas.EJECUCION -> {
            val actual = seleccionada
            if (actual == null) vista = VistaRutinas.LISTA
            else PantallaEjecucionRutina(
                rutina = actual,
                ejercicios = ejercicios.associateBy { it.id },
                resumenHoy = resumenHoy,
                metas = metas,
                registro = requireNotNull(sesion),
                onInterrumpida = { elemento, segundos ->
                    if (elemento != null) sesion?.registrar(elemento.ejercicioId, elemento.segundosSostenidos.toDouble(), segundos.toDouble(), EstadoEjercicio.INTERRUMPIDO)
                    sesion?.cerrar(completada = false)
                    sesionCerrada = true
                },
                onRutinaCompletada = {
                    sesion?.cerrar(completada = true)
                    sesionCerrada = true
                },
                onSalir = {
                    if (!sesionCerrada) sesion?.cerrar(completada = false)
                    sesion = null
                    vista = VistaRutinas.DETALLE
                },
            )
        }
    }
}
