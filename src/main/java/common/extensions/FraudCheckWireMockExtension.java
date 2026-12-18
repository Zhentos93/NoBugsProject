package common.extensions;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.common.Json;
import common.annotations.FraudCheckMock;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.ParameterInfo;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

public class FraudCheckWireMockExtension implements BeforeEachCallback, AfterEachCallback {
    private static final ExtensionContext.Namespace MOCK =
            ExtensionContext.Namespace.create(FraudCheckWireMockExtension.class);

    public interface Reply {
        ResponseDefinitionBuilder response();
    }

    /**
     * Ответ внешнего антифрода. Поля отличаются от ответа NBank на запрос перевода.
     */
    public record Decision(
            String status,
            String decision,
            double riskScore,
            String reason,
            boolean requiresManualReview, boolean additionalVerificationRequired
    ) implements Reply {
        @Override
        public ResponseDefinitionBuilder response() {
            return okJson(Json.write(this));
        }
    }

    @Override
    public void beforeEach(ExtensionContext context) {
        FraudCheckMock config = context.getRequiredTestMethod().getAnnotation(FraudCheckMock.class);
        if (config == null) {
            config = context.getRequiredTestClass().getAnnotation(FraudCheckMock.class);
        }
        if (config == null) {
            return;
        }

        WireMockServer server = new WireMockServer(options().port(config.port()));
        context.getStore(MOCK).put(WireMockServer.class, server);
        server.start();
        configureFor("127.0.0.1", server.port());
        server.stubFor(post(urlPathEqualTo(config.endpoint())).willReturn(responseFor(context, config)));
    }

    private ResponseDefinitionBuilder responseFor(ExtensionContext context, FraudCheckMock config) {
        // Параметризованный сценарий передаёт собственный ответ или сетевой сбой.
        ParameterInfo parameters = ParameterInfo.get(context);
        if (parameters != null) {
            for (Object argument : parameters.getArguments().toList()) {
                if (argument instanceof Reply reply) {
                    return reply.response();
                }
            }
        }
        return new Decision(
                config.status(),
                config.decision(),
                config.riskScore(),
                config.reason(),
                config.requiresManualReview(),
                config.additionalVerificationRequired()
        )
                .response();
    }

    @Override
    public void afterEach(ExtensionContext context) {
        WireMockServer server = context.getStore(MOCK).get(WireMockServer.class, WireMockServer.class);
        if (server != null) {
            server.stop();
        }
    }
}
