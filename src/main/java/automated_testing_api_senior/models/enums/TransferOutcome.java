package automated_testing_api_senior.models.enums;

import lombok.Getter;

@Getter
public enum TransferOutcome {
    APPROVED("Transfer approved and processed immediately"),
    BLOCKED("Transfer blocked due to fraud detection"),
    MANUAL_REVIEW_REQUIRED("Transfer requires manual review"),
    VERIFICATION_REQUIRED("Additional verification required");

    private final String message;

    TransferOutcome(String message) {
        this.message = message;
    }
}
