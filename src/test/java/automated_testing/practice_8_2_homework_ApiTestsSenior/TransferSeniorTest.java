package automated_testing.practice_8_2_homework_ApiTestsSenior;

import automated_testing_api_senior.generators.RandomData;
import automated_testing_api_senior.models.CreateAccountResponse;
import automated_testing_api_senior.models.CreateUserRequest;
import automated_testing_api_senior.requests.steps.AccountSteps;
import automated_testing_api_senior.requests.steps.AdminSteps;
import automated_testing_api_senior.specs.RequestSpecs;
import automated_testing_api_senior.specs.ResponseSpecs;
import common.annotations.APIVersion;
import common.extensions.BackendVersion;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static automated_testing_api_senior.generators.RandomData.MAX_TRANSFER_AMOUNT;

@APIVersion(BackendVersion.DELETION)
public class TransferSeniorTest extends BaseSeniorTest {

    @Test
    public void shouldAllowAuthorizedUserToTransferMinimumAmountBetweenOwnAccounts() {
        // проверяем создание админом пользователя
        CreateUserRequest user = AdminSteps.createUser();

        // проверяем авторизацию созданного пользователя и сохраняем спецификацию с его токеном
        RequestSpecification userSpec = RequestSpecs.authAsUser(user.getUsername(), user.getPassword());

        // проверяем создание счёта авторизованным пользователем и сохраняем данные созданного счёта, с которого будем
        // переводить сумму
        CreateAccountResponse senderAccount = AccountSteps.createAccount(userSpec);

        // проверяем создание счёта авторизованным пользователем и сохраняем данные созданного счёта, на который будем
        // переводить сумму
        CreateAccountResponse receiverAccount = AccountSteps.createAccount(userSpec);

        double transferAmount = 0.01;
        double initialBalance = RandomData.getBalanceWithTransferReserve(transferAmount);

        // проверяем успешное пополнение счёта, с которого будем переводить переданную сумму
        AccountSteps.deposit(userSpec, senderAccount.getId(), initialBalance);

        // проверяем успешный перевод на переданную сумму
        AccountSteps.transfer(
                userSpec,
                senderAccount.getId(),
                receiverAccount.getId(),
                transferAmount,
                ResponseSpecs.requestReturnsOK()
        );

        double expectedSenderBalance = initialBalance - transferAmount;

        // запрашиваем актуальные счета пользователя после перевода
        CreateAccountResponse[] accounts = AccountSteps.getAccounts(userSpec);

        // находим счета пользователя в актуальном списке счетов по их ID
        CreateAccountResponse actualSenderAccount = AccountSteps.findAccountById(accounts, senderAccount.getId());
        CreateAccountResponse actualReceiverAccount = AccountSteps.findAccountById(accounts, receiverAccount.getId());

        // проверяем списание суммы с счёта, с которого переводили и её зачисление на счёт, на который переводили
        softly.assertThat(actualSenderAccount.getBalance()).isEqualTo(expectedSenderBalance);
        softly.assertThat(actualReceiverAccount.getBalance()).isEqualTo(transferAmount);
    }

    @Test
    public void shouldAllowAuthorizedUserToTransferMinimumAmountToAnotherUsersAccount() {
        // проверяем создание админом пользователя-отправителя
        CreateUserRequest senderUser = AdminSteps.createUser();

        // проверяем авторизацию созданного пользователя-отправителя и сохраняем спецификацию с его токеном
        RequestSpecification senderUserSpec = RequestSpecs.authAsUser(
                senderUser.getUsername(),
                senderUser.getPassword()
        );

        // проверяем создание счёта авторизованным пользователем-отправителем и сохраняем данные созданного счёта
        CreateAccountResponse senderAccount = AccountSteps.createAccount(senderUserSpec);

        // проверяем создание админом пользователя-получателя
        CreateUserRequest receiverUser = AdminSteps.createUser();

        // проверяем авторизацию созданного пользователя-получателя и сохраняем спецификацию с его токеном
        RequestSpecification receiverUserSpec = RequestSpecs.authAsUser(
                receiverUser.getUsername(),
                receiverUser.getPassword()
        );

        // проверяем создание счёта авторизованным пользователем-получателем и сохраняем данные созданного счёта
        CreateAccountResponse receiverAccount = AccountSteps.createAccount(receiverUserSpec);

        double transferAmount = 0.011;
        double initialBalance = RandomData.getBalanceWithTransferReserve(transferAmount);

        // проверяем успешное пополнение счёта-отправителя на переданную сумму
        AccountSteps.deposit(senderUserSpec, senderAccount.getId(), initialBalance);

        // проверяем успешный перевод денег получателю на переданную сумму
        AccountSteps.transfer(
                senderUserSpec,
                senderAccount.getId(),
                receiverAccount.getId(),
                transferAmount,
                ResponseSpecs.requestReturnsOK()
        );

        double expectedSenderBalance = initialBalance - transferAmount;

        // находим счета отправителя и получателя в актуальном списке счетов по их ID
        CreateAccountResponse actualSenderAccount = AccountSteps
                .findAccountById(AccountSteps.getAccounts(senderUserSpec), senderAccount.getId());

        CreateAccountResponse actualReceiverAccount = AccountSteps
                .findAccountById(AccountSteps.getAccounts(receiverUserSpec), receiverAccount.getId());

        // проверяем списание суммы со счёта отправителя и её зачисление на счёт получателя
        softly.assertThat(actualSenderAccount.getBalance()).isEqualTo(expectedSenderBalance);
        softly.assertThat(actualReceiverAccount.getBalance()).isEqualTo(transferAmount);
    }

