package com.nicolasmartineli.taskflow_api.services;

import com.nicolasmartineli.taskflow_api.dtos.task.TaskCreateRequest;
import com.nicolasmartineli.taskflow_api.dtos.task.TaskUpdateRequest;
import com.nicolasmartineli.taskflow_api.exceptions.BusinessRuleException;
import com.nicolasmartineli.taskflow_api.mappers.TaskMapper;
import com.nicolasmartineli.taskflow_api.models.Project;
import com.nicolasmartineli.taskflow_api.models.Task;
import com.nicolasmartineli.taskflow_api.models.Team;
import com.nicolasmartineli.taskflow_api.models.User;
import com.nicolasmartineli.taskflow_api.models.enums.TaskPriority;
import com.nicolasmartineli.taskflow_api.models.enums.TaskStatus;
import com.nicolasmartineli.taskflow_api.repositories.ProjectRepository;
import com.nicolasmartineli.taskflow_api.repositories.TaskRepository;
import com.nicolasmartineli.taskflow_api.repositories.TeamMembershipRepository;
import com.nicolasmartineli.taskflow_api.repositories.UserRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
public class TaskServiceTest {

    @InjectMocks
    TaskService taskService;

    @Mock
    TaskRepository taskRepository;

    @Mock
    ProjectRepository projectRepository;

    @Mock
    UserRepository userRepository;

    @Mock
    TeamMembershipRepository teamMembershipRepository;

    @Mock
    TeamAccessService teamAccessService;

    @Mock
    TaskMapper mapper;

    @Mock
    MeterRegistry meterRegistry;

    @Test
    void shouldCreateTaskWithDefaultTodoStatus() {

        UUID teamId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();

        Team team = new Team();
        team.setId(teamId);

        Project project = new Project();
        project.setId(projectId);
        project.setTeam(team);

        TaskCreateRequest request = new TaskCreateRequest(
                "Minha tarefa",
                "Descrição da tarefa",
                null,
                TaskPriority.MEDIUM,
                LocalDate.now().plusDays(1),
                projectId,
                null
        );

        Task task = new Task();
        Task savedTask = new Task();
        savedTask.setId(UUID.randomUUID());

        Mockito.when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));
        Mockito.when(mapper.toEntity(request))
                .thenReturn(task);
        Mockito.when(taskRepository.save(task))
                .thenReturn(savedTask);
        Mockito.when(meterRegistry.counter("taskflow.tasks.created"))
                .thenReturn(Mockito.mock(Counter.class));

        taskService.create(request);

        ArgumentCaptor<Task> taskCaptor = ArgumentCaptor.forClass(Task.class);
        Mockito.verify(taskRepository).save(taskCaptor.capture());

        assertThat(taskCaptor.getValue().getStatus()).isEqualTo(TaskStatus.TODO);
    }

    @Test
    void shouldFailWhenAssigneeIsNotTeamMember() {
        UUID projectId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Team team = new Team();
        team.setId(teamId);

        Project project = new Project();
        project.setId(projectId);
        project.setTeam(team);

        TaskCreateRequest taskCreateRequest = new TaskCreateRequest(
                "Minha tarefa",
                "Descrição da tarefa",
                null,
                TaskPriority.MEDIUM,
                LocalDate.now().plusDays(1),
                projectId,
                userId
        );

        Mockito.when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));

        Mockito.when(teamMembershipRepository.existsByTeamIdAndUserId(teamId, userId)).thenReturn(false);

        assertThatThrownBy(() -> taskService.create(taskCreateRequest)).isInstanceOf(BusinessRuleException.class);

        Mockito.verify(taskRepository, Mockito.never()).save(Mockito.any());
    }

    @Test
    void shouldKeepCurrentAssigneeWhenUpdatingWithoutAssigneeId() {

        UUID taskId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);

        Team team = new Team();
        team.setId(teamId);

        Project project = new Project();
        project.setId(projectId);
        project.setTeam(team);

        Task task = new Task();
        task.setId(taskId);
        task.setAssignee(user);
        task.setProject(project);


        TaskUpdateRequest taskUpdateRequest = new TaskUpdateRequest(
                "Título atualizado",
                "Descrição atualizada",
                TaskStatus.TODO,
                TaskPriority.MEDIUM,
                LocalDate.now().plusDays(1),
                null
        );

        Mockito.when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));

        Mockito.when(taskRepository.save(task)).thenReturn(task);

        taskService.update(taskId, taskUpdateRequest);

        assertThat(task.getAssignee()).isEqualTo(user);

        Mockito.verify(taskRepository).save(task);
    }
}