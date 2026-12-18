package automated_testing_api_senior.providers;

import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.http.Fault;
import common.extensions.FraudCheckWireMockExtension.Decision;
import common.extensions.FraudCheckWireMockExtension.Reply;
import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.ArgumentsProvider;
import org.junit.jupiter.params.support.ParameterDeclarations;

import java.util.stream.Stream;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

@NullMarked
public final class FraudFailures implements ArgumentsProvider {
    // Время ответа превышает тайм-аут чтения NBank из docker-compose.fraud.yml.
    private static final int DELAY_MS = 6500;
    private static final String UNAVAILABLE = "Fraud detection service is currently unavailable";

    public record Failure(Reply stub, String reasonPrefix) implements Reply {
        @Override
        public ResponseDefinitionBuilder response() {
            return stub.response();
        }
    }

    @Override
    public Stream<Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
        return Stream.of(
                failure("Тайм-аут чтения", () -> approval().withFixedDelay(DELAY_MS), UNAVAILABLE),
                failure("Обрыв соединения", () -> aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER), UNAVAILABLE),
                failure("HTTP 201", () -> approval().withStatus(201),
                        "External fraud service returned unexpected response"),
                httpError(400),
                httpError(500),
                httpError(503)
        );
    }

    private static ResponseDefinitionBuilder approval() {
        return new Decision("SUCCESS", "APPROVED", 0.2, "Low risk transaction", false, false).response();
    }

    private static Arguments httpError(int status) {
        return failure("HTTP " + status, () -> aResponse().withStatus(status),
                "Unexpected error during fraud check: " + status);
    }

    private static Arguments failure(String name, Reply reply, String reason) {
        return arguments(named(name, new Failure(reply, reason)));
    }
}
