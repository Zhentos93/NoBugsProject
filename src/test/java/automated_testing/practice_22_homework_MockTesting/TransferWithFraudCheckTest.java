package automated_testing.practice_22_homework_MockTesting;

import automated_testing_api_senior.models.enums.TransferOutcome;
import automated_testing_api_senior.providers.FraudDecisions;
import automated_testing_api_senior.providers.FraudFailures;
import automated_testing_api_senior.requests.steps.AccountSteps;
import common.annotations.AccountSession;
import common.annotations.BalanceSession;
import common.annotations.FraudCheckMock;
import common.annotations.UserSession;
import common.extensions.FraudCheckWireMockExtension.Decision;
import common.storage.SessionStorage;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ArgumentsSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

@FraudCheckMock
public class TransferWithFraudCheckTest extends FraudTransferFixture {
    @ParameterizedTest(name = "{0} → {1}")
    @ArgumentsSource(FraudDecisions.class)
    @UserSession(value = 2, uiAuth = false)
    @AccountSession({1, 1})
    @BalanceSession(user = 1, account = 1)
    void shouldApplyFraudDecision(Decision decision, TransferOutcome outcome) {
        var actual = AccountSteps.transferWithFraudCheck(SessionStorage.getSteps(1).userSpec(), transfer);

        assertAll(
                () -> checks.verifyFraudRequest(actual),
                () -> checks.verifyDecision(actual, decision, outcome),
                () -> assertThat(actual.getFraudReason()).isEqualTo(decision.reason()),
                () -> checks.checkBalances(outcome)
        );
    }

    @ParameterizedTest(name = "{0} → ручная проверка")
    @ArgumentsSource(FraudFailures.class)
    @UserSession(value = 2, uiAuth = false)
    @AccountSession({1, 1})
    @BalanceSession(user = 1, account = 1)
    void shouldRequestManualReviewOnServiceFailure(FraudFailures.Failure failure) {
        var actual = AccountSteps.transferWithFraudCheck(SessionStorage.getSteps(1).userSpec(), transfer);

        assertAll(
                () -> checks.verifyFraudRequest(actual),
                () -> checks.verifyManualReview(actual),
                () -> assertThat(actual.getFraudReason()).startsWith(failure.reasonPrefix()),
                () -> checks.checkBalances(TransferOutcome.MANUAL_REVIEW_REQUIRED)
        );
    }
}
