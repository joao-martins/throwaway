package todo

import kotlinx.serialization.Serializable

@Serializable
data class Todo(val id: Int, val title: String, val done: Boolean = false)

@Serializable
data class TodoRequest(val title: String, val done: Boolean = false)
