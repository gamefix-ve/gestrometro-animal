package com.gestrometro.animal.data

import kotlinx.coroutines.flow.Flow

class AnimalRepository(private val dao: AnimalDao) {

    val animales: Flow<List<Animal>> = dao.observarTodos()
    val total: Flow<Int> = dao.contarTodos()
    val enGestacion: Flow<Int> = dao.contarEnGestacion()
    val paridas: Flow<Int> = dao.contarParidas()

    suspend fun obtener(id: Long): Animal? = dao.obtener(id)
    suspend fun activosConRecordatorio(): List<Animal> = dao.obtenerConRecordatorioActivo()
    suspend fun todosUnaVez(): List<Animal> = dao.obtenerTodosUnaVez()
    suspend fun eliminarTodos() = dao.eliminarTodos()
    suspend fun insertar(animal: Animal): Long = dao.insertar(animal)
    suspend fun actualizar(animal: Animal) = dao.actualizar(animal)
    suspend fun eliminar(animal: Animal) = dao.eliminar(animal)
}
