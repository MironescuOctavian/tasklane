package com.octavianmironescu.tasklane.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.octavianmironescu.tasklane.auth.AuthDtos.RegisterRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** BCrypt accepts at most 72 bytes, and letters such as "ș" take two bytes each. */
class RegisterRequestTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    @Test
    void passwordOfExactly72BytesIsAcceptedAndCanBeHashed() {
        for (String password : List.of("a".repeat(72), "ș".repeat(36))) {
            assertThat(invalidFields(password)).isEmpty();
            assertThatCode(() -> new SecurityConfig().passwordEncoder().encode(password)).doesNotThrowAnyException();
        }
    }

    @Test
    void passwordOver72BytesIsRejectedEvenWhenItHasFewerCharacters() {
        assertThat(invalidFields("a".repeat(73))).containsExactly("password");
        assertThat(invalidFields("ș".repeat(37))).containsExactly("password");
    }

    private static List<String> invalidFields(String password) {
        return validator.validate(new RegisterRequest("alice@example.com", "Alice", password)).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .toList();
    }
}
