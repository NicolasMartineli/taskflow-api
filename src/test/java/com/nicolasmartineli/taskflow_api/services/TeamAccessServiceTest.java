package com.nicolasmartineli.taskflow_api.services;

import com.nicolasmartineli.taskflow_api.exceptions.ResourceNotFoundException;
import com.nicolasmartineli.taskflow_api.models.TeamMembership;
import com.nicolasmartineli.taskflow_api.models.User;
import com.nicolasmartineli.taskflow_api.models.enums.TeamRole;
import com.nicolasmartineli.taskflow_api.repositories.TeamMembershipRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
public class TeamAccessServiceTest {

    @InjectMocks
    TeamAccessService teamAccessService;

    @Mock
    TeamMembershipRepository teamMembershipRepository;

    @Mock
    CurrentUserService currentUserService;

    @Test
    void shouldReturnTrueWhenUserIsMember() {
        UUID teamId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);

        Mockito.when(currentUserService.getCurrentUser()).thenReturn(user);
        Mockito.when(teamMembershipRepository.existsByTeamIdAndUserId(teamId, userId)).thenReturn(true);

        boolean result = teamAccessService.isMember(teamId);

        assertThat(result).isTrue();
    }

    @Test
    void shouldReturnFalseWhenUserIsNotMember() {
        UUID teamId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);

        Mockito.when(currentUserService.getCurrentUser()).thenReturn(user);
        Mockito.when(teamMembershipRepository.existsByTeamIdAndUserId(teamId, userId)).thenReturn(false);

        boolean result = teamAccessService.isMember(teamId);

        assertThat(result).isFalse();
    }

    @Test
    void shouldNotThrowWhenCheckingMemberAndUserIsMember() {
        UUID teamId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);

        Mockito.when(currentUserService.getCurrentUser()).thenReturn(user);
        Mockito.when(teamMembershipRepository.existsByTeamIdAndUserId(teamId, userId)).thenReturn(true);

        assertThatCode(() -> teamAccessService.checkMember(teamId))
                .doesNotThrowAnyException();
    }

    @Test
    void shouldThrowResourceNotFoundWhenCheckingMemberAndUserIsNotMember() {
        UUID teamId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);

        Mockito.when(currentUserService.getCurrentUser()).thenReturn(user);
        Mockito.when(teamMembershipRepository.existsByTeamIdAndUserId(teamId, userId)).thenReturn(false);

        assertThatThrownBy(() -> teamAccessService.checkMember(teamId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldReturnTrueWhenUserIsTeamAdmin() {
        UUID teamId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);

        TeamMembership membership = new TeamMembership();
        membership.setRoleInTeam(TeamRole.ADMIN);

        Mockito.when(currentUserService.getCurrentUser()).thenReturn(user);
        Mockito.when(teamMembershipRepository.findByTeamIdAndUserId(teamId, userId))
                .thenReturn(Optional.of(membership));

        boolean result = teamAccessService.isTeamAdmin(teamId);

        assertThat(result).isTrue();
    }

    @Test
    void shouldReturnFalseWhenUserIsNotTeamAdmin() {
        UUID teamId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);

        TeamMembership membership = new TeamMembership();
        membership.setRoleInTeam(TeamRole.MEMBER);

        Mockito.when(currentUserService.getCurrentUser()).thenReturn(user);
        Mockito.when(teamMembershipRepository.findByTeamIdAndUserId(teamId, userId))
                .thenReturn(Optional.of(membership));

        boolean result = teamAccessService.isTeamAdmin(teamId);

        assertThat(result).isFalse();
    }

    @Test
    void shouldReturnFalseWhenCheckingTeamAdminAndUserIsNotInTeam() {
        UUID teamId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);

        Mockito.when(currentUserService.getCurrentUser()).thenReturn(user);
        Mockito.when(teamMembershipRepository.findByTeamIdAndUserId(teamId, userId))
                .thenReturn(Optional.empty());

        boolean result = teamAccessService.isTeamAdmin(teamId);

        assertThat(result).isFalse();
    }

    @Test
    void shouldNotThrowWhenCheckingAdminAndUserIsTeamAdmin() {
        UUID teamId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);

        TeamMembership membership = new TeamMembership();
        membership.setRoleInTeam(TeamRole.ADMIN);

        Mockito.when(currentUserService.getCurrentUser()).thenReturn(user);
        Mockito.when(teamMembershipRepository.findByTeamIdAndUserId(teamId, userId))
                .thenReturn(Optional.of(membership));

        assertThatCode(() -> teamAccessService.checkAdmin(teamId))
                .doesNotThrowAnyException();
    }

    @Test
    void shouldThrowResourceNotFoundWhenCheckingAdminAndUserIsNotTeamAdmin() {
        UUID teamId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);

        TeamMembership membership = new TeamMembership();
        membership.setRoleInTeam(TeamRole.MEMBER);

        Mockito.when(currentUserService.getCurrentUser()).thenReturn(user);
        Mockito.when(teamMembershipRepository.findByTeamIdAndUserId(teamId, userId))
                .thenReturn(Optional.of(membership));

        assertThatThrownBy(() -> teamAccessService.checkAdmin(teamId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldNotThrowWhenCheckingSelfAccessForSameUser() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);

        Mockito.when(currentUserService.getCurrentUser()).thenReturn(user);

        assertThatCode(() -> teamAccessService.checkSelfAccess(userId))
                .doesNotThrowAnyException();
    }

    @Test
    void shouldThrowResourceNotFoundWhenCheckingSelfAccessForDifferentUser() {
        UUID currentUserId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        User user = new User();
        user.setId(currentUserId);

        Mockito.when(currentUserService.getCurrentUser()).thenReturn(user);

        assertThatThrownBy(() -> teamAccessService.checkSelfAccess(targetUserId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}