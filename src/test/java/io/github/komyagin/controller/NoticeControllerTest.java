package io.github.komyagin.controller;

import io.github.komyagin.model.Category;
import io.github.komyagin.model.Notice;
import io.github.komyagin.service.NoticeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.ws.rs.NotFoundException;
import javax.ws.rs.core.Response;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NoticeControllerTest {

    private FakeRepositories.Notices notices;
    private NoticeController controller;

    @BeforeEach
    void setUp() {
        notices = new FakeRepositories.Notices();
        controller = new NoticeController(new NoticeService(notices));
    }

    private Notice newNotice() {
        Response response = controller.create(new Notice(0, 1, "Header", "Body", "+79000000000",
                null, null, Category.INDIVIDUAL));
        return (Notice) response.getEntity();
    }

    @Test
    void listIsSuccessfulEvenWhenEmpty() {
        assertEquals(List.of(), controller.list());
    }

    @Test
    void getReturnsExistingNotice() {
        Notice created = newNotice();

        assertEquals(created.getId(), controller.get(created.getId()).getId());
    }

    @Test
    void getUnknownNoticeIsNotFound() {
        assertThrows(NotFoundException.class, () -> controller.get(4242));
    }

    @Test
    void createReturnsTwoOhOneWithLocation() {
        Response response = controller.create(new Notice(0, 1, "Header", "Body", "+79000000000",
                null, null, Category.INDIVIDUAL));

        assertEquals(201, response.getStatus());
        assertNotNull(response.getLocation());
        assertEquals("notices/1", response.getLocation().toString());
    }

    @Test
    void updateReplacesNoticeAndReturnsIt() {
        Notice created = newNotice();
        created.setHeader("Changed");

        assertEquals("Changed", controller.update(created.getId(), created).getHeader());
    }

    @Test
    void updateOfUnknownNoticeIsNotFound() {
        Notice ghost = new Notice(9999, 1, "Header", "Body", "+79000000000",
                LocalDateTime.now(), LocalDateTime.now(), Category.INDIVIDUAL);

        assertThrows(NotFoundException.class, () -> controller.update(9999, ghost));
    }

    @Test
    void deleteReturnsNoContentThenNotFound() {
        Notice created = newNotice();

        assertEquals(204, controller.delete(created.getId()).getStatus());
        assertThrows(NotFoundException.class, () -> controller.delete(created.getId()));
    }

    @Test
    void deleteOfUnknownNoticeIsNotFound() {
        assertThrows(NotFoundException.class, () -> controller.delete(4242));
    }

    @Test
    void listReflectsCreatedNotices() {
        newNotice();
        newNotice();

        assertTrue(controller.list().size() == 2);
        assertEquals("Header", notices.stored.get(0).getHeader());
    }
}
