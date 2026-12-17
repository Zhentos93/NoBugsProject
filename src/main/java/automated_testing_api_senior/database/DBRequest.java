package automated_testing_api_senior.database;

import automated_testing_api_senior.configs.Config;
import automated_testing_api_senior.dao.BaseDao;
import automated_testing_api_senior.requests.steps.DataBaseSteps.Table;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class DBRequest {
    public enum RequestType {
        SELECT
    }

    private final List<Condition> conditions = new ArrayList<>();
    private Table table;
    private RequestType type;

    private DBRequest() {
    }

    public static DBRequest builder() {
        return new DBRequest();
    }

    public DBRequest requestType(RequestType type) {
        this.type = type;
        return this;
    }

    public DBRequest table(Table table) {
        this.table = table;
        return this;
    }

    public DBRequest where(Condition condition) {
        conditions.add(condition);
        return this;
    }

    public <T extends BaseDao> T extractAs(Class<T> target) {
        return optionalAs(target).orElseThrow(() -> new AssertionError("Нет записи в " + table));
    }

    public <T extends BaseDao> Optional<T> optionalAs(Class<T> target) {
        List<T> rows = listAs(target);
        if (rows.size() > 1) {
            throw new AssertionError("В " + table + " ожидалась одна запись, найдено " + rows.size());
        }
        return rows.stream().findFirst();
    }

    public <T extends BaseDao> List<T> listAs(Class<T> target) {
        if (type != RequestType.SELECT || table == null || table.daoType() != target) {
            throw new IllegalArgumentException("Проверьте тип запроса, таблицу и DAO");
        }
        String sql = "SELECT " + table.columns() + " FROM " + table.sql();
        if (!conditions.isEmpty()) {
            sql += conditions.stream()
                    .map(Condition::sql)
                    .collect(Collectors.joining(" AND ", " WHERE ", ""));
        }
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < conditions.size(); i++) {
                statement.setObject(i + 1, conditions.get(i).value());
            }
            List<T> result = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    result.add(target.cast(table.map(rows)));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("Ошибка чтения " + table + ", SQLState " + e.getSQLState(), e);
        }
    }

    public static Connection connect() throws SQLException {
        return DriverManager.getConnection(
                Config.getProperty("db.url"),
                Config.getProperty("db.username"), Config.getProperty("db.password")
        );
    }
}
