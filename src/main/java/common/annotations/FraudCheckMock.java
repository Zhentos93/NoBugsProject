package common.annotations;

import common.extensions.FraudCheckWireMockExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Запускает WireMock для проверки перевода. Порт должен совпадать с адресом антифрода на стенде.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
@ExtendWith(FraudCheckWireMockExtension.class)
public @interface FraudCheckMock {
    String DEFAULT_ENDPOINT = "/fraud-check";

    int port() default 8089;

    String endpoint() default DEFAULT_ENDPOINT;

    String status() default "SUCCESS";

    String decision() default "APPROVED";

    double riskScore() default 0.2;

    String reason() default "Low risk transaction";

    boolean requiresManualReview() default false;

    boolean additionalVerificationRequired() default false;
}
