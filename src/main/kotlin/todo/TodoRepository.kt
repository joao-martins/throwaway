package todo

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

class TodoRepository {
    private val todos = ConcurrentHashMap<Int, Todo>()
    private val nextId = AtomicInteger(1)

    fun all(): List<Todo> = todos.values.sortedBy { it.id }

    fun get(id: Int): Todo? = todos[id]

    fun add(request: TodoRequest): Todo {
        val todo = Todo(nextId.getAndIncrement(), request.title, request.done)
        todos[todo.id] = todo
        return todo
    }

    fun update(id: Int, request: TodoRequest): Todo? =
        todos.computeIfPresent(id) { _, existing -> existing.copy(title = request.title, done = request.done) }

    fun delete(id: Int): Boolean = todos.remove(id) != null
}
