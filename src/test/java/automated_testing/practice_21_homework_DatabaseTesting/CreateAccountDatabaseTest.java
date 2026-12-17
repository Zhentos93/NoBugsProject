package automated_testing.practice_21_homework_DatabaseTesting;

import automated_testing_api_senior.requests.steps.DataBaseSteps;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class CreateAccountDatabaseTest extends DatabaseTestBase {
    @Test
    void userCanCreateAccount() {
        var owner = customer();
        var account = owner.createAccount();
        assertThat(account.getAccountNumber()).isNotBlank();
        assertThat(account.getBalance()).isZero();

        checkAccount(owner, account, BigDecimal.ZERO);
        assertThat(DataBaseSteps.getAccountsByCustomerId(owner.id())).hasSize(1);
    }
}
