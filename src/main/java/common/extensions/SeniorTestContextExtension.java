package common.extensions;

import automated_testing_api_senior.specs.RequestSpecs;
import common.storage.AccountSessionStorage;
import common.storage.SessionStorage;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * Освобождает контекст текущего потока на границах каждого Senior-теста.
 * Удаление сущностей из тестируемой системы выполняется отдельно.
 */
public class SeniorTestContextExtension implements BeforeEachCallback, AfterEachCallback {
    @Override
    public void beforeEach(ExtensionContext context) {
        clearContext();
    }

    @Override
    public void afterEach(ExtensionContext context) {
        clearContext();
    }

    private static void clearContext() {
        AccountSessionStorage.clear();
        SessionStorage.clear();
        RequestSpecs.clearAuthCache();
    }
}
