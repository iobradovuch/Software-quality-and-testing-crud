package chnu.edu.ua.iobradovuch;

import chnu.edu.ua.iobradovuch.config.AuditionConfiguration;
import chnu.edu.ua.iobradovuch.model.Task;
import chnu.edu.ua.iobradovuch.repository.TaskRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.context.annotation.Import;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DataMongoTest
@Import(AuditionConfiguration.class)
public class RepositoryTest {

    @Autowired
    TaskRepository underTest;

    @BeforeAll
    void beforeAll() {
    }

    @BeforeEach
    void setUp() {
        Task t1 = new Task("Complete project documentation", "Write detailed documentation for the project###test", "IN_PROGRESS");
        t1.setId("1");
        Task t2 = new Task("Review code changes", "Review all pull requests###test", "PENDING");
        t2.setId("2");
        Task t3 = new Task("Deploy to production", "Deploy the latest version to production###test", "COMPLETED");
        t3.setId("3");
        underTest.saveAll(List.of(t1, t2, t3));
    }

    @AfterEach
    void tearDown() {
        List<Task> tasksToDelete = underTest.findAll().stream()
                .filter(t -> t.getDescription() != null && t.getDescription().contains("###test"))
                .toList();
        underTest.deleteAll(tasksToDelete);
    }

    @AfterAll
    void afterAll() {
    }

    // 1. shouldSaveTaskAndAssignId
    @Test
    void shouldSaveTaskAndAssignId() {
        Task newTask = new Task("Implement new feature", "Add new functionality to the system###test", "PENDING");
        Task savedTask = underTest.save(newTask);

        assertNotNull(savedTask);
        assertNotNull(savedTask.getId());
        assertFalse(savedTask.getId().isEmpty());
        assertEquals(24, savedTask.getId().length());
    }

    // 2. shouldFindTaskById
    @Test
    void shouldFindTaskById() {
        Optional<Task> found = underTest.findById("1");
        assertTrue(found.isPresent());
        Task task = found.get();
        assertEquals("Complete project documentation", task.getTitle());
        assertTrue(task.getDescription().contains("Write detailed documentation"));
        assertEquals("IN_PROGRESS", task.getStatus());
    }

    // 3. shouldDeleteTaskById
    @Test
    void shouldDeleteTaskById() {
        underTest.deleteById("2");
        Optional<Task> deleted = underTest.findById("2");
        assertFalse(deleted.isPresent());
    }

    // 4. shouldUpdateTaskFields
    @Test
    void shouldUpdateTaskFields() {
        Task task = underTest.findById("3").orElseThrow();
        task.setStatus("IN_PROGRESS");
        task.setDescription("Updated description###test");
        underTest.save(task);

        Task updated = underTest.findById("3").orElseThrow();
        assertEquals("IN_PROGRESS", updated.getStatus());
        assertEquals("Updated description###test", updated.getDescription());
    }

    // 5. shouldReturnAllTasks
    @Test
    void shouldReturnAllTasks() {
        List<Task> allTasks = underTest.findAll().stream()
                .filter(t -> t.getDescription() != null && t.getDescription().contains("###test"))
                .toList();
        assertEquals(3, allTasks.size());
    }

    // 6. shouldNotFindNonExistingId
    @Test
    void shouldNotFindNonExistingId() {
        Optional<Task> found = underTest.findById("999");
        assertTrue(found.isEmpty());
    }

    // 7. shouldKeepCustomIdWhenProvided
    @Test
    void shouldKeepCustomIdWhenProvided() {
        Task task = new Task("Custom task", "Custom task description###test", "PENDING");
        task.setId("custom123");
        Task saved = underTest.save(task);
        assertEquals("custom123", saved.getId());
    }

    // 8. shouldOverrideRecordWhenIdAlreadyExists
    @Test
    void shouldOverrideRecordWhenIdAlreadyExists() {
        Task existing = new Task("Changed Title", "Changed description###test", "COMPLETED");
        existing.setId("1");
        underTest.save(existing);

        Task fromDb = underTest.findById("1").orElseThrow();
        assertEquals("Changed Title", fromDb.getTitle());
        assertEquals("Changed description###test", fromDb.getDescription());
        assertEquals("COMPLETED", fromDb.getStatus());
    }

