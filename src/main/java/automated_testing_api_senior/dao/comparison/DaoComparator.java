package automated_testing_api_senior.dao.comparison;

import automated_testing_api_senior.dao.BaseDao;
import automated_testing_api_senior.models.BaseDto;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Set;

public class DaoComparator {
    private static final Set<String> FIELDS = Set.of("id", "username", "name", "role", "accountNumber", "balance");
    private final DaoComparisonConfigLoader configLoader = new DaoComparisonConfigLoader(
            "dao-comparison.properties"
    );

    public void compare(BaseDto dto, BaseDao dao) {
        var rule = configLoader.getRuleFor(dto.getClass());
        if (rule == null || !dao.getClass()
                .getSimpleName()
                .equals(rule.getDaoClassSimpleName()) || rule.getFieldMappings()
                .isEmpty()) {
            throw new IllegalArgumentException(
                    "Нет подходящего правила для " + dto.getClass() + " и " + dao.getClass());
        }
        rule.getFieldMappings().forEach((source, target) -> {
                    Object expected = read(dto, source);
                    Object actual = read(dao, target);
                    boolean equal = actual instanceof BigDecimal amount && expected instanceof Number
                            ? amount.compareTo(new BigDecimal(expected.toString())) == 0
                            : Objects.equals(expected, actual);
                    if (!equal) {
                        throw new AssertionError("%s.%s = %s, %s.%s = %s".formatted(
                                dto.getClass().getSimpleName(), source, expected,
                                dao.getClass().getSimpleName(), target, actual
                        ));
                    }
                });
    }

    private Object read(Object model, String name) {
        if (!FIELDS.contains(name)) {
            throw new IllegalArgumentException("Недопустимое поле сравнения: " + name);
        }
        try {
            var field = model.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(model);
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Проверьте поле " + name + " в " + model.getClass(), e);
        }
    }
}
