package common.extensions;

import common.annotations.APIVersion;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.util.Arrays;

public class APIVersionCondition implements ExecutionCondition {
    static String currentVersion(ExtensionContext context) {
        return context
                .getRoot()
                .getStore(ExtensionContext.Namespace.create(APIVersionCondition.class))
                .computeIfAbsent("backend.version", key -> BackendVersion.detect(), String.class);
    }

    @Override
    public @NonNull ConditionEvaluationResult evaluateExecutionCondition(@NonNull ExtensionContext context) {
        String version = currentVersion(context);
        APIVersion annotation = context.getTestMethod()
                .map(method -> method.getAnnotation(APIVersion.class))
                .orElseGet(() -> context.getRequiredTestClass().getAnnotation(APIVersion.class));
        if (annotation == null || Arrays.asList(annotation.value()).contains(version)) {
            return ConditionEvaluationResult.enabled(version);
        }
        return ConditionEvaluationResult.disabled("Для " + version + " тест несовместим, нужны "
                + Arrays.toString(annotation.value()));
    }
}
