package common.extensions;

import automated_testing_api_senior.configs.Config;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public final class BackendVersion {
    public static final String DELETION = "with_deletion";
    public static final String DATABASE = "with_database";
    public static final String DATABASE_FIX = "with_database_with_fix";
    public static final String FRAUD = "with_fraud_check_with_transfer_fix";

    private static final String IMAGE = "nobugsme/nbank:";
    private static final Set<String> SUPPORTED = Set.of(DELETION, DATABASE, DATABASE_FIX, FRAUD);
    private static final Set<String> LOCAL = Set.of("localhost", "127.0.0.1", "[::1]");

    private BackendVersion() {
    }

    static String detect() {
        return resolve(
                URI.create(Config.getProperty(Config.API_BASE_URL)), Config.getProperty("backend.version.source"),
                Config.getProperty("backend.version"), BackendVersion::runningContainers
        );
    }

    static String resolve(URI apiBaseUrl, String source, String configured, Supplier<String> containers) {
        if (apiBaseUrl.getHost() == null) {
            throw new IllegalArgumentException("Для apiBaseUrl нужен полный URL стенда NBank");
        }
        boolean local = LOCAL.contains(apiBaseUrl.getHost().toLowerCase(Locale.ROOT));
        if (source == null || "auto".equals(source)) {
            source = local ? "docker" : "provided";
        }
        String version = switch (source) {
            case "docker" -> {
                if (!local) {
                    throw new IllegalArgumentException(
                            "Для удалённого apiBaseUrl передайте тег стенда через BACKEND_VERSION"
                    );
                }
                yield fromDocker(apiBaseUrl, containers.get());
            }
            case "provided" -> {
                if (configured == null || configured.isBlank()) {
                    throw new IllegalStateException(
                            "Передайте фактический тег стенда через BACKEND_VERSION или -Dbackend.version");
                }
                yield configured;
            }
            default ->
                    throw new IllegalArgumentException("backend.version.source должен быть auto, docker или provided");
        };
        if (!SUPPORTED.contains(version)) {
            throw new IllegalStateException("Неподдерживаемый тег NBank: " + version + ". Поддерживаются " + SUPPORTED);
        }
        return version;
    }

    private static String fromDocker(URI apiBaseUrl, String output) {
        int port = apiBaseUrl
                .getPort() == -1 ? ("https".equalsIgnoreCase(apiBaseUrl.getScheme()) ? 443 : 80) : apiBaseUrl
                .getPort();
        String binding = ":" + port + "->4111/tcp";
        var images = output.lines()
                .map(line -> line.split("[|]", 2))
                .filter(parts -> parts.length == 2 && Arrays.stream(parts[1].split(", "))
                        .anyMatch(mapping -> mapping.endsWith(binding)
                                && matchesHost(apiBaseUrl.getHost(), mapping)
                        )
                )
                .map(parts -> parts[0])
                .toList();
        if (images.size() != 1 || !images.getFirst().startsWith(IMAGE)) {
            throw new IllegalStateException("Ожидался один работающий контейнер nobugsme/nbank на порту "
                    + port + ". Проверьте docker ps и настройку apiBaseUrl");
        }
        return images.getFirst().substring(IMAGE.length());
    }

    private static boolean matchesHost(String host, String mapping) {
        boolean ipv4 = mapping.startsWith("0.0.0.0:") || mapping.startsWith("127.0.0.1:");
        boolean ipv6 = mapping.startsWith("[::]:") || mapping.startsWith("[::1]:") || mapping.startsWith(":::");
        return (ipv4 && !host.equals("[::1]")) || (ipv6 && !host.equals("127.0.0.1"));
    }

    private static String runningContainers() {
        try {
            Process process = new ProcessBuilder(
                    "docker",
                    "ps",
                    "--filter",
                    "status=running",
                    "--format",
                    "{{.Image}}|{{.Ports}}"
            )
                    .redirectError(ProcessBuilder.Redirect.INHERIT)
                    .start();
            try (var output = process.getInputStream()) {
                // Читаем параллельно, чтобы на занятом агенте вывод docker ps не заполнил буфер процесса.
                var listing = new FutureTask<>(output::readAllBytes);
                Thread.startVirtualThread(listing);
                if (!process.waitFor(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("docker ps не завершился за 10 секунд");
                }
                if (process.exitValue() != 0) {
                    throw new IllegalStateException("Ошибка docker ps. Проверьте доступ к Docker daemon");
                }
                return new String(listing.get(), StandardCharsets.UTF_8);
            } finally {
                if (process.isAlive()) {
                    process.destroyForcibly();
                }
            }
        } catch (IOException | ExecutionException e) {
            throw new IllegalStateException("Не удалось выполнить docker ps. Проверьте PATH или задайте "
                    + "BACKEND_VERSION_SOURCE=provided и BACKEND_VERSION на агенте", e
            );
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Определение версии NBank прервано", e);
        }
    }
}
