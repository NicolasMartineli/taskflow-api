package com.nicolasmartineli.taskflow_api.services;

import com.nicolasmartineli.taskflow_api.dtos.team.TeamCreateRequest;
import com.nicolasmartineli.taskflow_api.exceptions.BusinessRuleException;
import com.nicolasmartineli.taskflow_api.exceptions.DuplicateResourceException;
import com.nicolasmartineli.taskflow_api.mappers.TeamMapper;
import com.nicolasmartineli.taskflow_api.models.Team;
import com.nicolasmartineli.taskflow_api.models.User;
import com.nicolasmartineli.taskflow_api.models.enums.TeamRole;
import com.nicolasmartineli.taskflow_api.repositories.ProjectRepository;
import com.nicolasmartineli.taskflow_api.repositories.TeamMembershipRepository;
import com.nicolasmartineli.taskflow_api.repositories.TeamRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Optional;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
public class TeamServiceTest {

    @InjectMocks
    TeamService teamService;

    @Mock
    TeamRepository teamRepository;

    @Mock
    CurrentUserService currentUserService;

    @Mock
    TeamMembershipRepository teamMembershipRepository;

    @Mock
    TeamMapper teamMapper;

    @Mock
    ProjectRepository projectRepository;

    @Mock
    TeamAccessService teamAccessService;

    @Test
    void shouldAddCreatorAsAdminWhenCreatingTeam() {
        UUID userId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);

        Team team = new Team();
        team.setId(teamId);

        TeamCreateRequest request = new TeamCreateRequest("My team");

        Mockito.when(currentUserService.getCurrentUser()).thenReturn(user);
        Mockito.when(teamRepository.existsByName(request.name())).thenReturn(false);
        Mockito.when(teamMapper.toEntity(request)).thenReturn(team);
        Mockito.when(teamRepository.save(team)).thenReturn(team);

        teamService.create(request);

        Mockito.verify(teamMembershipRepository).save(Mockito.argThat(membership ->
                membership.getTeam().equals(team) &&
                        membership.getUser().equals(user) &&
                        membership.getRoleInTeam() == TeamRole.ADMIN
        ));
    }

    @Test
    void shouldFailWhenTeamNameAlreadyExists() {
        User user = new User();
        user.setId(UUID.randomUUID());

        TeamCreateRequest teamCreateRequest = new TeamCreateRequest("Name");

        Mockito.when(currentUserService.getCurrentUser()).thenReturn(user);
        Mockito.when(teamRepository.existsByName(teamCreateRequest.name())).thenReturn(true);

        assertThatThrownBy(() -> teamService.create(teamCreateRequest)).isInstanceOf(DuplicateResourceException.class);

        Mockito.verify(teamRepository, Mockito.never()).save(Mockito.any());
        Mockito.verify(teamMembershipRepository, Mockito.never()).save(Mockito.any());
    }

    @Test
    void shouldFailWhenDeletingTeamWithProjects() {
        Team team = new Team();
        team.setId(UUID.randomUUID());

        Mockito.when(teamRepository.findById(team.getId())).thenReturn(Optional.of(team));
        Mockito.when(projectRepository.existsByTeamId(team.getId())).thenReturn(true);

        assertThatThrownBy(() -> teamService.delete(team.getId())).isInstanceOf(BusinessRuleException.class);

        Mockito.verify(teamRepository, Mockito.never()).delete(Mockito.any());
        Mockito.verify(teamMembershipRepository, Mockito.never()).deleteByTeamId(Mockito.any());
    }

    @Test
    void shouldDeleteTeamAndMembershipsWhenTeamHasNoProjects(){
        Team team = new Team();
        team.setId(UUID.randomUUID());

        User user = new User();
        user.setId(UUID.randomUUID());

        Mockito.when(teamRepository.findById(team.getId())).thenReturn(Optional.of(team));
        Mockito.when(projectRepository.existsByTeamId(team.getId())).thenReturn(false);
        Mockito.when(currentUserService.getCurrentUser()).thenReturn(user);

        teamService.delete(team.getId());

        Mockito.verify(teamRepository).delete(team);
        Mockito.verify(teamMembershipRepository).deleteByTeamId(team.getId());
    }
}
