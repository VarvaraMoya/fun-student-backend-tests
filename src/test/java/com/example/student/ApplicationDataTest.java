package com.example.student;

import com.example.student.configuration.AppInitializer;
import com.example.student.dto.user.UserRequest;
import com.example.student.exception.EmailAlreadyExistsException;
import com.example.student.model.Role;
import com.example.student.repository.StudentRepository;
import com.example.student.repository.UserRepository;
import com.example.student.service.UserService;
import com.example.student.support.IntegrationTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApplicationDataTest extends IntegrationTestSupport {
    @Autowired
    private AppInitializer initializer;

    @Autowired
    private StudentRepository students;

    @Autowired
    private UserRepository users;

    @Autowired
    private UserService userService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void repeatedInitializationDoesNotDuplicateData() {
        long studentCount = students.count();
        long userCount = users.count();

        initializer.init();

        assertThat(students.count()).isEqualTo(studentCount);
        assertThat(users.count()).isEqualTo(userCount);
    }

    @Test
    void registrationStoresEncodedPasswordAndRejectsDuplicateEmail() {
        UserRequest request = new UserRequest("registered@example.com", "example-password", Set.of(Role.TEACHER));

        assertThat(userService.register(request)).isTrue();
        assertThat(userService.register(request)).isFalse();

        String storedPassword = users.findByEmail(request.getEmail()).orElseThrow().getPassword();
        assertThat(storedPassword).isNotEqualTo(request.getPassword());
        assertThat(passwordEncoder.matches(request.getPassword(), storedPassword)).isTrue();
    }

    @Test
    void registrationRejectsMissingEmail() {
        long count = users.count();

        assertThat(userService.register(new UserRequest(null, "example-password", Set.of(Role.TEACHER)))).isFalse();
        assertThat(users.count()).isEqualTo(count);
    }

    @Test
    void savingExistingEmailThrowsDuplicateEmailException() {
        UserRequest request = new UserRequest("admin@example.com", "example-password", Set.of(Role.TEACHER));

        assertThatThrownBy(() -> userService.save(request)).isInstanceOf(EmailAlreadyExistsException.class);
    }
}
