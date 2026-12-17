package automated_testing.practice_21_homework_DatabaseTesting;

import automated_testing_api_senior.dao.comparison.DaoAndModelAssertions;
import automated_testing_api_senior.generators.RandomModelGenerator;
import automated_testing_api_senior.models.CreateUserRequest;
import automated_testing_api_senior.models.CreateUserResponse;
import automated_testing_api_senior.models.comparison.ModelAssertions;
import automated_testing_api_senior.requests.skelethon.Endpoint;
import automated_testing_api_senior.requests.skelethon.requesters.CrudRequester;
import automated_testing_api_senior.requests.skelethon.requesters.ValidatedCrudRequester;
import automated_testing_api_senior.requests.steps.DataBaseSteps;
import automated_testing_api_senior.specs.RequestSpecs;
import automated_testing_api_senior.specs.ResponseSpecs;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CreateUserDatabaseTest extends DatabaseTestBase {
    private List<CreateUserResponse> getUsers() {
        return new ValidatedCrudRequester<CreateUserResponse>(
                RequestSpecs.adminSpec().noFilters(),
                Endpoint.ADMIN_USER,
                ResponseSpecs.requestReturnsOK()
        )
                .getAll(CreateUserResponse[].class);
    }

    @Test
    void adminCanCreateUserWithCorrectData() {
        var request = RandomModelGenerator.generate(CreateUserRequest.class);
        var created = createUser(request);
        ModelAssertions.assertThatModels(request, created).match();

        var actual = getUsers().stream()
                .filter(user -> user.getId() == created.getId())
                .findFirst()
                .orElseThrow();
        ModelAssertions.assertThatModels(request, actual).match();

        var row = DataBaseSteps.getUserByUsername(request.getUsername());
        DaoAndModelAssertions.assertThat(request, row).match();
        DaoAndModelAssertions.assertThat(actual, row).match();
    }

    @ParameterizedTest(name = "Недопустимый логин, вариант {index}")
    @MethodSource("automated_testing.practice_8_1_practice_ApiTestsSenior.CreateUserSeniorTest#userInvalidData")
    void adminCannotCreateInvalidUser(String username, String password, String role, String field, List<String> errors) {
        var request = CreateUserRequest.builder()
                .username(username)
                .password(password)
                .role(role)
                .build();
        new CrudRequester(
                RequestSpecs.adminSpec().noFilters(),
                Endpoint.ADMIN_USER,
                ResponseSpecs.requestReturnsBadRequest(field, errors)
        )
                .post(request);

        assertThat(getUsers().stream().map(CreateUserResponse::getUsername)).doesNotContain(username);
        assertThat(DataBaseSteps.findUser(username)).isEmpty();
    }
}
