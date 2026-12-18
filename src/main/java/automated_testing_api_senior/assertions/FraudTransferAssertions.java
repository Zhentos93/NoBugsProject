package automated_testing_api_senior.assertions;

import automated_testing_api_senior.models.CreateAccountResponse;
import automated_testing_api_senior.models.TransferRequest;
import automated_testing_api_senior.models.TransferResponse;
import automated_testing_api_senior.models.comparison.ModelAssertions;
import automated_testing_api_senior.models.enums.TransferOutcome;
import automated_testing_api_senior.requests.steps.AccountSteps;
import com.github.tomakehurst.wiremock.common.Json;
import common.annotations.FraudCheckMock;
import common.extensions.FraudCheckWireMockExtension.Decision;
import common.storage.SessionStorage;
import org.assertj.core.api.SoftAssertions;

import java.math.BigDecimal;
import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

public record FraudTransferAssertions(CreateAccountResponse sender, CreateAccountResponse receiver,
                                      long senderUserId, TransferRequest transfer) {
    public void verifyDecision(TransferResponse actual, Decision decision, TransferOutcome outcome) {
        var expected = expectedTransfer(outcome)
                .fraudRiskScore(decision.riskScore())
                .requiresManualReview(decision.requiresManualReview())
                .requiresVerification(decision.additionalVerificationRequired())
                .build();
        ModelAssertions.assertThatModels(expected, actual).match();
    }

    public void verifyManualReview(TransferResponse actual) {
        var expected = expectedTransfer(TransferOutcome.MANUAL_REVIEW_REQUIRED)
                .fraudRiskScore(0.5)
                .requiresManualReview(true)
                .requiresVerification(false)
                .build();
        ModelAssertions.assertThatModels(expected, actual).match();
    }

    private TransferResponse.TransferResponseBuilder expectedTransfer(TransferOutcome outcome) {
        return TransferResponse.builder()
                .status(outcome.name())
                .message(outcome.getMessage())
                .amount(transfer.getAmount())
                .senderAccountId(sender.getId())
                .receiverAccountId(receiver.getId());
    }

    public void verifyFraudRequest(TransferResponse actual) {
        assertThat(actual.getTransactionId()).isPositive();
        var request = postRequestedFor(urlPathEqualTo(FraudCheckMock.DEFAULT_ENDPOINT));
        verify(1, request);
        String expectedBody = Json.write(Map.of(
                "transactionId", actual.getTransactionId(),
                "transactionType", "TRANSFER_OUT",
                "amount", transfer.getAmount(),
                "customerId", senderUserId,
                "accountId", sender.getId(),
                "accountNumber", sender.getAccountNumber(),
                "relatedAccountId", receiver.getId(),
                "relatedAccountNumber", receiver.getAccountNumber()
        ));
        verify(1, request.withRequestBody(equalToJson(expectedBody, false, true)));
    }

    public void checkBalances(TransferOutcome outcome) {
        boolean approved = outcome == TransferOutcome.APPROVED;
        var actualSender = AccountSteps.findAccountById(
                AccountSteps.getAccounts(SessionStorage.getSteps(1).userSpec()), sender.getId());
        var actualReceiver = AccountSteps.findAccountById(
                AccountSteps.getAccounts(SessionStorage.getSteps(2).userSpec()), receiver.getId());

        BigDecimal moved = approved ? BigDecimal.valueOf(transfer.getAmount()) : BigDecimal.ZERO;
        var softly = new SoftAssertions();
        softly.assertThat(BigDecimal.valueOf(actualSender.getBalance()))
                .as("Баланс отправителя, счёт %d", sender.getId())
                .isEqualByComparingTo(BigDecimal.valueOf(sender.getBalance()).subtract(moved));
        softly.assertThat(BigDecimal.valueOf(actualReceiver.getBalance()))
                .as("Баланс получателя, счёт %d", receiver.getId())
                .isEqualByComparingTo(BigDecimal.valueOf(receiver.getBalance()).add(moved));
        softly.assertAll();
    }
}
