package com.nicolasmartineli.taskflow_api.services;

import com.nicolasmartineli.taskflow_api.dtos.teammembership.TeamMembershipCreateRequest;
import com.nicolasmartineli.taskflow_api.exceptions.BusinessRuleException;
import com.nicolasmartineli.taskflow_api.exceptions.DuplicateResourceException;
import com.nicolasmartineli.taskflow_api.exceptions.ResourceNotFoundException;
import com.nicolasmartineli.taskflow_api.models.TeamMembership;
import com.nicolasmartineli.taskflow_api.models.User;
import com.nicolasmartineli.taskflow_api.models.enums.TeamRole;
import com.nicolasmartineli.taskflow_api.repositories.TeamMembershipRepository;
import com.nicolasmartineli.taskflow_api.repositories.TeamRepository;
import com.nicolasmartineli.taskflow_api.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.AssertionsForClassTypes.*;

@ExtendWith(MockitoExtension.class)
public class TeamMembershipServiceTest {

    @InjectMocks
    TeamMembershipService teamMembershipService;

    @Mock
    TeamMembershipRepository teamMembershipRepository;

    @Mock
    TeamAccessService teamAccessService;

    @Mock
    UserRepository userRepository;

    @Mock
    TeamRepository teamRepository;

    @Test
    void shouldThrowExceptionWhenMemberAlreadyExists() {
        UUID teamId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        TeamMembershipCreateRequest teamMembershipCreateRequest = new TeamMembershipCreateRequest(userId, TeamRole.MEMBER);

        Mockito.when(teamMembershipRepository.existsByTeamIdAndUserId(teamId, userId)).thenReturn(true);

        assertThatThrownBy(() -> teamMembershipService.addMember(teamId, teamMembershipCreateRequest))
                .isInstanceOf(DuplicateResourceException.class);

        Mockito.verify(teamMembershipRepository, Mockito.never()).save(Mockito.any());
    }

    @Test
    void shouldThrowExceptionWhenUserNotFound() {

        UUID teamId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        TeamMembershipCreateRequest teamMembershipCreateRequest = new TeamMembershipCreateRequest(userId, TeamRole.MEMBER);

        Mockito.when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamMembershipService.addMember(teamId, teamMembershipCreateRequest))
                .isInstanceOf(ResourceNotFoundException.class);

        Mockito.verify(teamMembershipRepository, Mockito.never()).save(Mockito.any());
    }

    @Test
    void shouldThrowExceptionWhenTeamNotFound() {

        UUID teamId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = new User();

        Mockito.when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        TeamMembershipCreateRequest teamMembershipCreateRequest = new TeamMembershipCreateRequest(userId, TeamRole.MEMBER);

        Mockito.when(teamRepository.findById(teamId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamMembershipService.addMember(teamId, teamMembershipCreateRequest))
                .isInstanceOf(ResourceNotFoundException.class);

        Mockito.verify(teamMembershipRepository, Mockito.never()).save(Mockito.any());
    }

    @Test
    void shouldRejectRemovalOfTheLastAdmin() {

        UUID teamId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        TeamMembership membership = new TeamMembership();
        membership.setRoleInTeam(TeamRole.ADMIN);

        Mockito.when(teamMembershipRepository.findByTeamIdAndUserId(teamId, userId))
                .thenReturn(Optional.of(membership));

        Mockito.when(teamMembershipRepository.countByTeamIdAndRoleInTeam(teamId, TeamRole.ADMIN))
                .thenReturn(1L);

        assertThatThrownBy(() -> teamMembershipService.removeMember(teamId, userId))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("last ADMIN");

        Mockito.verify(teamMembershipRepository, Mockito.never()).delete(Mockito.any());
    }

    @Test
    void shouldRemoveMemberSuccessfully() {

        UUID teamId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        TeamMembership membership = new TeamMembership();
        membership.setRoleInTeam(TeamRole.MEMBER);

        Mockito.when(teamMembershipRepository.findByTeamIdAndUserId(teamId, userId)).thenReturn(Optional.of(membership));

        teamMembershipService.removeMember(teamId, userId);

        Mockito.verify(teamMembershipRepository).delete(membership);
    }

    @Test
    void shouldRemoveAdminWhenAnotherExists() {
        UUID teamId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        TeamMembership membership = new TeamMembership();
        membership.setRoleInTeam(TeamRole.ADMIN);

        Mockito.when(teamMembershipRepository.findByTeamIdAndUserId(teamId, userId))
                .thenReturn(Optional.of(membership));

        Mockito.when(teamMembershipRepository.countByTeamIdAndRoleInTeam(teamId, TeamRole.ADMIN))
                .thenReturn(2L);

        teamMembershipService.removeMember(teamId, userId);

        Mockito.verify(teamMembershipRepository).delete(membership);
    }
}

