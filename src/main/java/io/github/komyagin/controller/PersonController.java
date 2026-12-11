package io.github.komyagin.controller;

import io.github.komyagin.model.Notice;
import io.github.komyagin.model.Person;
import io.github.komyagin.service.PersonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import javax.validation.Valid;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.net.URI;
import java.util.List;

@Path("/persons")
@Tag(name = "persons", description = "People who publish notices")
public class PersonController {

    private final PersonService people;

    /** Создаётся Jersey. */
    public PersonController() {
        this(new PersonService());
    }

    public PersonController(PersonService people) {
        this.people = people;
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "List all people", operationId = "listPersons")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "All people; an empty list if there are none",
            content = @Content(array = @ArraySchema(schema = @Schema(implementation = Person.class)))))
    public List<Person> list() {
        return people.findAll();
    }

    @GET
    @Path("/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "Get one person by id", operationId = "getPerson")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Person found",
                    content = @Content(schema = @Schema(implementation = Person.class))),
            @ApiResponse(responseCode = "404", description = "No such person")
    })
    public Person get(@PathParam("id") int id) {
        return people.findById(id).orElseThrow(() -> NotFound.forEntity("Person", id));
    }

    @GET
    @Path("/{id}/notices")
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "List notices of one person", operationId = "listPersonNotices")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notices of the person; empty list if they have none",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = Notice.class)))),
            @ApiResponse(responseCode = "404", description = "No such person")
    })
    public List<Notice> notices(@PathParam("id") int id) {
        if (!people.exists(id)) {
            throw NotFound.forEntity("Person", id);
        }
        return people.noticesOf(id);
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "Create a person", operationId = "createPerson")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Person created",
                    headers = @Header(name = "Location", description = "Address of the created person"),
                    content = @Content(schema = @Schema(implementation = Person.class))),
            @ApiResponse(responseCode = "400", description = "Malformed or invalid input")
    })
    public Response create(@Valid Person person) {
        Person created = people.create(person);
        // Относительный Location разрешён спецификацией HTTP. Абсолютный зависел бы
        // от того, за каким префиксом развёрнут WAR, поэтому его не подставляем.
        return Response.created(URI.create("persons/" + created.getId())).entity(created).build();
    }

    @PUT
    @Path("/{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "Replace a person", operationId = "updatePerson")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Updated person",
                    content = @Content(schema = @Schema(implementation = Person.class))),
            @ApiResponse(responseCode = "400", description = "Malformed or invalid input"),
            @ApiResponse(responseCode = "404", description = "No such person")
    })
    public Person update(@PathParam("id") int id, @Valid Person person) {
        // Идентификатор берётся из адреса, а не из тела: PUT адресный и идемпотентный,
        // и тело не должно переписывать чужую запись.
        person.setId(id);
        if (!people.update(person)) {
            throw NotFound.forEntity("Person", id);
        }
        return people.findById(id).orElseThrow(() -> NotFound.forEntity("Person", id));
    }

    @DELETE
    @Path("/{id}")
    @Operation(summary = "Delete a person together with their notices", operationId = "deletePerson")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Person deleted"),
            @ApiResponse(responseCode = "404", description = "No such person")
    })
    public Response delete(@PathParam("id") int id) {
        if (!people.delete(id)) {
            throw NotFound.forEntity("Person", id);
        }
        return Response.noContent().build();
    }
}
