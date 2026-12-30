package com.nicolasmartineli.taskflow_api.repositories;

import com.nicolasmartineli.taskflow_api.models.Project;
import com.nicolasmartineli.taskflow_api.models.Task;
import com.nicolasmartineli.taskflow_api.models.Team;
import com.nicolasmartineli.taskflow_api.models.User;
import com.nicolasmartineli.taskflow_api.models.enums.TaskPriority;
import com.nicolasmartineli.taskflow_api.models.enums.TaskStatus;
import com.nicolasmartineli.taskflow_api.repositories.specs.TaskSpec;
import com.nicolasmartineli.taskflow_api.support.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class TaskRepositoryTest {

    @Autowired
    private TestEntityManager testEntityManager;

    @Autowired
    private TaskRepository taskRepository;

    @Test
    void shouldFilterTasksWithTaskSpec() {
        Team team = new Team();
        team.setName("Team A");
        testEntityManager.persist(team);

        Project projectA = new Project();
        projectA.setName("Backend");
        projectA.setTeam(team);
        testEntityManager.persist(projectA);

        Project projectB = new Project();
        projectB.setName("Frontend");
        projectB.setTeam(team);
        testEntityManager.persist(projectB);

        User user1 = createUser("User 1", "user1@test.com");
        User user2 = createUser("User 2", "user2@test.com");

        createTask("Task 1", TaskStatus.TODO, TaskPriority.HIGH, projectA, user1);
        createTask("Task 2", TaskStatus.IN_PROGRESS, TaskPriority.LOW, projectA, user2);
        createTask("Task 3", TaskStatus.TODO, TaskPriority.HIGH, projectB, user2);

        testEntityManager.flush();
        testEntityManager.clear();

        Specification<Task> noFilters = Specification.where(TaskSpec.projectIdEquals(null))
                .and(TaskSpec.statusEqual(null))
                .and(TaskSpec.priorityEqual(null))
                .and(TaskSpec.assigneeIdEquals(null));

        List<Task> allTasks = taskRepository.findAll(noFilters);
        assertThat(allTasks).extracting(Task::getTitle)
                .containsExactlyInAnyOrder("Task 1", "Task 2", "Task 3");

        List<Task> byProject = taskRepository.findAll(TaskSpec.projectIdEquals(projectA.getId()));
        assertThat(byProject).extracting(Task::getTitle)
                .containsExactlyInAnyOrder("Task 1", "Task 2");

        List<Task> byStatus = taskRepository.findAll(TaskSpec.statusEqual(TaskStatus.TODO));
        assertThat(byStatus).extracting(Task::getTitle)
                .containsExactlyInAnyOrder("Task 1", "Task 3");

        List<Task> byPriority = taskRepository.findAll(TaskSpec.priorityEqual(TaskPriority.HIGH));
        assertThat(byPriority).extracting(Task::getTitle)
                .containsExactlyInAnyOrder("Task 1", "Task 3");

        List<Task> byAssignee = taskRepository.findAll(TaskSpec.assigneeIdEquals(user2.getId()));
        assertThat(byAssignee).extracting(Task::getTitle)
                .containsExactlyInAnyOrder("Task 2", "Task 3");

        Specification<Task> combinedSpec = Specification.where(TaskSpec.projectIdEquals(projectA.getId()))
                .and(TaskSpec.statusEqual(TaskStatus.TODO))
                .and(TaskSpec.priorityEqual(TaskPriority.HIGH))
                .and(TaskSpec.assigneeIdEquals(user1.getId()));

        List<Task> combined = taskRepository.findAll(combinedSpec);
        assertThat(combined).extracting(Task::getTitle)
                .containsExactly("Task 1");
    }

    private User createUser(String name, String email) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPassword("password123");
        return testEntityManager.persist(user);
    }

    private Task createTask(String title, TaskStatus status, TaskPriority priority, Project project, User assignee) {
        Task task = new Task();
        task.setTitle(title);
        task.setStatus(status);
        task.setPriority(priority);
        task.setProject(project);
        task.setAssignee(assignee);
        return testEntityManager.persist(task);
    }
}