package com.gestrometro.animal.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AnimalDao {

    @Query("SELECT * FROM animales ORDER BY estadoGestacion DESC, fechaProbableParto ASC")
    fun observarTodos(): Flow<List<Animal>>

    @Query("SELECT COUNT(*) FROM animales")
    fun contarTodos(): Flow<Int>

    @Query("SELECT COUNT(*) FROM animales WHERE estadoGestacion = 1")
    fun contarEnGestacion(): Flow<Int>

    @Query("SELECT COUNT(*) FROM animales WHERE estadoGestacion = 0")
    fun contarParidas(): Flow<Int>

    @Query("SELECT * FROM animales WHERE id = :id")
    suspend fun obtener(id: Long): Animal?

    @Query("SELECT * FROM animales WHERE estadoGestacion = 1 AND recordatorioActivo = 1")
    suspend fun obtenerConRecordatorioActivo(): List<Animal>

    @Query("SELECT * FROM animales")
    suspend fun obtenerTodosUnaVez(): List<Animal>

    @Query("DELETE FROM animales")
    suspend fun eliminarTodos()

    @Insert
    suspend fun insertar(animal: Animal): Long

    @Update
    suspend fun actualizar(animal: Animal)

    @Delete
    suspend fun eliminar(animal: Animal)
}