    public static Stream<Arguments> maximumTransferAmounts() {
        return Stream.of(
                Arguments.of(9999.99),
                Arguments.of(10000.0)
        );
    }

    @MethodSource("maximumTransferAmounts")
    @ParameterizedTest
    public void shouldAllowAuthorizedUserToTransferMaximumAmount(double transferAmount) {
        // проверяем создание админом пользователя
        CreateUserRequest user = AdminSteps.createUser();

        // проверяем авторизацию созданного пользователя и сохраняем спецификацию с его токеном
        RequestSpecification userSpec = RequestSpecs.authAsUser(user.getUsername(), user.getPassword());

        // проверяем создание счёта авторизованным пользователем и сохраняем данные созданного счёта, с которого будем
        // переводить сумму
        CreateAccountResponse senderAccount = AccountSteps.createAccount(userSpec);

        // проверяем создание счёта авторизованным пользователем и сохраняем данные созданного счёта, на который будем
        // переводить сумму
        CreateAccountResponse receiverAccount = AccountSteps.createAccount(userSpec);

        // запас средств отделяет проверку лимита перевода от погрешности суммы пополнений
        double initialBalance = RandomData.getBalanceWithTransferReserve(transferAmount);
        double[] depositAmounts = RandomData.getDepositAmountsForTotal(initialBalance);

        // проверяем успешное пополнение счёта, с которого будем переводить переданную сумму
        AccountSteps.depositAll(userSpec, senderAccount.getId(), depositAmounts);

        double balanceBeforeTransfer = AccountSteps
                .findAccountById(AccountSteps.getAccounts(userSpec), senderAccount.getId())
                .getBalance();

        // проверяем успешный перевод на переданную сумму
        AccountSteps.transfer(
                userSpec,
                senderAccount.getId(),
                receiverAccount.getId(),
                transferAmount,
                ResponseSpecs.requestReturnsOK()
        );

        // запрашиваем актуальные счета пользователя после перевода
        CreateAccountResponse[] accounts = AccountSteps.getAccounts(userSpec);

        // находим счета пользователя в актуальном списке счетов по их ID
        CreateAccountResponse actualSenderAccount = AccountSteps.findAccountById(accounts, senderAccount.getId());
        CreateAccountResponse actualReceiverAccount = AccountSteps.findAccountById(accounts, receiverAccount.getId());

        // проверяем списание суммы с счёта, с которого переводили и её зачисление на счёт, на который переводили
        softly.assertThat(actualSenderAccount.getBalance()).isEqualTo(balanceBeforeTransfer - transferAmount);
        softly.assertThat(actualReceiverAccount.getBalance()).isEqualTo(transferAmount);
    }

    @Test
    public void shouldPreventAuthorizedUserFromTransferringZeroAmount() {
        // проверяем создание админом пользователя
        CreateUserRequest user = AdminSteps.createUser();

        // проверяем авторизацию созданного пользователя и сохраняем спецификацию с его токеном
        RequestSpecification userSpec = RequestSpecs.authAsUser(user.getUsername(), user.getPassword());

        // проверяем создание счёта авторизованным пользователем и сохраняем данные созданного счёта, с которого будем
        // переводить сумму
        CreateAccountResponse senderAccount = AccountSteps.createAccount(userSpec);

        // проверяем создание счёта авторизованным пользователем и сохраняем данные созданного счёта, на который будем
        // переводить сумму
        CreateAccountResponse receiverAccount = AccountSteps.createAccount(userSpec);

        double initialBalance = RandomData.getValidDepositAmount();

        // проверяем успешное пополнение счёта, с которого будем переводить переданную сумму
        AccountSteps.deposit(userSpec, senderAccount.getId(), initialBalance);

        // проверяем неуспешный перевод на переданную сумму
        AccountSteps.transfer(
                userSpec,
                senderAccount.getId(),
                receiverAccount.getId(),
                0,
                ResponseSpecs.requestReturnsBadRequest()
        );

        // запрашиваем актуальные счета пользователя после перевода
        CreateAccountResponse[] accounts = AccountSteps.getAccounts(userSpec);

        // находим счета пользователя в актуальном списке счетов по их ID
        CreateAccountResponse actualSenderAccount = AccountSteps.findAccountById(accounts, senderAccount.getId());
        CreateAccountResponse actualReceiverAccount = AccountSteps.findAccountById(accounts, receiverAccount.getId());

        // проверяем неуспешное списание суммы с счёта, с которого переводили и её неуспешное зачисление на счёт,
        // на который переводили
        softly.assertThat(actualSenderAccount.getBalance()).isEqualTo(initialBalance);
        softly.assertThat(actualReceiverAccount.getBalance()).isEqualTo(0.0);
    }

