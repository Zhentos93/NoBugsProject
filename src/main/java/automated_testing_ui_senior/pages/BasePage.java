package automated_testing_ui_senior.pages;

import automated_testing_api_senior.models.CreateUserRequest;
import automated_testing_api_senior.specs.RequestSpecs;
import com.codeborne.selenide.Selectors;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.SelenideElement;
import org.openqa.selenium.Alert;

import java.time.Duration;

import static com.codeborne.selenide.Selenide.*;
import static org.assertj.core.api.Assertions.assertThat;

public abstract class BasePage<T extends BasePage> {
    protected static final Duration ALERT_TIMEOUT = Duration.ofSeconds(10);

    protected SelenideElement usernameInput = $(
            Selectors.byAttribute("placeholder", "Username")
    );
    protected SelenideElement passwordInput = $(
            Selectors.byAttribute("placeholder", "Password")
    );

    public abstract String url();

    public T open() {
        return Selenide.open(url(), (Class<T>) this.getClass());
    }

    public <T extends BasePage> T getPage(Class<T> pageClass) {
        return Selenide.page(pageClass);
    }

    public T checkAlertMessageAndAccept(String bankAlert) {
        Alert alert = switchTo().alert(ALERT_TIMEOUT);
        assertThat(alert.getText()).contains(bankAlert);
        alert.accept();
        return (T) this;
    }

    public String readAlertTextAndAccept() {
        Alert alert = switchTo().alert(ALERT_TIMEOUT);
        String alertText = alert.getText();
        alert.accept();
        return alertText;
    }

    public static void authAsUser(String username, String password) {
        Selenide.open("/");
        String userAuthHeader = RequestSpecs.getUserAuthHeader(username, password);
        executeJavaScript("localStorage.setItem('authToken', arguments[0]);", userAuthHeader);
    }

    public static void authAsUser(CreateUserRequest createUserRequest) {
        authAsUser(createUserRequest.getUsername(), createUserRequest.getPassword());
    }
}