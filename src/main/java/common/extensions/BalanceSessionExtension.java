package common.extensions;

import automated_testing_api_senior.generators.RandomData;
import automated_testing_api_senior.models.CreateAccountResponse;
import automated_testing_api_senior.models.DepositAmountRequest;
import automated_testing_api_senior.requests.steps.AccountSteps;
import common.annotations.AccountSession;
import common.annotations.BalanceSession;
import common.storage.AccountSessionStorage;
import common.storage.SessionStorage;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.util.List;

public class BalanceSessionExtension implements BeforeEachCallback {
    @Override
    public void beforeEach(ExtensionContext extensionContext) {
        BalanceSession annotation = extensionContext.getRequiredTestMethod().getAnnotation(BalanceSession.class);
        if (annotation == null) {
            return;
        }

        AccountSession accountSession = extensionContext.getRequiredTestMethod().getAnnotation(AccountSession.class);
        if (accountSession == null) {
            throw new IllegalArgumentException("BalanceSession requires AccountSession");
        }

        int user = annotation.user();
        int account = annotation.account();
        int[] counts = accountSession.value();
        if (user < 0 || user > counts.length || account < 0 || account > 0 && (user == 0 || account > counts[user - 1])) {
            throw new IllegalArgumentException("Для пополнения укажите существующего пользователя и его счёт");
        }

        boolean fraud = BackendVersion.FRAUD.equals(APIVersionCondition.currentVersion(extensionContext));
        int first = user == 0 ? 1 : user;
        int last = user == 0 ? counts.length : user;
        for (int number = first; number <= last; number++) {
            var spec = SessionStorage.getSteps(number).userSpec();
            var accounts = account == 0
                    ? AccountSessionStorage.getAccounts(number)
                    : List.of(AccountSessionStorage.getAccount(number, account));

            for (CreateAccountResponse target : accounts) {
                double amount = RandomData.getValidDepositAmount();
                if (fraud) {
                    amount = RandomData.roundToCents(amount);
                    AccountSteps.deposit(spec, new DepositAmountRequest(target.getId(), amount));
                } else {
                    AccountSteps.deposit(spec, target.getId(), amount);
                }
                target.setBalance(amount);
            }
        }
    }
}
