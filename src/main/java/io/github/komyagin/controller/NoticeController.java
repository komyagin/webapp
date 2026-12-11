package io.github.komyagin.controller;

import io.github.komyagin.model.Notice;
import io.github.komyagin.service.NoticeService;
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

@Path("/notices")
@Tag(name = "notices", description = "Classified notices")
public class NoticeController {

    private final NoticeService notices;

    /** Создаётся Jersey. */
    public NoticeController() {
        this(new NoticeService());
    }

    public NoticeController(NoticeService notices) {
        this.notices = notices;
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "List all notices", operationId = "listNotices")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "All notices; an empty list if there are none",
            content = @Content(array = @ArraySchema(schema = @Schema(implementation = Notice.class)))))
    public List<Notice> list() {
        return notices.findAll();
    }

    @GET
    @Path("/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "Get one notice by id", operationId = "getNotice")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notice found",
                    content = @Content(schema = @Schema(implementation = Notice.class))),
            @ApiResponse(responseCode = "404", description = "No such notice")
    })
    public Notice get(@PathParam("id") int id) {
        return notices.findById(id).orElseThrow(() -> NotFound.forEntity("Notice", id));
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "Create a notice", operationId = "createNotice")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Notice created",
                    headers = @Header(name = "Location", description = "Address of the created notice"),
                    content = @Content(schema = @Schema(implementation = Notice.class))),
            @ApiResponse(responseCode = "400", description = "Malformed or invalid input"),
            @ApiResponse(responseCode = "409", description = "There is no such person to publish the notice")
    })
    public Response create(@Valid Notice notice) {
        Notice created = notices.create(notice);
        // Относительный Location разрешён спецификацией HTTP. Абсолютный зависел бы
        // от того, за каким префиксом развёрнут WAR, поэтому его не подставляем.
        return Response.created(URI.create("notices/" + created.getId())).entity(created).build();
    }

    @PUT
    @Path("/{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "Replace a notice", operationId = "updateNotice")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Updated notice",
                    content = @Content(schema = @Schema(implementation = Notice.class))),
            @ApiResponse(responseCode = "400", description = "Malformed or invalid input"),
            @ApiResponse(responseCode = "404", description = "No such notice")
    })
    public Notice update(@PathParam("id") int id, @Valid Notice notice) {
        notice.setId(id);
        if (!notices.update(notice)) {
            throw NotFound.forEntity("Notice", id);
        }
        return notices.findById(id).orElseThrow(() -> NotFound.forEntity("Notice", id));
    }

    @DELETE
    @Path("/{id}")
    @Operation(summary = "Delete a notice", operationId = "deleteNotice")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Notice deleted"),
            @ApiResponse(responseCode = "404", description = "No such notice")
    })
    public Response delete(@PathParam("id") int id) {
        if (!notices.delete(id)) {
            throw NotFound.forEntity("Notice", id);
        }
        return Response.noContent().build();
    }
}
