package todo

import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.RoutingCall
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.server.routing.routing

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
    embeddedServer(Netty, port = port) { module() }.start(wait = true)
}

fun Application.module(repository: TodoRepository = TodoRepository()) {
    install(ContentNegotiation) { json() }
    install(StatusPages) {
        exception<BadRequestException> { call, cause ->
            call.respond(HttpStatusCode.BadRequest, mapOf("error" to (cause.message ?: "Bad request")))
        }
    }

    routing {
        get("/health") { call.respond(mapOf("status" to "ok")) }

        route("/todos") {
            get { call.respond(repository.all()) }

            post {
                val request = call.receiveValid()
                call.respond(HttpStatusCode.Created, repository.add(request))
            }

            get("/{id}") {
                val todo = repository.get(call.todoId())
                    ?: return@get call.respond(HttpStatusCode.NotFound)
                call.respond(todo)
            }

            put("/{id}") {
                val id = call.todoId()
                val request = call.receiveValid()
                val todo = repository.update(id, request)
                    ?: return@put call.respond(HttpStatusCode.NotFound)
                call.respond(todo)
            }

            delete("/{id}") {
                if (repository.delete(call.todoId())) {
                    call.respond(HttpStatusCode.NoContent)
                } else {
                    call.respond(HttpStatusCode.NotFound)
                }
            }
        }
    }
}

private fun RoutingCall.todoId(): Int =
    parameters["id"]?.toIntOrNull() ?: throw BadRequestException("id must be an integer")

private suspend fun RoutingCall.receiveValid(): TodoRequest {
    val request = receive<TodoRequest>()
    if (request.title.isBlank()) throw BadRequestException("title must not be blank")
    return request
}
