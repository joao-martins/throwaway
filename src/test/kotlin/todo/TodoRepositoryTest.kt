package todo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TodoRepositoryTest {
    private val repository = TodoRepository()

    @Test
    fun `add assigns incrementing ids`() {
        val first = repository.add(TodoRequest("first"))
        val second = repository.add(TodoRequest("second"))

        assertEquals(1, first.id)
        assertEquals(2, second.id)
        assertEquals(listOf(first, second), repository.all())
    }

    @Test
    fun `update replaces title and done`() {
        val todo = repository.add(TodoRequest("write tests"))

        val updated = repository.update(todo.id, TodoRequest("write more tests", done = true))

        assertEquals(Todo(todo.id, "write more tests", done = true), updated)
        assertEquals(updated, repository.get(todo.id))
    }

    @Test
    fun `update of missing todo returns null`() {
        assertNull(repository.update(42, TodoRequest("nope")))
        assertTrue(repository.all().isEmpty())
    }

    @Test
    fun `delete removes todo`() {
        val todo = repository.add(TodoRequest("temporary"))

        assertTrue(repository.delete(todo.id))
        assertNull(repository.get(todo.id))
        assertFalse(repository.delete(todo.id))
    }
}
