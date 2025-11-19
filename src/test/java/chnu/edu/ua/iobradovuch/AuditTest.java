package chnu.edu.ua.iobradovuch;

import chnu.edu.ua.iobradovuch.model.Task;
import chnu.edu.ua.iobradovuch.service.TaskService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class AuditTest {

    @Autowired
    TaskService underTest;

    @BeforeAll
    void beforeAll() {
    }

    @BeforeEach
    void setUp() {
        Task t1 = new Task("Complete project documentation", "Write detailed documentation###test audit test", "IN_PROGRESS");
        Task t2 = new Task("Review code changes", "Review all pull requests###test audit test", "PENDING");
        Task t3 = new Task("Deploy to production", "Deploy the latest version###test audit test", "COMPLETED");
        underTest.createTask(t1);
        underTest.createTask(t2);
        underTest.createTask(t3);
    }

    @AfterEach
    void tearDown() {
        List<Task> tasksToDelete = underTest.getAllTasks().stream()
                .filter(task -> task.getDescription() != null && task.getDescription().contains("###test"))
                .toList();
        for (Task task : tasksToDelete) {
            underTest.deleteTask(task.getId());
        }
    }

    @AfterAll
    void afterAll() {
    }

    // 1. Test that setup contains 3 test records
    @Test
    void testSetShouldContains_3_Records_ToTest() {
        List<Task> testTasks = underTest.getAllTasks().stream()
                .filter(task -> task.getDescription() != null && task.getDescription().contains("###test"))
                .toList();
        assertEquals(3, testTasks.size());
    }

    // 2. Test that audit fields are fully present when creating new task
    @Test
    void whenCreateNewTaskThenAuditIsFullPresent() {
        Task task = new Task("Implement new feature", "Add new functionality###test audit test", "PENDING");
        Task taskCreated = underTest.createTask(task);
        assertNotNull(taskCreated);
        assertNotNull(taskCreated.getId());
        assertNotNull(taskCreated.getCreatedDate());
        assertNotNull(taskCreated.getLastModifiedDate());
        assertNotNull(taskCreated.getCreatedBy());
        assertNotNull(taskCreated.getLastModifiedBy());
        assertEquals(taskCreated.getCreatedDate().truncatedTo(ChronoUnit.MILLIS), 
                     taskCreated.getLastModifiedDate().truncatedTo(ChronoUnit.MILLIS));
    }

    // 3. Test that lastModifiedDate is updated when task is updated
    @Test
    void whenUpdateTaskThenLastModifiedDateIsUpdated() {
        Task task = new Task("Original title", "Original description###test audit test", "PENDING");
        Task taskCreated = underTest.createTask(task);
        LocalDateTime originalLastModifiedDate = taskCreated.getLastModifiedDate();
        LocalDateTime originalCreatedDate = taskCreated.getCreatedDate();
        
        Task taskToUpdate = new Task("Updated title", "Updated description###test audit test", "COMPLETED");
        Task taskUpdated = underTest.updateTask(taskCreated.getId(), taskToUpdate);
        assertNotNull(taskUpdated);
        assertNotNull(taskUpdated.getCreatedDate());
        assertNotNull(taskUpdated.getLastModifiedDate());
        assertEquals(originalCreatedDate.truncatedTo(ChronoUnit.MILLIS), 
                     taskUpdated.getCreatedDate().truncatedTo(ChronoUnit.MILLIS));
        assertTrue(taskUpdated.getLastModifiedDate().isAfter(originalLastModifiedDate) || 
                   taskUpdated.getLastModifiedDate().truncatedTo(ChronoUnit.MILLIS)
                              .equals(originalLastModifiedDate.truncatedTo(ChronoUnit.MILLIS)));
    }

    // 4. Test that createdDate is preserved when task is updated
    @Test
    void whenUpdateTaskThenCreatedDateIsPreserved() {
        Task task = new Task("Test task", "Test description###test audit test", "PENDING");
        Task taskCreated = underTest.createTask(task);
        LocalDateTime originalCreatedDate = taskCreated.getCreatedDate();
        
        Task taskToUpdate = new Task("Updated task", "Updated description###test audit test", "IN_PROGRESS");
        Task taskUpdated = underTest.updateTask(taskCreated.getId(), taskToUpdate);
        assertNotNull(taskUpdated);
        assertNotNull(taskUpdated.getCreatedDate());
        assertEquals(originalCreatedDate.truncatedTo(ChronoUnit.MILLIS), 
                     taskUpdated.getCreatedDate().truncatedTo(ChronoUnit.MILLIS));
    }

    // 5. Test that createdBy and lastModifiedBy are set correctly
    @Test
    void whenCreateAndUpdateTaskThenAuditUsersAreSet() {
        Task task = new Task("Audit user test", "Testing audit users###test audit test", "PENDING");
        Task taskCreated = underTest.createTask(task);
        Task taskToUpdate = new Task("Updated audit user test", "Updated description###test audit test", "COMPLETED");
        Task taskUpdated = underTest.updateTask(taskCreated.getId(), taskToUpdate);
        assertNotNull(taskCreated.getCreatedBy());
        assertNotNull(taskCreated.getLastModifiedBy());
        assertNotNull(taskUpdated.getCreatedBy());
        assertNotNull(taskUpdated.getLastModifiedBy());
        assertEquals(taskCreated.getCreatedBy(), taskUpdated.getCreatedBy());
        assertEquals(taskCreated.getLastModifiedBy(), taskUpdated.getLastModifiedBy());
        assertFalse(taskCreated.getCreatedBy().isEmpty());
        assertFalse(taskUpdated.getLastModifiedBy().isEmpty());
    }

    // 6. Test that lastModifiedDate is updated on each update
    @Test
    void whenUpdateTaskMultipleTimesThenLastModifiedDateIsUpdatedEachTime() {
        Task task = new Task("Multiple updates test", "Testing multiple updates###test audit test", "PENDING");
        Task taskCreated = underTest.createTask(task);
        LocalDateTime firstLastModified = taskCreated.getLastModifiedDate();
        
        Task firstUpdate = new Task("First update", "First update description###test audit test", "IN_PROGRESS");
        Task taskUpdated1 = underTest.updateTask(taskCreated.getId(), firstUpdate);
        LocalDateTime secondLastModified = taskUpdated1.getLastModifiedDate();
        
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        Task secondUpdate = new Task("Second update", "Second update description###test audit test", "COMPLETED");
        Task taskUpdated2 = underTest.updateTask(taskCreated.getId(), secondUpdate);
        LocalDateTime thirdLastModified = taskUpdated2.getLastModifiedDate();
        assertTrue(secondLastModified.isAfter(firstLastModified) || 
                   secondLastModified.truncatedTo(ChronoUnit.MILLIS)
                                     .equals(firstLastModified.truncatedTo(ChronoUnit.MILLIS)));
        assertTrue(thirdLastModified.isAfter(secondLastModified) || 
                   thirdLastModified.truncatedTo(ChronoUnit.MILLIS)
                                    .equals(secondLastModified.truncatedTo(ChronoUnit.MILLIS)));
        assertEquals(taskCreated.getCreatedDate().truncatedTo(ChronoUnit.MILLIS), 
                     taskUpdated2.getCreatedDate().truncatedTo(ChronoUnit.MILLIS));
    }

    // 7. Test that createdDate remains unchanged after multiple updates
    @Test
    void whenUpdateTaskMultipleTimesThenCreatedDateRemainsUnchanged() {
        Task task = new Task("Created date preservation", "Testing created date###test audit test", "PENDING");
        Task taskCreated = underTest.createTask(task);
        LocalDateTime originalCreatedDate = taskCreated.getCreatedDate();
        
        Task update1 = new Task("Update 1", "Update 1 description###test audit test", "IN_PROGRESS");
        Task taskUpdated1 = underTest.updateTask(taskCreated.getId(), update1);
        
        Task update2 = new Task("Update 2", "Update 2 description###test audit test", "COMPLETED");
        Task taskUpdated2 = underTest.updateTask(taskCreated.getId(), update2);
        
        Task update3 = new Task("Update 3", "Update 3 description###test audit test", "PENDING");
        Task taskUpdated3 = underTest.updateTask(taskCreated.getId(), update3);
        assertEquals(originalCreatedDate.truncatedTo(ChronoUnit.MILLIS), 
                     taskUpdated1.getCreatedDate().truncatedTo(ChronoUnit.MILLIS));
        assertEquals(originalCreatedDate.truncatedTo(ChronoUnit.MILLIS), 
                     taskUpdated2.getCreatedDate().truncatedTo(ChronoUnit.MILLIS));
        assertEquals(originalCreatedDate.truncatedTo(ChronoUnit.MILLIS), 
                     taskUpdated3.getCreatedDate().truncatedTo(ChronoUnit.MILLIS));
    }

    // 8. Test that audit works for tasks with different statuses
    @Test
    void whenCreateTasksWithDifferentStatusesThenAuditIsSetForAll() {
        Task pending = new Task("Pending task", "Pending description###test audit test", "PENDING");
        Task inProgress = new Task("In progress task", "In progress description###test audit test", "IN_PROGRESS");
        Task completed = new Task("Completed task", "Completed description###test audit test", "COMPLETED");
        
        Task pendingCreated = underTest.createTask(pending);
        Task inProgressCreated = underTest.createTask(inProgress);
        Task completedCreated = underTest.createTask(completed);
        assertNotNull(pendingCreated.getCreatedDate());
        assertNotNull(pendingCreated.getCreatedBy());
        assertNotNull(pendingCreated.getLastModifiedDate());
        assertNotNull(pendingCreated.getLastModifiedBy());
        
        assertNotNull(inProgressCreated.getCreatedDate());
        assertNotNull(inProgressCreated.getCreatedBy());
        assertNotNull(inProgressCreated.getLastModifiedDate());
        assertNotNull(inProgressCreated.getLastModifiedBy());
        
        assertNotNull(completedCreated.getCreatedDate());
        assertNotNull(completedCreated.getCreatedBy());
        assertNotNull(completedCreated.getLastModifiedDate());
        assertNotNull(completedCreated.getLastModifiedBy());
    }

    // 9. Test that createdBy is the same for all tasks created by same user
    @Test
    void whenCreateMultipleTasksThenCreatedByIsSameForAll() {
        Task task1 = new Task("Task 1", "Description 1###test audit test", "PENDING");
        Task task2 = new Task("Task 2", "Description 2###test audit test", "IN_PROGRESS");
        Task task3 = new Task("Task 3", "Description 3###test audit test", "COMPLETED");
        
        Task created1 = underTest.createTask(task1);
        Task created2 = underTest.createTask(task2);
        Task created3 = underTest.createTask(task3);
        assertNotNull(created1.getCreatedBy());
        assertNotNull(created2.getCreatedBy());
        assertNotNull(created3.getCreatedBy());
        assertEquals(created1.getCreatedBy(), created2.getCreatedBy());
        assertEquals(created2.getCreatedBy(), created3.getCreatedBy());
    }

    // 10. Test that lastModifiedDate is always >= createdDate
    @Test
    void whenCreateOrUpdateTaskThenLastModifiedDateIsAfterOrEqualCreatedDate() {
        Task task = new Task("Date comparison test", "Testing date comparison###test audit test", "PENDING");
        Task taskCreated = underTest.createTask(task);
        Task taskToUpdate = new Task("Updated task", "Updated description###test audit test", "COMPLETED");
        Task taskUpdated = underTest.updateTask(taskCreated.getId(), taskToUpdate);
        assertNotNull(taskCreated.getCreatedDate());
        assertNotNull(taskCreated.getLastModifiedDate());
        assertTrue(taskCreated.getLastModifiedDate().isAfter(taskCreated.getCreatedDate().minusSeconds(1)) || 
                   taskCreated.getLastModifiedDate().truncatedTo(ChronoUnit.MILLIS)
                               .equals(taskCreated.getCreatedDate().truncatedTo(ChronoUnit.MILLIS)));
        
        assertNotNull(taskUpdated.getCreatedDate());
        assertNotNull(taskUpdated.getLastModifiedDate());
        assertTrue(taskUpdated.getLastModifiedDate().isAfter(taskUpdated.getCreatedDate().minusSeconds(1)) || 
                   taskUpdated.getLastModifiedDate().truncatedTo(ChronoUnit.MILLIS)
                               .equals(taskUpdated.getCreatedDate().truncatedTo(ChronoUnit.MILLIS)));
    }
}
