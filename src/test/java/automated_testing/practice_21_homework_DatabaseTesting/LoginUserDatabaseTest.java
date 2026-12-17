package automated_testing.practice_21_homework_DatabaseTesting;

import automated_testing_api_senior.dao.comparison.DaoAndModelAssertions;
import automated_testing_api_senior.generators.RandomModelGenerator;
import automated_testing_api_senior.models.CreateUserRequest;
import automated_testing_api_senior.models.LoginUserRequest;
import automated_testing_api_senior.models.LoginUserResponse;
import automated_testing_api_senior.models.UserRole;
import automated_testing_api_senior.requests.skelethon.Endpoint;
import automated_testing_api_senior.requests.skelethon.requesters.CrudRequester;
import automated_testing_api_senior.requests.steps.DataBaseSteps;
import automated_testing_api_senior.specs.RequestSpecs;
import automated_testing_api_senior.specs.ResponseSpecs;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.blankOrNullString;
import static org.hamcrest.Matchers.not;

class LoginUserDatabaseTest extends DatabaseTestBase {
    @Test
    void adminCanGenerateAuthToken() {
        checkLogin(CreateUserRequest.getAdmin(), UserRole.ADMIN);
    }

    @Test
    void userCanGenerateAuthToken() {
        var user = RandomModelGenerator.generate(CreateUserRequest.class);
        createUser(user);
        checkLogin(user, UserRole.USER);
    }

    private void checkLogin(CreateUserRequest user, UserRole role) {
        var before = DataBaseSteps.getUserByUsername(user.getUsername());
        var request = LoginUserRequest.builder()
                .username(user.getUsername())
                .password(user.getPassword())
                .build();
        var login = new CrudRequester(
                RequestSpecs.unAuthSpec().noFilters(), Endpoint.LOGIN, ResponseSpecs.requestReturnsOK()
        )
                .post(request)
                .header(RequestSpecs.AUTHORIZATION_HEADER, not(blankOrNullString()))
                .extract()
                .as(LoginUserResponse.class);
        assertThat(login.getUsername()).isEqualTo(user.getUsername());
        assertThat(login.getRole()).isEqualTo(role.name());

        var after = DataBaseSteps.getUserById(before.getId());
        assertThat(after).isEqualTo(before);
        DaoAndModelAssertions.assertThat(login, after).match();
    }
}
