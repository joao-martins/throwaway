package todo

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals

class ApplicationTest {
    private fun todoTest(block: suspend ApplicationTestBuilder.(HttpClient) -> Unit) = testApplication {
        application { module(TodoRepository()) }
        val client = createClient { install(ContentNegotiation) { json() } }
        block(client)
    }

    private suspend fun HttpClient.create(title: String): Todo =
        post("/todos") {
            contentType(ContentType.Application.Json)
            setBody(TodoRequest(title))
        }.body()

    @Test
    fun `health endpoint responds ok`() = todoTest { client ->
        assertEquals(HttpStatusCode.OK, client.get("/health").status)
    }

    @Test
    fun `list is empty initially`() = todoTest { client ->
        val todos: List<Todo> = client.get("/todos").body()
        assertEquals(emptyList(), todos)
    }

    @Test
    fun `create then fetch todo`() = todoTest { client ->
        val response = client.post("/todos") {
            contentType(ContentType.Application.Json)
            setBody(TodoRequest("buy milk"))
        }
        assertEquals(HttpStatusCode.Created, response.status)
        val created: Todo = response.body()
        assertEquals(Todo(1, "buy milk", done = false), created)

        val fetched: Todo = client.get("/todos/${created.id}").body()
        assertEquals(created, fetched)
        assertEquals(listOf(created), client.get("/todos").body<List<Todo>>())
    }

    @Test
    fun `update todo`() = todoTest { client ->
        val created = client.create("walk dog")

        val response = client.put("/todos/${created.id}") {
            contentType(ContentType.Application.Json)
            setBody(TodoRequest("walk dog", done = true))
        }

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(created.copy(done = true), response.body<Todo>())
    }

    @Test
    fun `delete todo`() = todoTest { client ->
        val created = client.create("temporary")

        assertEquals(HttpStatusCode.NoContent, client.delete("/todos/${created.id}").status)
        assertEquals(HttpStatusCode.NotFound, client.get("/todos/${created.id}").status)
        assertEquals(HttpStatusCode.NotFound, client.delete("/todos/${created.id}").status)
    }

    @Test
    fun `missing todo returns 404`() = todoTest { client ->
        assertEquals(HttpStatusCode.NotFound, client.get("/todos/99").status)
        val update = client.put("/todos/99") {
            contentType(ContentType.Application.Json)
            setBody(TodoRequest("ghost"))
        }
        assertEquals(HttpStatusCode.NotFound, update.status)
    }

    @Test
    fun `non-numeric id returns 400`() = todoTest { client ->
        assertEquals(HttpStatusCode.BadRequest, client.get("/todos/abc").status)
    }

    @Test
    fun `blank title is rejected`() = todoTest { client ->
        val response = client.post("/todos") {
            contentType(ContentType.Application.Json)
            setBody(TodoRequest("   "))
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    @Test
    fun `malformed body is rejected`() = todoTest { client ->
        val response = client.post("/todos") {
            contentType(ContentType.Application.Json)
            setBody("""{"nope": true}""")
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }
}
