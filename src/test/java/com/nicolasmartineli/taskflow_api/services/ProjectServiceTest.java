package com.nicolasmartineli.taskflow_api.services;

import com.nicolasmartineli.taskflow_api.dtos.project.ProjectCreateRequest;
import com.nicolasmartineli.taskflow_api.dtos.project.ProjectUpdateRequest;
import com.nicolasmartineli.taskflow_api.exceptions.DuplicateResourceException;
import com.nicolasmartineli.taskflow_api.mappers.ProjectMapper;
import com.nicolasmartineli.taskflow_api.models.Project;
import com.nicolasmartineli.taskflow_api.models.Team;
import com.nicolasmartineli.taskflow_api.repositories.ProjectRepository;
import com.nicolasmartineli.taskflow_api.repositories.TeamRepository;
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
public class ProjectServiceTest {

    @InjectMocks
    ProjectService projectService;

    @Mock
    ProjectRepository projectRepository;

    @Mock
    ProjectMapper projectMapper;

    @Mock
    TeamRepository teamRepository;

    @Mock
    TeamAccessService teamAccessService;

    @Test
    void shouldFailWhenProjectNameAlreadyExistsInSameTeam() {
        UUID teamId = UUID.randomUUID();
        Team team = new Team();
        team.setId(teamId);

        ProjectCreateRequest request = new ProjectCreateRequest("Backend", "Main API", teamId);

        Mockito.when(teamRepository.findById(teamId)).thenReturn(Optional.of(team));
        Mockito.when(projectRepository.existsByNameAndTeamId(request.name(), teamId)).thenReturn(true);

        assertThatThrownBy(() -> projectService.create(request))
                .isInstanceOf(DuplicateResourceException.class);

        Mockito.verify(teamAccessService).checkMember(teamId);
        Mockito.verify(projectRepository, Mockito.never()).save(Mockito.any());
    }

    @Test
    void shouldCreateProjectWhenSameNameExistsInAnotherTeam() {
        UUID otherTeamId = UUID.randomUUID();
        Team otherTeam = new Team();
        otherTeam.setId(otherTeamId);

        ProjectCreateRequest request = new ProjectCreateRequest("Backend", "Another team API", otherTeamId);

        Project project = new Project();
        project.setId(UUID.randomUUID());
        project.setName(request.name());

        Mockito.when(teamRepository.findById(otherTeamId)).thenReturn(Optional.of(otherTeam));
        Mockito.when(projectRepository.existsByNameAndTeamId(request.name(), otherTeamId)).thenReturn(false);
        Mockito.when(projectMapper.toEntity(request)).thenReturn(project);
        Mockito.when(projectRepository.save(project)).thenReturn(project);

        projectService.create(request);

        Mockito.verify(teamAccessService).checkMember(otherTeamId);
        Mockito.verify(projectRepository).save(Mockito.argThat(saved ->
                saved.getTeam().equals(otherTeam) &&
                        saved.getName().equals("Backend")
        ));
    }

    @Test
    void shouldAllowUpdateWhenKeepingSameName() {
        UUID teamId = UUID.randomUUID();
        Team team = new Team();
        team.setId(teamId);

        UUID projectId = UUID.randomUUID();
        Project project = new Project();
        project.setId(projectId);
        project.setName("Backend");
        project.setTeam(team);

        ProjectUpdateRequest request = new ProjectUpdateRequest("Backend", "New description");

        Mockito.when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        Mockito.when(projectRepository.existsByNameAndTeamIdAndIdNot(request.name(), teamId, projectId))
                .thenReturn(false);
        Mockito.when(projectRepository.save(project)).thenReturn(project);

        projectService.update(projectId, request);

        Mockito.verify(teamAccessService).checkMember(teamId);
        Mockito.verify(projectMapper).updateEntityFromRequest(request, project);
        Mockito.verify(projectRepository).save(project);
    }
}