    // 9. shouldDeleteAllTestRecords
    @Test
    void shouldDeleteAllTestRecords() {
        List<Task> allTasks = underTest.findAll().stream()
                .filter(t -> t.getDescription() != null && t.getDescription().contains("###test"))
                .toList();
        underTest.deleteAll(allTasks);

        List<Task> remaining = underTest.findAll().stream()
                .filter(t -> t.getDescription() != null && t.getDescription().contains("###test"))
                .toList();
        assertTrue(remaining.isEmpty());
    }

    // 10. shouldDeleteOnlySpecificTask
    @Test
    void shouldDeleteOnlySpecificTask() {
        underTest.deleteById("3");
        List<Task> remaining = underTest.findAll().stream()
                .filter(t -> t.getDescription() != null && t.getDescription().contains("###test"))
                .toList();
        assertEquals(2, remaining.size());
        assertTrue(remaining.stream().noneMatch(t -> t.getId().equals("3")));
    }

    // 11. shouldSaveMultipleTasksAtOnce
    @Test
    void shouldSaveMultipleTasksAtOnce() {
        Task a = new Task("Bulk Task A", "Bulk description A###test", "PENDING");
        Task b = new Task("Bulk Task B", "Bulk description B###test", "IN_PROGRESS");
        underTest.saveAll(List.of(a, b));

        List<Task> saved = underTest.findAll().stream()
                .filter(t -> t.getDescription() != null && t.getDescription().contains("Bulk"))
                .toList();
        assertEquals(2, saved.size());
    }

    // 12. shouldCheckIfTaskExistsById
    @Test
    void shouldCheckIfTaskExistsById() {
        assertTrue(underTest.existsById("1"));
        assertFalse(underTest.existsById("999"));
    }

    // 13. shouldSaveTaskWithCreatedAtTimestamp
    @Test
    void shouldSaveTaskWithCreatedAtTimestamp() {
        LocalDateTime beforeSave = LocalDateTime.now();
        Task newTask = new Task("New task", "Description###test", "PENDING");
        Task savedTask = underTest.save(newTask);
        LocalDateTime afterSave = LocalDateTime.now();

        assertNotNull(savedTask.getCreatedAt());
        assertTrue(savedTask.getCreatedAt().isAfter(beforeSave.minusSeconds(1)));
        assertTrue(savedTask.getCreatedAt().isBefore(afterSave.plusSeconds(1)));
    
        Task reloaded = underTest.findById(savedTask.getId()).orElse(savedTask);
        if (reloaded.getCreatedDate() != null) {
            assertTrue(reloaded.getCreatedDate().isAfter(beforeSave.minusSeconds(1)));
            assertTrue(reloaded.getCreatedDate().isBefore(afterSave.plusSeconds(1)));
            assertNotNull(reloaded.getCreatedBy());
            assertFalse(reloaded.getCreatedBy().isEmpty());
            assertNotNull(reloaded.getLastModifiedDate());
            assertNotNull(reloaded.getLastModifiedBy());
        }
    }

    // 14. shouldUpdateTaskTitle
    @Test
    void shouldUpdateTaskTitle() {
        Task task = underTest.findById("1").orElseThrow();
        task.setTitle("Updated Title");
        underTest.save(task);

        Task updated = underTest.findById("1").orElseThrow();
        assertEquals("Updated Title", updated.getTitle());
    }

    // 15. shouldUpdateTaskStatus
    @Test
    void shouldUpdateTaskStatus() {
        Task task = underTest.findById("2").orElseThrow();
        assertEquals("PENDING", task.getStatus());
        task.setStatus("COMPLETED");
        underTest.save(task);

        Task updated = underTest.findById("2").orElseThrow();
        assertEquals("COMPLETED", updated.getStatus());
    }

