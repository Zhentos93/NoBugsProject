package automated_testing_api_senior.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@EqualsAndHashCode(callSuper = false)
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TransferResponse extends BaseModel {
    private String status;
    private String message;
    private Long transactionId;
    private Long senderAccountId;
    private Long receiverAccountId;
    private double amount;
    private double fraudRiskScore;
    private String fraudReason;
    private Boolean requiresVerification;
    private Boolean requiresManualReview;
}
