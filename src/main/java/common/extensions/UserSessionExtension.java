package common.extensions;

import automated_testing_api_senior.generators.RandomModelGenerator;
import automated_testing_api_senior.models.CreateUserRequest;
import automated_testing_api_senior.requests.steps.AdminSteps;
import automated_testing_ui_senior.pages.BasePage;
import common.annotations.UserSession;
import common.storage.SessionStorage;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.function.Executable;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;

public class UserSessionExtension implements BeforeEachCallback, AfterEachCallback {
    private static final ExtensionContext.Namespace SESSION =
            ExtensionContext.Namespace.create(UserSessionExtension.class);

    private static class Cleanup {
        private final List<Executable> actions = new ArrayList<>();
    }

    @Override
    public void beforeEach(ExtensionContext context) {
        UserSession session = context.getRequiredTestMethod().getAnnotation(UserSession.class);
        if (session == null) {
            return;
        }
        if (session.value() < 1 || session.uiAuth() && (session.auth() < 1 || session.auth() > session.value())) {
            throw new IllegalArgumentException("Проверьте количество пользователей и номер пользователя для входа");
        }

        SessionStorage.clear();
        var cleanup = new Cleanup();
        context.getStore(SESSION).put(Cleanup.class, cleanup);
        for (int number = 1; number <= session.value(); number++) {
            var user = RandomModelGenerator.generate(CreateUserRequest.class);
            long id = AdminSteps.createUser(user).getId();
            // Удаление владельца на стенде также удаляет его счета и операции.
            cleanup.actions.add(() -> AdminSteps.deleteUser(id));
            SessionStorage.addUsers(List.of(user));
        }

        if (session.uiAuth()) {
            BasePage.authAsUser(SessionStorage.getUser(session.auth()));
        }
    }

    @Override
    public void afterEach(ExtensionContext context) {
        var cleanup = context.getStore(SESSION).get(Cleanup.class, Cleanup.class);
        if (cleanup != null) {
            assertAll("Очистка пользователей сессии", cleanup.actions);
        }
    }
}
