package automated_testing.practice_21_homework_DatabaseTesting;

import automated_testing_api_senior.generators.RandomData;
import automated_testing_api_senior.models.DepositRequest;
import automated_testing_api_senior.requests.skelethon.Endpoint;
import automated_testing_api_senior.requests.skelethon.requesters.CrudRequester;
import automated_testing_api_senior.requests.steps.DataBaseSteps;
import automated_testing_api_senior.specs.ResponseSpecs;
import io.restassured.specification.ResponseSpecification;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class DepositDatabaseTest extends DatabaseTestBase {
    private static final String CASES = "automated_testing.practice_8_2_homework_ApiTestsSenior.DepositSeniorTest#";

    @ParameterizedTest
    @MethodSource(CASES + "minimumDepositAmounts")
    void minimumDeposit(double amount) {
        checkDeposit(amount, true);
    }

    @ParameterizedTest
    @MethodSource(CASES + "maximumDepositAmounts")
    void maximumDeposit(double amount) {
        checkDeposit(amount, true);
    }

    @Test
    void zeroDepositRejected() {
        checkDeposit(0, false);
    }

    @ParameterizedTest
    @MethodSource(CASES + "depositAmountsOutsideAllowedRange")
    void outOfRangeDepositRejected(double amount) {
        checkDeposit(amount, false);
    }

    private void checkDeposit(double amount, boolean accepted) {
        var owner = customer();
        var account = owner.createAccount();
        var initial = BigDecimal.valueOf(account.getBalance());
        deposit(
                owner,
                account.getId(),
                amount,
                accepted ? ResponseSpecs.requestReturnsOK() : ResponseSpecs.requestReturnsBadRequest()
        );

        checkAccount(owner, account, accepted ? initial.add(BigDecimal.valueOf(amount)) : initial);
    }

    @Test
    void missingAccountRejected() {
        var owner = customer();
        var account = owner.createAccount();
        long missing = RandomData.getNonExistentAccountId();
        assertThat(DataBaseSteps.findAccount(missing)).isEmpty();
        deposit(owner, missing, RandomData.getValidDepositAmount(), ResponseSpecs.requestReturnsForbidden());

        checkAccount(owner, account, BigDecimal.ZERO);
        assertThat(DataBaseSteps.findAccount(missing)).isEmpty();
    }

    @Test
    void foreignAccountRejected() {
        var sender = customer();
        var other = customer();
        var ownAccount = sender.createAccount();
        var foreignAccount = other.createAccount();
        deposit(
                sender,
                foreignAccount.getId(),
                RandomData.getValidDepositAmount(),
                ResponseSpecs.requestReturnsForbidden()
        );

        checkAccount(sender, ownAccount, BigDecimal.ZERO);
        checkAccount(other, foreignAccount, BigDecimal.ZERO);
    }

    private void deposit(Customer user, long id, double amount, ResponseSpecification response) {
        var request = DepositRequest.builder().id(id).balance(amount).build();
        softly.assertThatCode(() -> new CrudRequester(user.spec(), Endpoint.DEPOSIT, response).post(request))
                .as("HTTP, пополнение %s", amount).doesNotThrowAnyException();
    }
}
