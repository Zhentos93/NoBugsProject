package common.extensions;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.*;

class BackendVersionTest {
    private static final URI LOCAL = URI.create("http://localhost:4111");
    private static final String DB = "nobugsme/nbank:with_database_with_fix|0.0.0.0:4111->4111/tcp, "
            + "[::]:4111->4111/tcp";
    private static final String OLD = "nobugsme/nbank:with_deletion|127.0.0.1:14111->4111/tcp";

    @Test
    void selectsPublishedPortEvenWithStaleEnvironment() {
        String running = OLD + "\n" + DB;
        assertEquals("with_database_with_fix", BackendVersion.resolve(
                LOCAL, "auto", "with_deletion", () -> running)
        );
        assertEquals(
                "with_deletion",
                BackendVersion.resolve(URI.create("http://127.0.0.1:14111"), null, null, () -> running)
        );
    }

    @Test
    void detectsFraudBackendByPublishedPort() {
        String tag = "with_fraud_check_with_transfer_fix";
        String running = DB.replace("with_database_with_fix", tag);
        assertEquals(tag, BackendVersion.resolve(LOCAL, "auto", null, () -> running));
    }

    @Test
    void refusesMissingAmbiguousOrUnsupportedBackend() {
        for (String output : new String[]{
                "",
                OLD,
                DB + "\n" + DB,
                DB.replace("0.0.0.0", "10.0.0.1").split(",")[0],
                DB.replace("nbank:", "nbank-ui:"),
                DB.replace("with_database_with_fix", "latest")
        }) {
            assertThrows(
                    IllegalStateException.class,
                    () -> BackendVersion.resolve(LOCAL, "auto", "with_deletion", () -> output)
            );
        }
    }

    @Test
    void remoteAgentDoesNotQueryLocalDocker() {
        URI remote = URI.create("http://backend:4111");
        assertEquals("with_database", BackendVersion.resolve(
                remote, "auto", "with_database", Assertions::fail)
        );
        assertEquals("with_deletion", BackendVersion.resolve(
                LOCAL, "provided", "with_deletion", Assertions::fail)
        );
        assertThrows(IllegalStateException.class, () -> BackendVersion.resolve(
                remote, "auto", null, Assertions::fail)
        );
        assertThrows(
                IllegalStateException.class,
                () -> BackendVersion.resolve(LOCAL, "provided", "latest", Assertions::fail)
        );
    }
}
