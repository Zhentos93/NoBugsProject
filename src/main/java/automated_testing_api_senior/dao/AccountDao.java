package automated_testing_api_senior.dao;

import lombok.*;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = false)
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AccountDao extends BaseDao {
    private Long id;
    private String accountNumber;
    private BigDecimal balance;
    private Long customerId;
}
