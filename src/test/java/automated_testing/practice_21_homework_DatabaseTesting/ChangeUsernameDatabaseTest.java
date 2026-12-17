package automated_testing.practice_21_homework_DatabaseTesting;

import automated_testing_api_senior.dao.comparison.DaoAndModelAssertions;
import automated_testing_api_senior.generators.RandomModelGenerator;
import automated_testing_api_senior.models.ChangeUsernameRequest;
import automated_testing_api_senior.models.comparison.ModelAssertions;
import automated_testing_api_senior.requests.skelethon.Endpoint;
import automated_testing_api_senior.requests.skelethon.requesters.CrudRequester;
import automated_testing_api_senior.requests.steps.AccountSteps;
import automated_testing_api_senior.requests.steps.DataBaseSteps;
import automated_testing_api_senior.specs.ResponseSpecs;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;

class ChangeUsernameDatabaseTest extends DatabaseTestBase {
    @Test
    void userCanChangeName() {
        var owner = customer();
        var before = AccountSteps.getProfile(owner.spec());
        var request = RandomModelGenerator.generate(ChangeUsernameRequest.class);
        assertThat(request.getName()).isNotEqualTo(before.getName());
        new CrudRequester(owner.spec(), Endpoint.CUSTOMER_PROFILE, ResponseSpecs.requestReturnsOK()).put(request);

        var profile = AccountSteps.getProfile(owner.spec());
        ModelAssertions.assertThatModels(request, profile).match();
        softly.assertThat(profile.getUsername()).isEqualTo(before.getUsername());
        softly.assertThat(profile.getRole()).isEqualTo(before.getRole());

        var row = DataBaseSteps.getUserById(owner.id());
        DaoAndModelAssertions.assertThat(request, row).match();
        DaoAndModelAssertions.assertThat(profile, row).match();
    }

    @ParameterizedTest
    @MethodSource("automated_testing.practice_8_2_homework_ApiTestsSenior.ChangeUsernameSeniorTest#invalidNames")
    void invalidNameLeavesProfileUnchanged(String name) {
        var owner = customer();
        var before = AccountSteps.getProfile(owner.spec());
        var request = ChangeUsernameRequest.builder().name(name).build();
        new CrudRequester(owner.spec(), Endpoint.CUSTOMER_PROFILE, ResponseSpecs.requestReturnsBadRequest()).put(request);

        var after = AccountSteps.getProfile(owner.spec());
        softly.assertThat(after.getName()).isEqualTo(before.getName());
        softly.assertThat(after.getUsername()).isEqualTo(before.getUsername());
        softly.assertThat(after.getRole()).isEqualTo(before.getRole());

        var row = DataBaseSteps.getUserById(owner.id());
        DaoAndModelAssertions.assertThat(before, row).match();
        DaoAndModelAssertions.assertThat(after, row).match();
    }
}
