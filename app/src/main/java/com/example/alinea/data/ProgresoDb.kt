package com.example.alinea.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.alinea.core.EstadoEjercicio
import com.example.alinea.core.ResultadoEjercicio
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "sesiones")
data class SesionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val inicioMs: Long,
    val finMs: Long? = null,
    val estado: String,
)

@Entity(
    tableName = "resultados_ejercicio",
    foreignKeys = [ForeignKey(
        entity = SesionEntity::class,
        parentColumns = ["id"],
        childColumns = ["sesionId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("sesionId"), Index("dia")],
)
data class ResultadoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sesionId: Long,
    val ejercicioId: String,
    val dia: Long,
    val segundosObjetivo: Double,
    val segundosSostenidos: Double,
    val estado: String,
)

@Entity(tableName = "rutinas")
data class RutinaEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val elementosJson: String,
    val creadaEnMs: Long,
)

@Dao
interface ProgresoDao {
    @Insert suspend fun insertarSesion(sesion: SesionEntity): Long
    @Insert suspend fun insertarResultado(resultado: ResultadoEntity): Long
    @Query("UPDATE sesiones SET finMs = :finMs, estado = :estado WHERE id = :id")
    suspend fun cerrarSesion(id: Long, finMs: Long, estado: String)
    @Query("SELECT * FROM resultados_ejercicio")
    fun observarResultados(): Flow<List<ResultadoEntity>>
    @Query("DELETE FROM sesiones")
    suspend fun borrarSesiones()
}

@Dao
interface RutinasDao {
    @Query("SELECT * FROM rutinas ORDER BY creadaEnMs DESC")
    fun observar(): Flow<List<RutinaEntity>>
    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun guardar(rutina: RutinaEntity)
    @Query("DELETE FROM rutinas WHERE id = :id")
    suspend fun eliminar(id: String)
}

@Database(
    entities = [SesionEntity::class, ResultadoEntity::class, RutinaEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun progresoDao(): ProgresoDao
    abstract fun rutinasDao(): RutinasDao

    companion object {
        private val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS rutinas (
                    id TEXT NOT NULL PRIMARY KEY,
                    nombre TEXT NOT NULL,
                    elementosJson TEXT NOT NULL,
                    creadaEnMs INTEGER NOT NULL
                )""")
            }
        }

        @Volatile private var instancia: AppDatabase? = null

        fun obtener(context: Context): AppDatabase = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "alinea.db",
            ).addMigrations(MIGRACION_1_2).build().also { instancia = it }
        }
    }
}

class ProgresoRepositorio(private val dao: ProgresoDao) {
    fun observarResultados(): Flow<List<ResultadoEjercicio>> = dao.observarResultados().map { lista ->
        lista.map {
            ResultadoEjercicio(
                ejercicioId = it.ejercicioId,
                dia = it.dia,
                segundosObjetivo = it.segundosObjetivo,
                segundosSostenidos = it.segundosSostenidos,
                estado = EstadoEjercicio.valueOf(it.estado),
            )
        }
    }

    suspend fun iniciarSesion(ahoraMs: Long): Long =
        dao.insertarSesion(SesionEntity(inicioMs = ahoraMs, estado = "EN_CURSO"))

    suspend fun registrar(sesionId: Long, r: ResultadoEjercicio) {
        dao.insertarResultado(
            ResultadoEntity(
                sesionId = sesionId,
                ejercicioId = r.ejercicioId,
                dia = r.dia,
                segundosObjetivo = r.segundosObjetivo,
                segundosSostenidos = r.segundosSostenidos,
                estado = r.estado.name,
            ),
        )
    }

    suspend fun cerrarSesion(sesionId: Long, ahoraMs: Long, completada: Boolean) =
        dao.cerrarSesion(sesionId, ahoraMs, if (completada) "COMPLETADA" else "INTERRUMPIDA")

    suspend fun borrarHistorial() = dao.borrarSesiones()
}