    public static Stream<Arguments> transferAmountsOutsideAllowedRange() {
        return Stream.of(
                Arguments.of(0.0099),
                Arguments.of(10000.01)
        );
    }

    @MethodSource("transferAmountsOutsideAllowedRange")
    @ParameterizedTest
    public void shouldPreventAuthorizedUserFromTransferringAmountOutsideAllowedRange(double transferAmount) {
        // проверяем создание админом пользователя
        CreateUserRequest user = AdminSteps.createUser();

        // проверяем авторизацию созданного пользователя и сохраняем спецификацию с его токеном
        RequestSpecification userSpec = RequestSpecs.authAsUser(user.getUsername(), user.getPassword());

        // проверяем создание счёта авторизованным пользователем и сохраняем данные созданного счёта, с которого будем
        // переводить сумму
        CreateAccountResponse senderAccount = AccountSteps.createAccount(userSpec);

        // проверяем создание счёта авторизованным пользователем и сохраняем данные созданного счёта, на который будем
        // переводить сумму
        CreateAccountResponse receiverAccount = AccountSteps.createAccount(userSpec);

        double initialBalance;

        if (transferAmount > MAX_TRANSFER_AMOUNT) {
            initialBalance = RandomData.getBalanceWithTransferReserve(transferAmount);

            double[] depositAmounts = RandomData.getDepositAmountsForTotal(initialBalance);

            AccountSteps.depositAll(userSpec, senderAccount.getId(), depositAmounts);
        } else {
            initialBalance = RandomData.getValidDepositAmount();

            // проверяем успешное пополнение счёта, с которого будем переводить переданную сумму
            AccountSteps.deposit(userSpec, senderAccount.getId(), initialBalance);
        }

        double balanceBeforeTransfer = AccountSteps
                .findAccountById(AccountSteps.getAccounts(userSpec), senderAccount.getId())
                .getBalance();

        // проверяем неуспешный перевод на переданную сумму
        AccountSteps.transfer(
                userSpec,
                senderAccount.getId(),
                receiverAccount.getId(),
                transferAmount,
                ResponseSpecs.requestReturnsBadRequest()
        );

        // запрашиваем актуальные счета пользователя после перевода
        CreateAccountResponse[] accounts = AccountSteps.getAccounts(userSpec);

        // находим счета пользователя в актуальном списке счетов по их ID
        CreateAccountResponse actualSenderAccount = AccountSteps.findAccountById(accounts, senderAccount.getId());
        CreateAccountResponse actualReceiverAccount = AccountSteps.findAccountById(accounts, receiverAccount.getId());

        // проверяем неуспешное списание суммы с счёта, с которого переводили и её неуспешное зачисление на счёт,
        // на который переводили
        softly.assertThat(actualSenderAccount.getBalance()).isEqualTo(balanceBeforeTransfer);
        softly.assertThat(actualReceiverAccount.getBalance()).isEqualTo(0.0);
    }

    @Test
    public void shouldPreventAuthorizedUserFromTransferringAmountDueToInsufficientFunds() {
        // проверяем создание админом пользователя
        CreateUserRequest user = AdminSteps.createUser();

        // проверяем авторизацию созданного пользователя и сохраняем спецификацию с его токеном
        RequestSpecification userSpec = RequestSpecs.authAsUser(user.getUsername(), user.getPassword());

        // проверяем создание счёта авторизованным пользователем и сохраняем данные созданного счёта, с которого будем
        // переводить сумму
        CreateAccountResponse senderAccount = AccountSteps.createAccount(userSpec);

        // проверяем создание счёта авторизованным пользователем и сохраняем данные созданного счёта, на который будем
        // переводить сумму
        CreateAccountResponse receiverAccount = AccountSteps.createAccount(userSpec);

        double initialBalance = RandomData.getValidDepositAmount();
        double transferAmount = RandomData.getAmountGreaterThan(initialBalance);

        // проверяем успешное пополнение счёта, с которого будем переводить переданную сумму
        AccountSteps.deposit(userSpec, senderAccount.getId(), initialBalance);

        // проверяем неуспешный перевод на переданную сумму
        AccountSteps.transfer(
                userSpec,
                senderAccount.getId(),
                receiverAccount.getId(),
                transferAmount,
                ResponseSpecs.requestReturnsBadRequest()
        );

        // запрашиваем актуальные счета пользователя после перевода
        CreateAccountResponse[] accounts = AccountSteps.getAccounts(userSpec);

        // находим счета пользователя в актуальном списке счетов по их ID
        CreateAccountResponse actualSenderAccount = AccountSteps.findAccountById(accounts, senderAccount.getId());
        CreateAccountResponse actualReceiverAccount = AccountSteps.findAccountById(accounts, receiverAccount.getId());

        // проверяем неуспешное списание суммы с счёта, с которого переводили и её неуспешное зачисление на счёт,
        // на который переводили
        softly.assertThat(actualSenderAccount.getBalance()).isEqualTo(initialBalance);
        softly.assertThat(actualReceiverAccount.getBalance()).isEqualTo(0.0);
    }
}