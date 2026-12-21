package automated_testing_api_senior.requests.steps;

import automated_testing_api_senior.models.*;
import automated_testing_api_senior.requests.skelethon.Endpoint;
import automated_testing_api_senior.requests.skelethon.requesters.CrudRequester;
import automated_testing_api_senior.requests.skelethon.requesters.ValidatedCrudRequester;
import automated_testing_api_senior.specs.ResponseSpecs;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;

public class AccountSteps {
    public AccountSteps() {
    }

    public static CreateAccountResponse createAccount(RequestSpecification userSpec) {
        return new ValidatedCrudRequester<CreateAccountResponse>(
                userSpec,
                Endpoint.ACCOUNTS,
                ResponseSpecs.entityWasCreated()
        )
                .post();
    }

    public static void deposit(RequestSpecification userSpec, long accountId, double amount) {
        DepositRequest depositRequest = DepositRequest.builder()
                .id(accountId)
                .balance(amount)
                .build();

        new CrudRequester(
                userSpec,
                Endpoint.DEPOSIT,
                ResponseSpecs.requestReturnsOK()
        )
                .post(depositRequest);
    }

    public static void deposit(RequestSpecification userSpec, DepositAmountRequest request) {
        new CrudRequester(userSpec, Endpoint.DEPOSIT, ResponseSpecs.requestReturnsOK())
                .post(request);
    }

    public static void depositAll(RequestSpecification userSpec, long accountId, double[] depositAmounts) {
        for (double depositAmount : depositAmounts) {
            deposit(userSpec, accountId, depositAmount);
        }
    }

    public static void transfer(
            RequestSpecification userSpec,
            long senderAccountId,
            long receiverAccountId,
            double amount,
            ResponseSpecification responseSpecification) {
        TransferRequest transferRequest = TransferRequest.builder()
                .senderAccountId(senderAccountId)
                .receiverAccountId(receiverAccountId)
                .amount(amount)
                .build();

        new CrudRequester(
                userSpec,
                Endpoint.TRANSFER,
                responseSpecification
        )
                .post(transferRequest);
    }

    public static TransferResponse transferWithFraudCheck(RequestSpecification userSpec, TransferRequest request) {
        return new ValidatedCrudRequester<TransferResponse>(
                userSpec,
                Endpoint.TRANSFER_WITH_FRAUD_CHECK,
                ResponseSpecs.requestReturnsOK()
        )
                .post(request);
    }

    public static CreateAccountResponse[] getAccounts(RequestSpecification userSpec) {
        return new CrudRequester(
                userSpec,
                Endpoint.CUSTOMER_ACCOUNTS,
                ResponseSpecs.requestReturnsOK()
        )
                .get()
                .extract()
                .as(CreateAccountResponse[].class);
    }

    public static UserProfileResponse getProfile(RequestSpecification userSpec) {
        return new CrudRequester(
                userSpec,
                Endpoint.CUSTOMER_PROFILE,
                ResponseSpecs.requestReturnsOK()
        )
                .get()
                .extract()
                .as(UserProfileResponse.class);
    }

    public static CreateAccountResponse findAccountById(CreateAccountResponse[] accounts, long accountId) {
        for (CreateAccountResponse account : accounts) {
            if (account.getId() == accountId) {
                return account;
            }
        }

        throw new AssertionError("Account was not found: " + accountId);
    }
}
