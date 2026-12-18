package automated_testing.practice_21_homework_DatabaseTesting;

import automated_testing.practice_8_2_homework_ApiTestsSenior.BaseSeniorTest;
import automated_testing_api_senior.dao.AccountDao;
import automated_testing_api_senior.dao.comparison.DaoAndModelAssertions;
import automated_testing_api_senior.database.DBRequest;
import automated_testing_api_senior.generators.RandomModelGenerator;
import automated_testing_api_senior.models.CreateAccountResponse;
import automated_testing_api_senior.models.CreateUserRequest;
import automated_testing_api_senior.models.CreateUserResponse;
import automated_testing_api_senior.models.LoginUserRequest;
import automated_testing_api_senior.requests.skelethon.Endpoint;
import automated_testing_api_senior.requests.skelethon.requesters.CrudRequester;
import automated_testing_api_senior.requests.skelethon.requesters.ValidatedCrudRequester;
import automated_testing_api_senior.requests.steps.AccountSteps;
import automated_testing_api_senior.requests.steps.DataBaseSteps;
import automated_testing_api_senior.specs.RequestSpecs;
import automated_testing_api_senior.specs.ResponseSpecs;
import common.annotations.APIVersion;
import common.extensions.BackendVersion;
import common.storage.AccountSessionStorage;
import common.storage.SessionStorage;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.AfterEach;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@APIVersion({BackendVersion.DATABASE, BackendVersion.DATABASE_FIX})
abstract class DatabaseTestBase extends BaseSeniorTest {
    private final List<CreatedUser> created = new ArrayList<>();

    private record CreatedUser(long id, String username) {
    }

    record Customer(long id, int number, RequestSpecification spec) {
        CreateAccountResponse createAccount() {
            var account = AccountSteps.createAccount(spec);
            AccountSessionStorage.addAccount(number, account);
            return account;
        }
    }

    protected CreateUserResponse createUser(CreateUserRequest request) {
        CreateUserResponse response = new ValidatedCrudRequester<CreateUserResponse>(
                RequestSpecs.adminSpec().noFilters(), Endpoint.ADMIN_USER, ResponseSpecs.entityWasCreated()
        )
                .post(request);
        created.add(new CreatedUser(response.getId(), request.getUsername()));
        SessionStorage.addUsers(List.of(request));
        return response;
    }

    protected Customer customer() {
        CreateUserRequest request = RandomModelGenerator.generate(CreateUserRequest.class);
        long id = createUser(request).getId();
        var login = LoginUserRequest.builder()
                .username(request.getUsername())
                .password(request.getPassword())
                .build();
        var token = new CrudRequester(
                RequestSpecs.unAuthSpec().noFilters(), Endpoint.LOGIN, ResponseSpecs.requestReturnsOK()
        )
                .post(login)
                .extract()
                .header(RequestSpecs.AUTHORIZATION_HEADER);
        return new Customer(
                id,
                created.size(),
                RequestSpecs.unAuthSpec().noFilters().header(RequestSpecs.AUTHORIZATION_HEADER, token)
        );
    }

    protected BigDecimal checkAccount(Customer owner, CreateAccountResponse original, BigDecimal expected) {
        var accounts = AccountSteps.getAccounts(owner.spec());
        softly.assertThat(accounts).hasSize(AccountSessionStorage.getAccounts(owner.number()).size());
        var actual = AccountSteps.findAccountById(accounts, original.getId());
        softly.assertThat(actual.getAccountNumber()).isEqualTo(original.getAccountNumber());
        softly.assertThat(BigDecimal.valueOf(actual.getBalance()))
                .as("GET, счёт %d", original.getId())
                .isEqualByComparingTo(expected);

        AccountDao row = DataBaseSteps.getAccountById(original.getId());
        softly.assertThat(row.getCustomerId()).isEqualTo(owner.id());
        softly.assertThat(row.getBalance()).as("БД, счёт %d", original.getId()).isEqualByComparingTo(expected);
        DaoAndModelAssertions.assertThat(actual, row).match();
        return row.getBalance();
    }

    @AfterEach
    void removeCustomers() {
        // Внешние ключи PostgreSQL каскадно удаляют счета и операции этого пользователя.
        AssertionError failures = new AssertionError("Не удалось очистить данные теста");
        for (CreatedUser user : created) {
            try (var connection = DBRequest.connect();
                 var statement = connection.prepareStatement(
                         "DELETE FROM customers WHERE id = ? AND username = ? AND role = 'USER'")
            ) {
                statement.setLong(1, user.id());
                statement.setString(2, user.username());
                assertThat(statement.executeUpdate()).as("Очистка пользователя %d", user.id()).isOne();
            } catch (SQLException | AssertionError | RuntimeException error) {
                failures.addSuppressed(error);
            }
        }
        if (failures.getSuppressed().length > 0) {
            throw failures;
        }
    }
}
