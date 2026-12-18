package automated_testing_api_senior.providers;

import automated_testing_api_senior.models.enums.TransferOutcome;
import common.extensions.FraudCheckWireMockExtension.Decision;
import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.ArgumentsProvider;
import org.junit.jupiter.params.support.ParameterDeclarations;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

@NullMarked
public final class FraudDecisions implements ArgumentsProvider {
    @Override
    public Stream<Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
        return Stream.of(
                decision("APPROVED", false, false, TransferOutcome.APPROVED),
                decision("BLOCKED", false, false, TransferOutcome.BLOCKED),
                decision("REVIEW_REQUIRED", false, false, TransferOutcome.MANUAL_REVIEW_REQUIRED),
                decision("APPROVED", true, false, TransferOutcome.MANUAL_REVIEW_REQUIRED),
                decision("VERIFICATION_REQUIRED", false, false, TransferOutcome.VERIFICATION_REQUIRED),
                decision("APPROVED", false, true, TransferOutcome.VERIFICATION_REQUIRED),
                decision("REVIEW_REQUIRED", true, false, TransferOutcome.MANUAL_REVIEW_REQUIRED),
                decision("VERIFICATION_REQUIRED", false, true, TransferOutcome.VERIFICATION_REQUIRED)
        );
    }

    private static Arguments decision(String decision, boolean review, boolean verification, TransferOutcome expected) {
        String name = "%s, manualReview=%s, verification=%s".formatted(decision, review, verification);
        var reply = new Decision("SUCCESS", decision, "APPROVED".equals(decision) ? 0.2 : 0.8,
                "Risk assessment: " + decision, review, verification);
        return arguments(named(name, reply), expected);
    }
}
