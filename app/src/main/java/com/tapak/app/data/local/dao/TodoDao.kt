package com.tapak.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.tapak.app.data.local.entity.TodoEntity
import com.tapak.app.data.local.model.TodoStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {

  @Query("SELECT * FROM todos ORDER BY isCompleted ASC, dueDateEpochDay ASC, priority DESC, id DESC")
  fun observeAllTodos(): Flow<List<TodoEntity>>

  @Query("SELECT * FROM todos WHERE dueDateEpochDay = :epochDay ORDER BY isCompleted ASC, priority DESC, id DESC")
  fun observeTodosForDate(epochDay: Long): Flow<List<TodoEntity>>

  @Query("SELECT * FROM todos WHERE id IN (:ids)")
  suspend fun getTodosByIds(ids: List<Long>): List<TodoEntity>

  @Query("SELECT * FROM todos WHERE id = :id LIMIT 1")
  suspend fun getTodoById(id: Long): TodoEntity?

  @Query(
    "SELECT * FROM todos WHERE status IN ('TO_DO', 'ON_GOING') ORDER BY dueDateEpochDay ASC, priority DESC, id DESC LIMIT :limit"
  )
  suspend fun getActiveTodosForWidget(limit: Int = 8): List<TodoEntity>

  @Query(
    "SELECT * FROM todos WHERE reminderType != 'OFF' AND status IN ('TO_DO', 'ON_GOING')"
  )
  suspend fun getTodosWithActiveReminders(): List<TodoEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTodo(todo: TodoEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTodos(todos: List<TodoEntity>): List<Long>

  @Update
  suspend fun updateTodo(todo: TodoEntity)

  @Delete
  suspend fun deleteTodo(todo: TodoEntity)

  @Query("DELETE FROM todos WHERE id IN (:ids)")
  suspend fun deleteTodosByIds(ids: List<Long>)

  @Query(
    "UPDATE todos SET status = :status, isCompleted = :isCompleted WHERE id = :id"
  )
  suspend fun updateTodoStatus(
    id: Long,
    status: TodoStatus,
    isCompleted: Boolean,
  )

  @Query(
    "UPDATE todos SET status = :status, isCompleted = :isCompleted WHERE id IN (:ids)"
  )
  suspend fun batchUpdateStatus(ids: List<Long>, status: TodoStatus, isCompleted: Boolean)
}