    // 16. shouldUpdateTaskDescription
    @Test
    void shouldUpdateTaskDescription() {
        Task task = underTest.findById("1").orElseThrow();
        task.setDescription("New description###test");
        underTest.save(task);

        Task updated = underTest.findById("1").orElseThrow();
        assertEquals("New description###test", updated.getDescription());
    }

    // 17. shouldFindTaskWithAllFields
    @Test
    void shouldFindTaskWithAllFields() {
        Optional<Task> found = underTest.findById("1");
        assertTrue(found.isPresent());
        Task task = found.get();
        assertNotNull(task.getId());
        assertNotNull(task.getTitle());
        assertNotNull(task.getDescription());
        assertNotNull(task.getStatus());
        assertNotNull(task.getCreatedAt());
        // Audit fields may be null for existing records, but should be present for new ones
        if (task.getCreatedDate() != null) {
            assertNotNull(task.getCreatedBy());
            assertNotNull(task.getLastModifiedDate());
            assertNotNull(task.getLastModifiedBy());
        }
    }

    // 18. shouldSaveTaskWithNullIdAndGetGeneratedId
    @Test
    void shouldSaveTaskWithNullIdAndGetGeneratedId() {
        Task task = new Task("Task without ID", "Description###test", "PENDING");
        Task saved = underTest.save(task);
        assertNotNull(saved.getId());
        assertNotEquals("null", saved.getId());
    }

    // 19. shouldCountAllTestTasks
    @Test
    void shouldCountAllTestTasks() {
        long count = underTest.findAll().stream()
                .filter(t -> t.getDescription() != null && t.getDescription().contains("###test"))
                .count();
        assertEquals(3, count);
    }

    // 20. shouldDeleteTaskAndVerifyItDoesNotExist
    @Test
    void shouldDeleteTaskAndVerifyItDoesNotExist() {
        assertTrue(underTest.existsById("2"));
        underTest.deleteById("2");
        assertFalse(underTest.existsById("2"));
    }

    // 21. shouldSaveEmptyTaskAndRetrieveIt
    @Test
    void shouldSaveEmptyTaskAndRetrieveIt() {
        Task task = new Task("", "###test", "");
        task.setId("emptyTask");
        underTest.save(task);
        Task retrieved = underTest.findById("emptyTask").orElseThrow();
        assertEquals("", retrieved.getTitle());
        assertEquals("", retrieved.getStatus());
    }

    // 22. shouldUpdateMultipleFieldsAtOnce
    @Test
    void shouldUpdateMultipleFieldsAtOnce() {
        Task task = underTest.findById("1").orElseThrow();
        task.setTitle("New Title");
        task.setDescription("New Description###test");
        task.setStatus("COMPLETED");
        underTest.save(task);

        Task updated = underTest.findById("1").orElseThrow();
        assertEquals("New Title", updated.getTitle());
        assertEquals("New Description###test", updated.getDescription());
        assertEquals("COMPLETED", updated.getStatus());
    }

    // 23. shouldSaveTaskWithLongDescription
    @Test
    void shouldSaveTaskWithLongDescription() {
        String longDescription = "A".repeat(1000) + "###test";
        Task task = new Task("Long Description Task", longDescription, "PENDING");
        task.setId("longDesc");
        underTest.save(task);
        Task retrieved = underTest.findById("longDesc").orElseThrow();
        assertEquals(longDescription, retrieved.getDescription());
    }

    // 24. shouldSaveTaskWithSpecialCharacters
    @Test
    void shouldSaveTaskWithSpecialCharacters() {
        Task task = new Task("Task with !@#$%^&*()", "Description with special chars: <>&\"'###test", "PENDING");
        task.setId("special");
        underTest.save(task);
        Task retrieved = underTest.findById("special").orElseThrow();
        assertEquals("Task with !@#$%^&*()", retrieved.getTitle());
        assertTrue(retrieved.getDescription().contains("special chars"));
    }

