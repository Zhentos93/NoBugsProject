package automated_testing_api_senior.requests.steps;

import automated_testing_api_senior.dao.AccountDao;
import automated_testing_api_senior.dao.BaseDao;
import automated_testing_api_senior.dao.UserDao;
import automated_testing_api_senior.database.Condition;
import automated_testing_api_senior.database.DBRequest;
import common.helpers.StepLogger;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static automated_testing_api_senior.requests.steps.DataBaseSteps.Column.*;

public final class DataBaseSteps {
    private DataBaseSteps() {
    }

    public enum Column {
        ID("id"),
        USERNAME("username"),
        ROLE("role"),
        NAME("name"),
        ACCOUNT_NUMBER("account_number"),
        CUSTOMER_ID("customer_id"),
        BALANCE("balance");

        private final String sql;

        Column(String sql) {
            this.sql = sql;
        }

        public String sql() {
            return sql;
        }
    }

    public enum Table {
        CUSTOMERS("customers", UserDao.class, ID, USERNAME, ROLE, NAME),
        ACCOUNTS("accounts", AccountDao.class, ID, ACCOUNT_NUMBER, CUSTOMER_ID, BALANCE);

        private final String sql;
        private final Class<? extends BaseDao> daoType;
        private final String columns;

        Table(String sql, Class<? extends BaseDao> daoType, Column... columns) {
            this.sql = sql;
            this.daoType = daoType;
            this.columns = Arrays.stream(columns).map(Column::sql).collect(Collectors.joining(", "));
        }

        public String sql() {
            return sql;
        }

        public Class<? extends BaseDao> daoType() {
            return daoType;
        }

        public String columns() {
            return columns;
        }

        public BaseDao map(ResultSet row) throws SQLException {
            return switch (this) {
                case CUSTOMERS -> UserDao.builder()
                        .id(row.getLong(ID.sql()))
                        .username(row.getString(USERNAME.sql()))
                        .name(row.getString(NAME.sql()))
                        .role(row.getString(ROLE.sql()))
                        .build();
                case ACCOUNTS -> AccountDao.builder()
                        .id(row.getLong(ID.sql()))
                        .accountNumber(row.getString(ACCOUNT_NUMBER.sql()))
                        .customerId(row.getLong(CUSTOMER_ID.sql()))
                        .balance(row.getBigDecimal(BALANCE.sql()))
                        .build();
            };
        }
    }

    private static DBRequest select(Table table, Column column, Object value) {
        return DBRequest.builder()
                .requestType(DBRequest.RequestType.SELECT)
                .table(table)
                .where(Condition.equalTo(column, value));
    }

    public static UserDao getUserByUsername(String username) {
        return StepLogger.log(
                "Прочитать пользователя по логину",
                () -> select(Table.CUSTOMERS, USERNAME, username).extractAs(UserDao.class)
        );
    }

    public static Optional<UserDao> findUser(String username) {
        return select(Table.CUSTOMERS, USERNAME, username).optionalAs(UserDao.class);
    }

    public static UserDao getUserById(long id) {
        return select(Table.CUSTOMERS, ID, id).extractAs(UserDao.class);
    }

    public static List<UserDao> getUsersByRole(String role) {
        return select(Table.CUSTOMERS, ROLE, role).listAs(UserDao.class);
    }

    public static AccountDao getAccountById(long id) {
        return StepLogger.log(
                "Прочитать счёт " + id,
                () -> select(Table.ACCOUNTS, ID, id).extractAs(AccountDao.class)
        );
    }

    public static Optional<AccountDao> findAccount(long id) {
        return select(Table.ACCOUNTS, ID, id).optionalAs(AccountDao.class);
    }

    public static AccountDao getAccountByAccountNumber(String number) {
        return select(Table.ACCOUNTS, ACCOUNT_NUMBER, number).extractAs(AccountDao.class);
    }

    public static List<AccountDao> getAccountsByCustomerId(long id) {
        return select(Table.ACCOUNTS, CUSTOMER_ID, id).listAs(AccountDao.class);
    }
}
