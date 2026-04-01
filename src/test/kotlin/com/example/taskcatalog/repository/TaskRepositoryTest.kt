package com.example.taskcatalog.repository

import com.example.taskcatalog.model.Task
import com.example.taskcatalog.model.TaskStatus
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.jdbc.support.GeneratedKeyHolder
import java.time.LocalDateTime
import java.util.*


class TaskRepositoryTest {
    private val jdbcClient = mockk<JdbcClient>()
    private val keyHolderFactory = mockk<KeyHolderFactory>()
    private val repository = TaskRepositoryImpl( keyHolderFactory, jdbcClient)

    private val task =
        Task(
            id = 1L,
            title = "Prepare report",
            description = "Desc",
            status = TaskStatus.NEW,
            createdAt = LocalDateTime.of(2026, 3, 26, 12, 0, 0),
            updatedAt = LocalDateTime.of(2026, 3, 26, 12, 0, 0),
        )

    @Test
    fun `findById uses where id and maps optional row`() {
        val stmt = mockk<JdbcClient.StatementSpec>()
        val rq = mockk<JdbcClient.MappedQuerySpec<Task>>()
        val sql = slot<String>()
        every { jdbcClient.sql(capture(sql)) } returns stmt
        every { stmt.param(7L) } returns stmt
        every { stmt.query(any<RowMapper<Task>>()) } returns rq
        every { rq.optional() } returns Optional.of(task)

        val result = repository.findById(7L)

        assertEquals(task, result)
        assertTrue(sql.captured.contains("FROM tasks"))
        assertTrue(sql.captured.contains("WHERE id = ?"))
    }

    @Test
    fun `findById returns null when empty`() {
        val stmt = mockk<JdbcClient.StatementSpec>()
        val rq = mockk<JdbcClient.MappedQuerySpec<Task>>()
        every { jdbcClient.sql(any()) } returns stmt
        every { stmt.param(1L) } returns stmt
        every { stmt.query(any<RowMapper<Task>>()) } returns rq
        every { rq.optional() } returns Optional.empty()

        assertNull(repository.findById(1L))
    }

    @Test
    fun `save runs insert returning`() {
        val newTask =
            task.copy(
                id = TaskRepositoryImpl.NEW_ID,
            )
        val keyHolder = mockk<GeneratedKeyHolder>()
        val stmt = mockk<JdbcClient.StatementSpec>()
        val sql = slot<String>()

        every { keyHolderFactory.newKeyHolder() } returns keyHolder
        every { keyHolder.key } returns 1
        every { jdbcClient.sql(capture(sql)) } returns stmt
        every { stmt.param(any<String>(), any()) } returns stmt
        every { stmt.update(any()) } returns 1

        val saved = repository.save(newTask)

        assertEquals(task, saved)
        assertTrue(sql.captured.uppercase().contains("INSERT"))
    }

    @Test
    fun `count without filter uses bare count`() {
        val stmt = mockk<JdbcClient.StatementSpec>()
        val rq = mockk<JdbcClient.MappedQuerySpec<Long>>()
        val sql = slot<String>()
        every { jdbcClient.sql(capture(sql)) } returns stmt
        every { stmt.query(any<RowMapper<Long>>()) } returns rq
        every { rq.single() } returns 5L

        val total = repository.count(null)

        assertEquals(5L, total)
        assertTrue(sql.captured.contains("COUNT(*)"))
        assertFalse(sql.captured.uppercase().contains("WHERE"))
        verify(exactly = 0) { stmt.param(any()) }
    }

    @Test
    fun `count with status adds where`() {
        val stmt = mockk<JdbcClient.StatementSpec>()
        val rq = mockk<JdbcClient.MappedQuerySpec<Long>>()
        val sql = slot<String>()
        every { jdbcClient.sql(capture(sql)) } returns stmt
        every { stmt.param(TaskStatus.DONE.name) } returns stmt
        every { stmt.query(any<RowMapper<Long>>()) } returns rq
        every { rq.single() } returns 2L

        val total = repository.count(TaskStatus.DONE)

        assertEquals(2L, total)
        assertTrue(sql.captured.contains("WHERE status = ?"))
    }
}
