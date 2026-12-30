package com.nicolasmartineli.taskflow_api.repositories;

import com.nicolasmartineli.taskflow_api.models.User;
import com.nicolasmartineli.taskflow_api.repositories.specs.UserSpec;
import com.nicolasmartineli.taskflow_api.support.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class UserRepositoryTest {

    @Autowired
    TestEntityManager testEntityManager;

    @Autowired
    UserRepository userRepository;

    @Test
    void shouldFilterUsersWithUserSpec() {
        createUser("Nicolas Martineli", "nicolas@gmail.com");
        createUser("Gabriel Lopes", "gabriel@gmail.com");

        testEntityManager.flush();
        testEntityManager.clear();

        List<User> byName = userRepository.findAll(UserSpec.nameLike("nico"));
        assertThat(byName).extracting(User::getName)
                .containsExactly("Nicolas Martineli");

        List<User> byEmail = userRepository.findAll(UserSpec.emailLike("GABRIEL@"));
        assertThat(byEmail).extracting(User::getEmail)
                .containsExactly("gabriel@gmail.com");

        List<User> allByBlankName = userRepository.findAll(UserSpec.nameLike("   "));
        assertThat(allByBlankName).extracting(User::getName)
                .containsExactlyInAnyOrder("Nicolas Martineli", "Gabriel Lopes");

        List<User> notFound = userRepository.findAll(UserSpec.nameLike("xyz"));
        assertThat(notFound).isEmpty();
    }

    @Test
    void shouldPopulateAuditDatesWhenSavingUser() {
        User user = new User();
        user.setName("Audit User");
        user.setEmail("audit@test.com");
        user.setPassword("password123");

        User saved = userRepository.saveAndFlush(user);

        assertThat(saved.getRegistrationDate()).isNotNull();
        assertThat(saved.getUpdateDate()).isNotNull();
    }

    private User createUser(String name, String email) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPassword("password123");
        return testEntityManager.persist(user);
    }
}