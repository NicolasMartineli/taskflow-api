package com.nicolasmartineli.taskflow_api.repositories;

import com.nicolasmartineli.taskflow_api.models.Project;
import com.nicolasmartineli.taskflow_api.models.Team;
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
public class ProjectRepositoryTest {

    @Autowired
    TestEntityManager testEntityManager;

    @Autowired
    ProjectRepository projectRepository;

    @Test
    void existsByNameAndTeamIdAndIdNot() {
        Team teamA = new Team();
        teamA.setName("Team A");
        testEntityManager.persist(teamA);

        Team teamB = new Team();
        teamB.setName("Team B");
        testEntityManager.persist(teamB);

        Project project1 = new Project();
        project1.setName("Backend");
        project1.setTeam(teamA);
        testEntityManager.persist(project1);

        Project project2 = new Project();
        project2.setName("Frontend");
        project2.setTeam(teamA);
        testEntityManager.persist(project2);

        testEntityManager.flush();
        testEntityManager.clear();

        assertThat(projectRepository.existsByNameAndTeamIdAndIdNot("Backend", teamA.getId(), project2.getId()))
                .isTrue();


        assertThat(projectRepository.existsByNameAndTeamIdAndIdNot("Backend", teamA.getId(), project1.getId()))
                .isFalse();

        assertThat(projectRepository.existsByNameAndTeamIdAndIdNot("Backend", teamB.getId(), project2.getId()))
                .isFalse();
    }
}

