package automated_testing_ui_senior.pages;

import com.codeborne.selenide.CollectionCondition;
import com.codeborne.selenide.Condition;
import com.codeborne.selenide.Selectors;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.SelenideElement;
import com.codeborne.selenide.ex.ListSizeMismatch;

import java.time.Duration;
import java.util.regex.Pattern;

import static com.codeborne.selenide.Selenide.$;

public class DepositPage extends BasePage<DepositPage> {
    private static final Duration ACCOUNT_OPTIONS_TIMEOUT = Duration.ofSeconds(10);

    private final SelenideElement pageTitle = $(Selectors.byText("💰 Deposit Money"));
    private final SelenideElement accountSelector = $(Selectors.byClassName("account-selector"));
    private final SelenideElement amountInput = $(
            Selectors.byAttribute("placeholder", "Enter amount")
    );
    private final SelenideElement depositButton = $(Selectors.byText("💵 Deposit"));

    @Override
    public String url() {
        return "/deposit";
    }

    public DepositPage checkPageIsOpened() {
        pageTitle.shouldBe(Condition.visible);
        try {
            waitForAccounts();
        } catch (ListSizeMismatch missingAccounts) {
            Selenide.refresh();
            pageTitle.shouldBe(Condition.visible);
            waitForAccounts();
        }
        amountInput.shouldBe(Condition.visible);
        depositButton.shouldBe(Condition.visible);
        return this;
    }

    private void waitForAccounts() {
        accountSelector.shouldBe(Condition.visible);
        accountSelector
                .findAll("option:not([value=''])")
                .shouldHave(CollectionCondition.sizeGreaterThan(0), ACCOUNT_OPTIONS_TIMEOUT);
    }

    public DepositPage selectAccount(String accountNumber) {
        SelenideElement accountOption = accountSelector
                .findAll("option")
                .findBy(Condition.matchText("^\\s*" + Pattern.quote(accountNumber) + "(?:\\s|$)"))
                .shouldBe(Condition.exist, ACCOUNT_OPTIONS_TIMEOUT);
        accountSelector.selectOptionByValue(accountOption.getValue());
        return this;
    }

    public DepositPage checkSelectedAccount(String accountNumber) {
        accountSelector.getSelectedOption().shouldHave(Condition.text(accountNumber));
        return this;
    }

    public DepositPage enterAmount(String amount) {
        amountInput.setValue(amount);
        return this;
    }

    public DepositPage checkEnteredAmount(String amount) {
        amountInput.shouldHave(Condition.value(amount));
        return this;
    }

    public DepositPage submitDeposit() {
        depositButton.click();
        return this;
    }
}
