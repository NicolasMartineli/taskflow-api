package com.nicolasmartineli.taskflow_api.repositories;

import com.nicolasmartineli.taskflow_api.models.Team;
import com.nicolasmartineli.taskflow_api.models.TeamMembership;
import com.nicolasmartineli.taskflow_api.models.User;
import com.nicolasmartineli.taskflow_api.models.enums.TeamRole;
import com.nicolasmartineli.taskflow_api.support.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class TeamMembershipRepositoryTest {

    @Autowired
    private TestEntityManager testEntityManager;

    @Autowired
    private TeamMembershipRepository teamMembershipRepository;

    @Test
    void countByTeamIdAndRoleInTeam() {
        Team teamA = new Team();
        teamA.setName("Team A");
        testEntityManager.persist(teamA);

        Team teamB = new Team();
        teamB.setName("Team B");
        testEntityManager.persist(teamB);

        User user1 = createUser("User 1", "user1@test.com");
        User user2 = createUser("User 2", "user2@test.com");
        User user3 = createUser("User 3", "user3@test.com");
        User user4 = createUser("User 4", "user4@test.com");

        TeamMembership teamMembership1 = new TeamMembership();
        teamMembership1.setRoleInTeam(TeamRole.ADMIN);
        teamMembership1.setUser(user1);
        teamMembership1.setTeam(teamA);
        testEntityManager.persist(teamMembership1);

        TeamMembership teamMembership2 = new TeamMembership();
        teamMembership2.setRoleInTeam(TeamRole.ADMIN);
        teamMembership2.setUser(user2);
        teamMembership2.setTeam(teamA);
        testEntityManager.persist(teamMembership2);

        TeamMembership teamMembership3 = new TeamMembership();
        teamMembership3.setRoleInTeam(TeamRole.MEMBER);
        teamMembership3.setUser(user3);
        teamMembership3.setTeam(teamA);
        testEntityManager.persist(teamMembership3);

        TeamMembership teamMembership4 = new TeamMembership();
        teamMembership4.setRoleInTeam(TeamRole.ADMIN);
        teamMembership4.setUser(user4);
        teamMembership4.setTeam(teamB);
        testEntityManager.persist(teamMembership4);

        testEntityManager.flush();
        testEntityManager.clear();

        assertThat(teamMembershipRepository.countByTeamIdAndRoleInTeam(teamA.getId(), TeamRole.ADMIN)).isEqualTo(2);
    }

    private User createUser(String name, String email){
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPassword("password123");
        return testEntityManager.persist(user);
    }
}
