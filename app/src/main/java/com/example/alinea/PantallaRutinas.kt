package com.example.alinea

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.example.alinea.core.ElementoRutina
import com.example.alinea.core.EstadoEjercicio
import com.example.alinea.core.Reto
import com.example.alinea.core.ResumenProgreso
import com.example.alinea.core.Rutina
import com.example.alinea.core.SolicitudRutina
import com.example.alinea.core.TipoMomento
import com.example.alinea.core.MetasDiarias
import com.example.alinea.data.RegistroSesion
import kotlinx.coroutines.delay

@Composable
fun PantallaRutinas(
    rutinas: List<Rutina>,
    nombresEjercicios: Map<String, String>,
    categoriasEjercicios: Map<String, String>,
    onArmarConAyuda: () -> Unit,
    onAbrir: (Rutina) -> Unit,
    onEliminar: (Rutina) -> Unit,
) {
    var filtroCategoria by remember { mutableStateOf("Todas") }
    var filtroDuracion by remember { mutableStateOf("Todas") }
    val categorias = remember(rutinas, categoriasEjercicios) {
        rutinas.flatMap { it.elementos }.mapNotNull { categoriasEjercicios[it.ejercicioId] }.distinct().sorted()
    }
    val filtradas = rutinas.filter { rutina ->
        val min = rutina.duracionSegundos / 60.0
        val duracion = when (filtroDuracion) {
            "Hasta 5 min" -> min <= 5.0
            "5 a 10 min" -> min > 5.0 && min <= 10.0
            "Más de 10 min" -> min > 10.0
            else -> true
        }
        val categoria = filtroCategoria == "Todas" ||
            com.example.alinea.core.CatalogoRutina.categoriaDerivada(rutina, categoriasEjercicios) == filtroCategoria
        duracion && categoria
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Mis rutinas", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Card(
            modifier = Modifier.fillMaxWidth().clickable { onArmarConAyuda() },
            shape = RoundedCornerShape(24.dp),
            colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(48.dp).background(Color.White.copy(alpha = .75f), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                    Text("＋", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Arma una rutina", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Elige ejercicios, ordénalos y empieza", style = MaterialTheme.typography.bodySmall)
                }
                Text("›", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
        if (rutinas.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Card(shape = RoundedCornerShape(24.dp), colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("✦", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                        Text("Tu primera rutina empieza aquí", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Selecciona los ejercicios que te gusten y crea una secuencia a tu medida.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            Text("Filtrar por categoría", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Opciones(listOf("Todas") + categorias + "Mixta", filtroCategoria, { filtroCategoria = it })
            Text("Duración", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Opciones(listOf("Todas", "Hasta 5 min", "5 a 10 min", "Más de 10 min"), filtroDuracion, { filtroDuracion = it })
            if (filtradas.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No hay rutinas con estos filtros. Prueba otra duración o categoría.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtradas, key = { it.id }) { rutina ->
                    Card(
                        Modifier.fillMaxWidth().clickable { onAbrir(rutina) },
                        shape = RoundedCornerShape(20.dp),
                        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(com.example.alinea.core.CatalogoRutina.categoriaDerivada(rutina, categoriasEjercicios).uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text(rutina.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EtiquetaRutina(duracionTexto(rutina.duracionSegundos))
                                EtiquetaRutina("${rutina.elementos.size} ejercicios")
                            }
                            val nombres = rutina.elementos.take(2).joinToString(" · ") { nombresEjercicios[it.ejercicioId] ?: it.ejercicioId }
                            Text(if (rutina.elementos.size > 2) "$nombres · +${rutina.elementos.size - 2}" else nombres, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            TextButton(onClick = { onEliminar(rutina) }) { Text("Eliminar rutina") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PantallaCriteriosRutina(
    retos: List<Reto>,
    onContinuar: (SolicitudRutina) -> Unit,
    onVolver: () -> Unit,
) {
    var minutos by remember { mutableStateOf(5) }
    var tipo by remember { mutableStateOf(TipoMomento.PAUSA) }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Arma tu rutina", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Una rutina a tu ritmo, con ejercicios que puedes elegir y ordenar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(shape = RoundedCornerShape(20.dp), colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("¿Cuánto tiempo tienes?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Opciones(listOf(3, 5, 10, 15), minutos, { minutos = it }, { "$it min" })
            }
        }
        Text("Elige el tipo de momento", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        TipoMomento.entries.forEach { opcion ->
            val seleccionado = tipo == opcion
            Card(
                Modifier.fillMaxWidth().clickable { tipo = opcion },
                shape = RoundedCornerShape(18.dp),
                colors = androidx.compose.material3.CardDefaults.cardColors(
                    containerColor = if (seleccionado) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(24.dp).background(if (seleccionado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                        if (seleccionado) Text("✓", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(opcion.titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(opcion.descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${com.example.alinea.core.CatalogoRutina.disponibles(retos, opcion).size} ejercicios", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Text("En el siguiente paso podrás elegir y ordenar los ejercicios.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onVolver) { Text("Volver") }
            Button(onClick = { onContinuar(SolicitudRutina(minutos, tipo)) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) { Text("Ver ejercicios") }
        }
    }
}

@Composable
fun PantallaEditorRutina(
    solicitud: SolicitudRutina,
    ejerciciosDisponibles: List<Reto>,
    seleccionados: List<ElementoRutina>,
    nombres: Map<String, String>,
    onAgregar: (Reto) -> Unit,
    onQuitar: (String) -> Unit,
    onAjustarTiempo: (String, Int) -> Unit,
    onMover: (Int, Int) -> Unit,
    onGuardar: (String) -> Unit,
    onVolver: () -> Unit,
) {
    var nombre by remember { mutableStateOf("Mi rutina") }
    val segundos = com.example.alinea.core.duracionEstimadaSegundos(seleccionados)
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text("Crea tu secuencia", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("${solicitud.tipoMomento.titulo}  ·  ${solicitud.duracionMinutos} min", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(shape = RoundedCornerShape(18.dp), colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Tu rutina", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${seleccionados.size} ejercicios · ${duracionTexto(segundos)}", style = MaterialTheme.typography.bodySmall)
                }
                Text("${seleccionados.size}", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
        if (seleccionados.isEmpty()) {
            Card(shape = RoundedCornerShape(16.dp), colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Text("Toca + Agregar en un ejercicio para empezar. Luego podrás arrastrarlo para ordenar la secuencia.", Modifier.padding(14.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            Text("MANTÉN Y ARRASTRA PARA ORDENAR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            ListaReordenable(seleccionados, nombres, onMover, onQuitar, onAjustarTiempo)
        }

        Text("Añadir ejercicios · ${ejerciciosDisponibles.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ejerciciosDisponibles, key = { it.id }) { reto ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(reto.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(reto.instrucciones, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                        TextButton(onClick = { onAgregar(reto) }) { Text("＋ Agregar") }
                    }
                }
            }
        }
        OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre de la rutina") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onVolver) { Text("Volver") }
            Button(enabled = seleccionados.isNotEmpty() && nombre.isNotBlank(), onClick = { onGuardar(nombre.trim()) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                Text("Guardar rutina")
            }
        }
    }
}

@Composable
private fun ListaReordenable(
    elementos: List<ElementoRutina>,
    nombres: Map<String, String>,
    onMover: (Int, Int) -> Unit,
    onQuitar: (String) -> Unit,
    onAjustarTiempo: (String, Int) -> Unit,
) {
    val listState = rememberLazyListState()
    val elementosActuales by rememberUpdatedState(elementos)
    val moverActual by rememberUpdatedState(onMover)
    var arrastrado by remember { mutableStateOf<String?>(null) }
    var desplazamiento by remember { mutableFloatStateOf(0f) }
    LazyColumn(state = listState, modifier = Modifier.heightIn(max = 230.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(elementos, key = { it.ejercicioId }) { elemento ->
            val estaArrastrando = arrastrado == elemento.ejercicioId
            Card(
                Modifier
                    .fillMaxWidth()
                    .zIndex(if (estaArrastrando) 1f else 0f)
                    .graphicsLayer { if (estaArrastrando) translationY = desplazamiento }
                    .pointerInput(elemento.ejercicioId) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { arrastrado = elemento.ejercicioId },
                            onDragEnd = { arrastrado = null; desplazamiento = 0f },
                            onDragCancel = { arrastrado = null; desplazamiento = 0f },
                        ) { _, delta ->
                            desplazamiento += delta.y
                            val actual = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == arrastrado }
                                ?: return@detectDragGesturesAfterLongPress
                            val centro = actual.offset + desplazamiento + actual.size / 2f
                            val destino = listState.layoutInfo.visibleItemsInfo.firstOrNull {
                                centro >= it.offset.toFloat() && centro <= (it.offset + it.size).toFloat()
                            } ?: return@detectDragGesturesAfterLongPress
                            val desde = elementosActuales.indexOfFirst { it.ejercicioId == arrastrado }
                            val hasta = elementosActuales.indexOfFirst { it.ejercicioId == destino.key }
                            if (desde >= 0 && hasta >= 0 && desde != hasta) {
                                moverActual(desde, hasta)
                                desplazamiento = 0f
                            }
                        }
                    },
                shape = RoundedCornerShape(16.dp),
                colors = androidx.compose.material3.CardDefaults.cardColors(
                    containerColor = if (estaArrastrando) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("☰", color = MaterialTheme.colorScheme.primary)
                        Text(nombres[elemento.ejercicioId] ?: elemento.ejercicioId, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { onAjustarTiempo(elemento.ejercicioId, -5) }) { Text("−5 s") }
                        EtiquetaRutina("${elemento.segundosSostenidos} s")
                        TextButton(onClick = { onAjustarTiempo(elemento.ejercicioId, 5) }) { Text("+5 s") }
                        TextButton(onClick = { onQuitar(elemento.ejercicioId) }) { Text("Quitar") }
                    }
                }
            }
        }
    }
}

@Composable
fun PantallaDetalleRutina(
    rutina: Rutina,
    nombresEjercicios: Map<String, String>,
    categoriasEjercicios: Map<String, String>,
    onVolver: () -> Unit,
    onEliminar: () -> Unit,
    onIniciar: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Tu rutina", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Text(rutina.nombre, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EtiquetaRutina(duracionTexto(rutina.duracionSegundos))
            EtiquetaRutina("${rutina.elementos.size} ejercicios")
            EtiquetaRutina(com.example.alinea.core.CatalogoRutina.categoriaDerivada(rutina, categoriasEjercicios))
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(rutina.elementos.withIndex().toList(), key = { it.value.ejercicioId }) { (indice, elemento) ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(34.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            Text("${indice + 1}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(nombresEjercicios[elemento.ejercicioId] ?: elemento.ejercicioId, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${elemento.segundosSostenidos} segundos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Button(onClick = onIniciar, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(18.dp)) { Text("Iniciar rutina", fontWeight = FontWeight.Bold) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onVolver) { Text("Volver") }
            TextButton(onClick = onEliminar) { Text("Eliminar rutina") }
        }
    }
}

private enum class EstadoEjecucion { EJERCICIO, DESCANSO, PAUSADA, COMPLETADA, INTERRUMPIDA }

@Composable
fun PantallaEjecucionRutina(
    rutina: Rutina,
    ejercicios: Map<String, Reto>,
    resumenHoy: ResumenProgreso,
    metas: MetasDiarias,
    registro: RegistroSesion,
    onInterrumpida: (ElementoRutina?, Int) -> Unit,
    onRutinaCompletada: () -> Unit,
    onSalir: () -> Unit,
) {
    var estado by remember(rutina.id) { mutableStateOf(EstadoEjecucion.EJERCICIO) }
    var indice by remember(rutina.id) { mutableIntStateOf(0) }
    var descansoRestante by remember(rutina.id) { mutableIntStateOf(0) }
    var confirmarFinalizar by remember { mutableStateOf(false) }
    var estadoAntesPausa by remember { mutableStateOf(EstadoEjecucion.EJERCICIO) }
    var parcial by remember { mutableIntStateOf(0) }

    fun pausar() {
        if (estado == EstadoEjecucion.EJERCICIO || estado == EstadoEjecucion.DESCANSO) {
            estadoAntesPausa = estado
            estado = EstadoEjecucion.PAUSADA
        }
    }

    fun continuar() {
        if (estado == EstadoEjecucion.PAUSADA) estado = estadoAntesPausa
    }

    val owner = LocalContext.current as? LifecycleOwner
    DisposableEffect(owner, estado) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && estado in setOf(EstadoEjecucion.EJERCICIO, EstadoEjecucion.DESCANSO)) {
                pausar()
            }
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }

    fun avanzar() {
        if (indice == rutina.elementos.lastIndex) {
            estado = EstadoEjecucion.COMPLETADA
            onRutinaCompletada()
        } else {
            indice++
            estado = EstadoEjecucion.EJERCICIO
        }
    }

    LaunchedEffect(estado) {
        while (estado == EstadoEjecucion.DESCANSO && descansoRestante > 0) {
            delay(1_000)
            if (estado != EstadoEjecucion.DESCANSO) break
            if (descansoRestante <= 1) {
                descansoRestante = 0
                indice++
                estado = EstadoEjecucion.EJERCICIO
            } else descansoRestante--
        }
    }

    BackHandler(enabled = estado in setOf(EstadoEjecucion.EJERCICIO, EstadoEjecucion.DESCANSO, EstadoEjecucion.PAUSADA)) {
        parcial = 0
        confirmarFinalizar = true
    }

    when (estado) {
        EstadoEjecucion.EJERCICIO, EstadoEjecucion.PAUSADA -> {
            if (estado == EstadoEjecucion.PAUSADA && estadoAntesPausa == EstadoEjecucion.DESCANSO) {
                Column(
                    Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center,
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                ) {
                    Text("Descanso en pausa", style = MaterialTheme.typography.headlineMedium)
                    Text("Quedan ${descansoRestante}s")
                    Button(onClick = { continuar() }) { Text("Continuar") }
                    TextButton(onClick = { parcial = 0; confirmarFinalizar = true }) { Text("Finalizar") }
                }
            } else {
                val elemento = rutina.elementos[indice]
                val reto = ejercicios[elemento.ejercicioId]?.copy(
                    tiempoObjetivo = elemento.segundosSostenidos.toDouble(),
                )
                if (reto != null) {
                val control = ControlesRutinaCamara(
                    pausada = estado == EstadoEjecucion.PAUSADA,
                    registroSesion = registro,
                    onPausar = { pausar() },
                    onContinuar = { continuar() },
                    onFinalizar = { segundos ->
                        parcial = segundos.toInt().coerceAtLeast(0)
                        confirmarFinalizar = true
                    },
                    onEjercicioCompletado = { avanzar() },
                    onDescansar = if (indice < rutina.elementos.lastIndex) {
                        { segundos -> descansoRestante = segundos; estado = EstadoEjecucion.DESCANSO }
                    } else null,
                    onSaltar = {
                        registro.registrar(reto.id, reto.tiempoObjetivo, 0.0, EstadoEjercicio.SALTADO)
                        avanzar()
                    },
                )
                PantallaCamara(
                    reto = reto,
                    onVolver = { control.onFinalizar(0.0) },
                    resumenHoy = resumenHoy,
                    metas = metas,
                    controlRutina = control,
                )
                } else {
                    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("No se encontró este ejercicio.")
                        Button(onClick = { parcial = 0; confirmarFinalizar = true }) { Text("Finalizar rutina") }
                    }
                }
            }
        }
        EstadoEjecucion.DESCANSO -> Box(
            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFEAF4FF), MaterialTheme.colorScheme.background))).padding(22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Card(shape = RoundedCornerShape(28.dp), colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("☕", style = MaterialTheme.typography.displaySmall)
                    Text("Tómate un momento", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("El siguiente ejercicio empieza cuando termine el tiempo o cuando tú decidas.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(duracionTexto(descansoRestante), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Button(onClick = {
                        descansoRestante = 0
                        indice++
                        estado = EstadoEjecucion.EJERCICIO
                    }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) { Text("Continuar ahora") }
                    TextButton(onClick = { parcial = 0; confirmarFinalizar = true }) { Text("Finalizar rutina") }
                }
            }
        }
        EstadoEjecucion.COMPLETADA -> Box(
            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFE4F6EF), MaterialTheme.colorScheme.background))).padding(22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Card(shape = RoundedCornerShape(28.dp), colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                Column(Modifier.fillMaxWidth().padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("✓", style = MaterialTheme.typography.displayMedium, color = Color(0xFF0E9F6E), fontWeight = FontWeight.Bold)
                    Text("¡Rutina completada!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Completaste ${rutina.elementos.size} ejercicios. Buen trabajo.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onSalir, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) { Text("Terminar") }
                }
            }
        }
        EstadoEjecucion.INTERRUMPIDA -> Column(
            Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center,
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
        ) {
            Text("Rutina finalizada", style = MaterialTheme.typography.headlineMedium)
            Text("La sesión quedó marcada como interrumpida.")
            Button(onClick = onSalir) { Text("Volver a mis rutinas") }
        }
    }

    if (confirmarFinalizar) {
        AlertDialog(
            onDismissRequest = { confirmarFinalizar = false },
            title = { Text("¿Finalizar la rutina?") },
            text = { Text("La sesión se guardará como interrumpida.") },
            confirmButton = {
                TextButton(onClick = {
                    val elementoActual = rutina.elementos.getOrNull(indice)
                    val esDescanso = estado == EstadoEjecucion.DESCANSO ||
                        (estado == EstadoEjecucion.PAUSADA && estadoAntesPausa == EstadoEjecucion.DESCANSO)
                    onInterrumpida(elementoActual.takeUnless { esDescanso }, parcial)
                    estado = EstadoEjecucion.INTERRUMPIDA
                    confirmarFinalizar = false
                }) { Text("Finalizar") }
            },
            dismissButton = { TextButton(onClick = { confirmarFinalizar = false }) { Text("Seguir") } },
        )
    }
}

@Composable
private fun <T> Opciones(valores: List<T>, seleccionado: T, alElegir: (T) -> Unit, texto: (T) -> String = { it.toString() }) {
    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(valores) { valor -> FilterChip(
            selected = valor == seleccionado,
            onClick = { alElegir(valor) },
            label = { Text(texto(valor), fontWeight = if (valor == seleccionado) FontWeight.SemiBold else FontWeight.Normal) },
            shape = RoundedCornerShape(14.dp),
        ) }
    }
}

@Composable
private fun EtiquetaRutina(texto: String) {
    Text(
        texto,
        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 5.dp),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
    )
}

private fun duracionTexto(segundos: Int): String =
    if (segundos < 60) "$segundos s" else "${segundos / 60} min ${segundos % 60} s"
