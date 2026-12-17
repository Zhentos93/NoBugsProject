package automated_testing_api_senior.database;

import automated_testing_api_senior.requests.steps.DataBaseSteps.Column;

public record Condition(Column column, Object value, Operator operator) {
    public enum Operator {
        EQUAL("="),
        NOT_EQUAL("<>"),
        LIKE("LIKE");

        private final String sql;

        Operator(String sql) {
            this.sql = sql;
        }
    }

    public static Condition equalTo(Column column, Object value) {
        return new Condition(column, value, Operator.EQUAL);
    }

    String sql() {
        return column.sql() + " " + operator.sql + " ?";
    }
}
