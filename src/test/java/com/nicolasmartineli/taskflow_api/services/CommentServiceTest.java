package com.nicolasmartineli.taskflow_api.services;

import com.nicolasmartineli.taskflow_api.dtos.comment.CommentCreateRequest;
import com.nicolasmartineli.taskflow_api.exceptions.BusinessRuleException;
import com.nicolasmartineli.taskflow_api.mappers.CommentMapper;
import com.nicolasmartineli.taskflow_api.models.Comment;
import com.nicolasmartineli.taskflow_api.models.Project;
import com.nicolasmartineli.taskflow_api.models.Task;
import com.nicolasmartineli.taskflow_api.models.Team;
import com.nicolasmartineli.taskflow_api.models.User;
import com.nicolasmartineli.taskflow_api.repositories.CommentRepository;
import com.nicolasmartineli.taskflow_api.repositories.TaskRepository;
import com.nicolasmartineli.taskflow_api.repositories.TeamMembershipRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
public class CommentServiceTest {

    @InjectMocks
    CommentService commentService;

    @Mock
    CommentRepository commentRepository;

    @Mock
    TeamMembershipRepository teamMembershipRepository;

    @Mock
    CommentMapper commentMapper;

    @Mock
    TaskRepository taskRepository;

    @Mock
    CurrentUserService currentUserService;

    @Mock
    TeamAccessService teamAccessService;

    @Test
    void shouldFailWhenNonMemberTriesToComment() {
        UUID teamId = UUID.randomUUID();
        Team team = new Team();
        team.setId(teamId);

        Project project = new Project();
        project.setId(UUID.randomUUID());
        project.setTeam(team);

        UUID taskId = UUID.randomUUID();
        Task task = new Task();
        task.setId(taskId);
        task.setProject(project);

        UUID userId = UUID.randomUUID();
        CommentCreateRequest request = new CommentCreateRequest("Nice work!");

        Mockito.when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        Mockito.when(currentUserService.getCurrentUserId()).thenReturn(userId);
        Mockito.when(teamMembershipRepository.existsByTeamIdAndUserId(teamId, userId)).thenReturn(false);

        assertThatThrownBy(() -> commentService.create(taskId, request))
                .isInstanceOf(BusinessRuleException.class);

        Mockito.verify(teamAccessService).checkMember(teamId);
        Mockito.verify(commentRepository, Mockito.never()).save(Mockito.any());
    }

    @Test
    void shouldSetCurrentUserAsAuthorWhenCreatingComment() {
        UUID teamId = UUID.randomUUID();
        Team team = new Team();
        team.setId(teamId);

        Project project = new Project();
        project.setId(UUID.randomUUID());
        project.setTeam(team);

        UUID taskId = UUID.randomUUID();
        Task task = new Task();
        task.setId(taskId);
        task.setProject(project);

        UUID userId = UUID.randomUUID();
        User author = new User();
        author.setId(userId);

        CommentCreateRequest request = new CommentCreateRequest("Looking good!");

        Comment comment = new Comment();
        comment.setId(UUID.randomUUID());

        Mockito.when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        Mockito.when(currentUserService.getCurrentUserId()).thenReturn(userId);
        Mockito.when(teamMembershipRepository.existsByTeamIdAndUserId(teamId, userId)).thenReturn(true);
        Mockito.when(currentUserService.getCurrentUser()).thenReturn(author);
        Mockito.when(commentMapper.toEntity(request)).thenReturn(comment);
        Mockito.when(commentRepository.save(comment)).thenReturn(comment);

        commentService.create(taskId, request);

        Mockito.verify(teamAccessService).checkMember(teamId);
        Mockito.verify(commentRepository).save(Mockito.argThat(saved ->
                saved.getTask().equals(task) &&
                        saved.getAuthor().equals(author)
        ));
    }
}