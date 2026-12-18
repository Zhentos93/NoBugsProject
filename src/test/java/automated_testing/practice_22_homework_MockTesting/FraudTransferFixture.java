package automated_testing.practice_22_homework_MockTesting;

import automated_testing.practice_8_2_homework_ApiTestsSenior.BaseSeniorTest;
import automated_testing_api_senior.assertions.FraudTransferAssertions;
import automated_testing_api_senior.generators.RandomData;
import automated_testing_api_senior.models.TransferRequest;
import automated_testing_api_senior.requests.steps.AccountSteps;
import common.annotations.APIVersion;
import common.extensions.AccountSessionExtension;
import common.extensions.BackendVersion;
import common.extensions.BalanceSessionExtension;
import common.extensions.UserSessionExtension;
import common.storage.AccountSessionStorage;
import common.storage.SessionStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.parallel.ResourceLock;

@APIVersion(BackendVersion.FRAUD)
@ExtendWith({UserSessionExtension.class, AccountSessionExtension.class, BalanceSessionExtension.class})
@ResourceLock("fraud-check-wiremock")
public abstract class FraudTransferFixture extends BaseSeniorTest {
    protected TransferRequest transfer;
    protected FraudTransferAssertions checks;

    @BeforeEach
    protected void prepareTransfer() {
        var sender = AccountSessionStorage.getAccount(1, 1);
        var receiver = AccountSessionStorage.getAccount(2, 1);
        long senderUserId = AccountSteps.getProfile(SessionStorage.getSteps(1).userSpec().noFilters()).getId();
        double amount = RandomData.getValidAmountNotGreaterThan(sender.getBalance());
        transfer = TransferRequest.builder()
                .senderAccountId(sender.getId())
                .receiverAccountId(receiver.getId())
                .amount(RandomData.roundToCents(amount))
                .build();
        checks = new FraudTransferAssertions(sender, receiver, senderUserId, transfer);
    }
}
