package com.securecourse.backend;

import com.securecourse.backend.auth.AuthService;
import com.securecourse.backend.comments.CommentService;
import com.securecourse.backend.course.CourseRepository;
import com.securecourse.backend.course.FileService;
import com.securecourse.backend.toggles.ToggleService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Each protection is tested twice: switched on it stops the attack, switched off the attack works. */
@SpringBootTest
class SecurityTogglesTest {

    private static final String INJECTED_NAME = "' OR '1'='1";
    private static final String SCRIPT = "<img src=x onerror=alert(1)>";

    @Autowired
    private ToggleService toggles;
    @Autowired
    private AuthService auth;
    @Autowired
    private CommentService comments;
    @Autowired
    private FileService files;
    @Autowired
    private CourseRepository courses;

    private Long courseId;

    @BeforeEach
    void findCourse() {
        courseId = courses.findAll().get(0).getId();
    }

    @AfterEach
    void switchEverythingOn() {
        toggles.getAllToggles().keySet().forEach(key -> toggles.updateToggle(key, true));
    }

    @Test
    void everythingIsProtectedAtTheStart() {
        assertFalse(toggles.getAllToggles().containsValue(false));
    }

    @Test
    void onlyTheRightPasswordWorks() {
        assertNotNull(auth.login("admin", "password"));
        assertNull(auth.login("admin", "wrong"));
    }

    @Test
    void sqlInjectionIsStopped() {
        assertNull(auth.login(INJECTED_NAME, "anything"));
    }

    @Test
    void sqlInjectionWorksWithoutProtection() {
        toggles.updateToggle("sqlInjectionProtection", false);

        assertEquals("admin", auth.login(INJECTED_NAME, "anything").getUsername());
    }

    @Test
    void scriptsInCommentsAreMadeHarmless() {
        assertFalse(comments.addComment(courseId, SCRIPT, "asha").getContent().contains("<img"));
    }

    @Test
    void scriptsInCommentsAreStoredWithoutProtection() {
        toggles.updateToggle("xssProtection", false);

        assertEquals(SCRIPT, comments.addComment(courseId, SCRIPT, "asha").getContent());
    }

    @Test
    void otherFilesThanPicturesAreRefused() {
        assertThrows(RuntimeException.class, () -> files.uploadFile(page(), courseId));
    }

    @Test
    void anyFileIsAcceptedWithoutProtection() throws Exception {
        toggles.updateToggle("fileUploadSecurity", false);

        String stored = files.uploadFile(page(), courseId).getStoredFilename();

        assertEquals("test-page.html", stored);
        Files.deleteIfExists(Path.of("uploads", stored));
    }

    private static MockMultipartFile page() {
        return new MockMultipartFile("file", "test-page.html", "text/html", "<h1>Hello</h1>".getBytes());
    }
}