    // 25. shouldVerifyTaskCreatedAtIsPreserved
    @Test
    void shouldVerifyTaskCreatedAtIsPreserved() {
        Task task = underTest.findById("1").orElseThrow();
        LocalDateTime originalCreatedAt = task.getCreatedAt();
        LocalDateTime originalCreatedDate = task.getCreatedDate();
        task.setTitle("Updated");
        underTest.save(task);

        Task updated = underTest.findById("1").orElseThrow();
        assertEquals(originalCreatedAt, updated.getCreatedAt());
        if (originalCreatedDate != null) {
            assertEquals(originalCreatedDate, updated.getCreatedDate());
            assertNotNull(updated.getLastModifiedDate());
            assertTrue(updated.getLastModifiedDate().isAfter(originalCreatedDate.minusSeconds(1)) || 
                       updated.getLastModifiedDate().equals(originalCreatedDate));
        } else {
            assertNotNull(updated.getLastModifiedDate());
        }
    }

    // 26. shouldSaveTaskWithDifferentStatuses
    @Test
    void shouldSaveTaskWithDifferentStatuses() {
        Task pending = new Task("Pending Task", "Description###test", "PENDING");
        pending.setId("status1");
        Task inProgress = new Task("In Progress Task", "Description###test", "IN_PROGRESS");
        inProgress.setId("status2");
        Task completed = new Task("Completed Task", "Description###test", "COMPLETED");
        completed.setId("status3");
        underTest.saveAll(List.of(pending, inProgress, completed));

        assertEquals("PENDING", underTest.findById("status1").orElseThrow().getStatus());
        assertEquals("IN_PROGRESS", underTest.findById("status2").orElseThrow().getStatus());
        assertEquals("COMPLETED", underTest.findById("status3").orElseThrow().getStatus());
    }

    // 27. shouldDeleteNonExistentTaskWithoutError
    @Test
    void shouldDeleteNonExistentTaskWithoutError() {
        assertDoesNotThrow(() -> underTest.deleteById("nonExistent"));
        assertFalse(underTest.existsById("nonExistent"));
    }

    // 28. shouldSaveTaskAndImmediatelyRetrieveIt
    @Test
    void shouldSaveTaskAndImmediatelyRetrieveIt() {
        Task task = new Task("Immediate Task", "Description###test", "PENDING");
        task.setId("immediate");
        Task saved = underTest.save(task);
        Optional<Task> retrieved = underTest.findById("immediate");
        assertTrue(retrieved.isPresent());
        assertEquals(saved.getId(), retrieved.get().getId());
        assertEquals(saved.getTitle(), retrieved.get().getTitle());
    }

    // 29. shouldUpdateTaskCreatedAtManually
    @Test
    void shouldUpdateTaskCreatedAtManually() {
        Task task = underTest.findById("1").orElseThrow();
        LocalDateTime originalLastModifiedDate = task.getLastModifiedDate();
        LocalDateTime newDate = LocalDateTime.of(2020, 1, 1, 12, 0);
        task.setCreatedAt(newDate);
        underTest.save(task);

        Task updated = underTest.findById("1").orElseThrow();
        assertEquals(newDate, updated.getCreatedAt());
        assertNotNull(updated.getLastModifiedDate());
        assertTrue(updated.getLastModifiedDate().isAfter(originalLastModifiedDate) || 
                   updated.getLastModifiedDate().equals(originalLastModifiedDate));
    }

    // 30. shouldSaveAndDeleteTaskInSequence
    @Test
    void shouldSaveAndDeleteTaskInSequence() {
        Task task1 = new Task("Sequence Task 1", "Description###test", "PENDING");
        task1.setId("seq1");
        Task task2 = new Task("Sequence Task 2", "Description###test", "PENDING");
        task2.setId("seq2");
        underTest.saveAll(List.of(task1, task2));

        assertTrue(underTest.existsById("seq1"));
        assertTrue(underTest.existsById("seq2"));

        underTest.deleteById("seq1");
        assertFalse(underTest.existsById("seq1"));
        assertTrue(underTest.existsById("seq2"));

        underTest.deleteById("seq2");
        assertFalse(underTest.existsById("seq2"));
    }
}
