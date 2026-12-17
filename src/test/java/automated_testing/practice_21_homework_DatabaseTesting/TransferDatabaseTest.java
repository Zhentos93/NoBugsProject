package automated_testing.practice_21_homework_DatabaseTesting;

import automated_testing_api_senior.generators.RandomData;
import automated_testing_api_senior.requests.steps.AccountSteps;
import automated_testing_api_senior.specs.ResponseSpecs;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class TransferDatabaseTest extends DatabaseTestBase {
    private static final String CASES = "automated_testing.practice_8_2_homework_ApiTestsSenior.TransferSeniorTest#";

    private static final int INITIAL_BALANCE = 100;
    private static final int DEPOSIT_LIMIT = 5000;
    private static final int LARGE_BALANCE = 2 * DEPOSIT_LIMIT + INITIAL_BALANCE;

    @Test
    void minimumTransferBetweenOwnAccounts() {
        var owner = customer();
        checkTransfer(owner, owner, 0.01, INITIAL_BALANCE, true);
    }

    @Test
    void minimumTransferToAnotherCustomer() {
        checkTransfer(customer(), customer(), 0.011, INITIAL_BALANCE, true);
    }

    @ParameterizedTest
    @MethodSource(CASES + "maximumTransferAmounts")
    void maximumTransfer(double amount) {
        var owner = customer();
        checkTransfer(owner, owner, amount, LARGE_BALANCE, true);
    }

    @Test
    void zeroTransferRejected() {
        var owner = customer();
        checkTransfer(owner, owner, 0, INITIAL_BALANCE, false);
    }

    @ParameterizedTest
    @MethodSource(CASES + "transferAmountsOutsideAllowedRange")
    void outOfRangeTransferRejected(double amount) {
        var owner = customer();
        int initial = amount > RandomData.MAX_TRANSFER_AMOUNT ? LARGE_BALANCE : INITIAL_BALANCE;
        checkTransfer(owner, owner, amount, initial, false);
    }

    @Test
    void insufficientFunds() {
        var owner = customer();
        checkTransfer(owner, owner, RandomData.getAmountGreaterThan(INITIAL_BALANCE), INITIAL_BALANCE, false);
    }

    private void checkTransfer(Customer sender, Customer receiver, double amount, int initial, boolean accepted) {
        var source = sender.createAccount();
        var target = receiver.createAccount();
        // Крупный перевод обеспечиваем несколькими допустимыми пополнениями.
        if (initial > DEPOSIT_LIMIT) {
            double[] deposits = {DEPOSIT_LIMIT, DEPOSIT_LIMIT, initial - 2 * DEPOSIT_LIMIT};
            AccountSteps.depositAll(sender.spec(), source.getId(), deposits);
        } else {
            AccountSteps.deposit(sender.spec(), source.getId(), initial);
        }
        var funded = AccountSteps.findAccountById(AccountSteps.getAccounts(sender.spec()), source.getId());
        assertThat(funded.getBalance()).isEqualTo(initial);

        softly.assertThatCode(() -> AccountSteps.transfer(
                sender.spec(),
                        source.getId(),
                        target.getId(), amount,
                        accepted ? ResponseSpecs.requestReturnsOK() : ResponseSpecs.requestReturnsBadRequest())
                )
                .as("HTTP, перевод %s", amount).doesNotThrowAnyException();

        BigDecimal moved = accepted ? BigDecimal.valueOf(amount) : BigDecimal.ZERO;
        var debit = checkAccount(sender, source, BigDecimal.valueOf(initial).subtract(moved));
        var credit = checkAccount(receiver, target, moved);
        softly.assertThat(debit.add(credit)).isEqualByComparingTo(BigDecimal.valueOf(initial));
    }
}
