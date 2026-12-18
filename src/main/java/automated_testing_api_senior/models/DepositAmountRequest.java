package automated_testing_api_senior.models;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Формат пополнения счёта в версии NBank с антифродом.
 */
@Getter
@AllArgsConstructor
public class DepositAmountRequest extends BaseModel {
    private final long accountId;
    private final double amount;
}
