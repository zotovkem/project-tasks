package com.example.taskcatalog.repository

import com.example.taskcatalog.model.Task
import com.example.taskcatalog.model.TaskStatus
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.sql.ResultSet
import java.time.LocalDateTime

@Repository
class TaskRepositoryImpl(
    private final val keyHolderFactory: KeyHolderFactory,
    private final val jdbcClient: JdbcClient) :TaskRepository {
    override fun save(task: Task): Task {
        require(task.id == NEW_ID) { "save() accepts only unsaved task (id == 0)" }
        val keyHolder = keyHolderFactory.newKeyHolder()
        jdbcClient
            .sql(
                """
                INSERT INTO tasks (title, description, status, created_at, updated_at) 
                VALUES (:title, :description, :status, :createdAt, :updatedAt)
                """.trimIndent()
            )
            .param("title", task.title)
            .param("description", task.description)
            .param("status", task.status.name)
            .param("createdAt", task.createdAt)
            .param("updatedAt", task.updatedAt)
            .update(keyHolder)

        return task.copy(id = keyHolder.key?.toLong() ?: 0L)
    }

    override fun findById(id: Long): Task? =
        jdbcClient
            .sql(
                """
                SELECT id, title, description, status, created_at, updated_at
                FROM tasks WHERE id = ?
                """.trimIndent(),
            ).param(id)
            .query { rs, _ -> mapRow(rs) }
            .optional()
            .orElse(null)

    override fun findAll(
        offset: Int,
        limit: Int,
        status: TaskStatus?,
    ): List<Task> =
        if (status == null) {
            jdbcClient
                .sql(
                    """
                    SELECT id, title, description, status, created_at, updated_at
                    FROM tasks
                    ORDER BY created_at DESC
                    LIMIT ? OFFSET ?
                    """.trimIndent(),
                ).param(limit)
                .param(offset)
                .query { rs, _ -> mapRow(rs) }
                .list()
        } else {
            jdbcClient
                .sql(
                    """
                    SELECT id, title, description, status, created_at, updated_at
                    FROM tasks
                    WHERE status = ?
                    ORDER BY created_at DESC
                    LIMIT ? OFFSET ?
                    """.trimIndent(),
                ).param(status.name)
                .param(limit)
                .param(offset)
                .query { rs, _ -> mapRow(rs) }
                .list()
        }

    override fun count(status: TaskStatus?): Long =
        if (status == null) {
            jdbcClient.sql("SELECT COUNT(*) FROM tasks").query { rs, _ -> rs.getLong(1) }.single()
        } else {
            jdbcClient
                .sql("SELECT COUNT(*) FROM tasks WHERE status = ?")
                .param(status.name)
                .query { rs, _ -> rs.getLong(1) }
                .single()
        }

    override fun updateStatus(
        id: Long,
        status: TaskStatus,
        updatedAt: LocalDateTime,
    ): Int =
        jdbcClient
            .sql(
                """
                UPDATE tasks SET status = ?, updated_at = ? WHERE id = ?
                """.trimIndent(),
            ).param(status.name)
            .param(updatedAt)
            .param(id)
            .update()

    override fun deleteById(id: Long): Int =
        jdbcClient
            .sql("DELETE FROM tasks WHERE id = ?")
            .param(id)
            .update()

    private fun mapRow(rs: ResultSet): Task =
        Task(
            id = rs.getLong("id"),
            title = rs.getString("title"),
            description = rs.getString("description"),
            status = TaskStatus.valueOf(rs.getString("status")),
            createdAt = rs.getObject("created_at", LocalDateTime::class.java),
            updatedAt = rs.getObject("updated_at", LocalDateTime::class.java),
        )

    companion object {
        const val NEW_ID = 0L
    }
}
