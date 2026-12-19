package automated_testing_api_senior.dao.comparison;

import lombok.Getter;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;

public class DaoComparisonConfigLoader {

    private final Map<String, DaoComparisonRule> rules = new HashMap<>();

    public DaoComparisonConfigLoader(String configFile) {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(configFile)) {
            if (input == null) {
                throw new IllegalArgumentException("Config file not found: " + configFile);
            }
            Properties props = new Properties();
            props.load(input);
            for (String key : props.stringPropertyNames()) {
                String[] target = props.getProperty(key).split(":", -1);
                if (target.length != 2 || target[0].isBlank() || target[1].isBlank()) {
                    throw new IllegalArgumentException("Некорректное правило " + key);
                }

                String daoClassName = target[0].trim();
                List<String> fields = Arrays.asList(target[1].split(",", -1));

                rules.put(key.trim(), new DaoComparisonRule(daoClassName, fields));
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to load DAO comparison config", e);
        }
    }

    public DaoComparisonRule getRuleFor(Class<?> apiResponseClass) {
        return rules.get(apiResponseClass.getSimpleName());
    }

    public static class DaoComparisonRule {
        @Getter
        private final String daoClassSimpleName;
        private final Map<String, String> fieldMappings;

        public DaoComparisonRule(String daoClassSimpleName, List<String> fieldPairs) {
            this.daoClassSimpleName = daoClassSimpleName;
            this.fieldMappings = new HashMap<>();

            for (String pair : fieldPairs) {
                String[] parts = pair.split("=", -1);
                String source = parts[0].trim();
                String target = parts[parts.length - 1].trim();
                if (parts.length > 2 || source.isBlank() || target.isBlank()
                        || fieldMappings.putIfAbsent(source, target) != null) {
                    throw new IllegalArgumentException("Некорректное сопоставление полей: " + pair);
                }
            }
        }

        public Map<String, String> getFieldMappings() {
            return Map.copyOf(fieldMappings);
        }
    }
}
