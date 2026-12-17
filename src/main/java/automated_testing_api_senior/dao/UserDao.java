package automated_testing_api_senior.dao;

import lombok.*;

@Data
@EqualsAndHashCode(callSuper = false)
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserDao extends BaseDao {
    private Long id;
    private String username;
    private String role;
    private String name;
}
