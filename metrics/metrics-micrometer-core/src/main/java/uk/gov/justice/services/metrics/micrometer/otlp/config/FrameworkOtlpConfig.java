package uk.gov.justice.services.metrics.micrometer.otlp.config;

import static java.util.Locale.ROOT;

import uk.gov.justice.services.common.configuration.ContextNameProvider;
import uk.gov.justice.services.metrics.micrometer.config.MetricsConfiguration;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.UnaryOperator;

import jakarta.inject.Inject;

import io.micrometer.common.lang.Nullable;
import io.micrometer.registry.otlp.AggregationTemporality;
import io.micrometer.registry.otlp.OtlpConfig;

/**
 * OTLP configuration for exporting the framework micrometer metrics to an OpenTelemetry collector.
 *
 * Values come from jndi (see {@link MetricsConfiguration}). Anything not set in jndi falls back to
 * micrometer's {@link OtlpConfig} defaults, which read the standard OTEL_* environment variables
 * (e.g. OTEL_EXPORTER_OTLP_METRICS_ENDPOINT, OTEL_RESOURCE_ATTRIBUTES).
 *
 * Resource attributes, lowest to highest precedence:
 * <ol>
 *     <li>framework defaults: service.name (context name), service.namespace (micrometer.metrics.env),
 *     service.instance.id (HOSTNAME, i.e. the pod name)</li>
 *     <li>OTEL_RESOURCE_ATTRIBUTES / OTEL_SERVICE_NAME environment variables</li>
 *     <li>jndi 'otlp.metrics.resource.attributes' (comma separated key=value pairs)</li>
 * </ol>
 */
public class FrameworkOtlpConfig implements OtlpConfig {

    public static final String SERVICE_NAME = "service.name";
    public static final String SERVICE_NAMESPACE = "service.namespace";
    public static final String SERVICE_INSTANCE_ID = "service.instance.id";

    private static final String HOSTNAME = "HOSTNAME";

    @Inject
    private MetricsConfiguration metricsConfiguration;

    @Inject
    private ContextNameProvider contextNameProvider;

    UnaryOperator<String> environmentVariables = System::getenv;

    @Override
    public String get(@Nullable final String key) {

        if (key == null) {
            return null;
        }

        return switch (key) {
            case "otlp.url" -> blankToNull(metricsConfiguration.otlpMetricsUrl());
            case "otlp.step" -> blankToNull(metricsConfiguration.otlpMetricsStep());
            case "otlp.headers" -> blankToNull(metricsConfiguration.otlpMetricsHeaders());
            default -> null;
        };
    }

    @Override
    public AggregationTemporality aggregationTemporality() {

        final String temporality = metricsConfiguration.otlpMetricsAggregationTemporality();

        if (isBlank(temporality)) {
            return OtlpConfig.super.aggregationTemporality();
        }

        try {
            return AggregationTemporality.valueOf(temporality.trim().toUpperCase(ROOT));
        } catch (final IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid jndi value 'otlp.metrics.aggregation.temporality': '" + temporality +
                    "'. Expected 'delta' or 'cumulative'", e);
        }
    }

    @Override
    public Map<String, String> resourceAttributes() {

        final Map<String, String> resourceAttributes = new LinkedHashMap<>();

        putIfNotBlank(resourceAttributes, SERVICE_NAME, contextNameProvider.getContextName());
        putIfNotBlank(resourceAttributes, SERVICE_NAMESPACE, metricsConfiguration.micrometerEnv());
        putIfNotBlank(resourceAttributes, SERVICE_INSTANCE_ID, environmentVariables.apply(HOSTNAME));

        resourceAttributes.putAll(OtlpConfig.super.resourceAttributes());
        resourceAttributes.putAll(parseKeyValuePairs(metricsConfiguration.otlpMetricsResourceAttributes()));

        return resourceAttributes;
    }

    private static Map<String, String> parseKeyValuePairs(final String keyValuePairs) {

        final Map<String, String> parsed = new LinkedHashMap<>();

        if (isBlank(keyValuePairs)) {
            return parsed;
        }

        for (final String keyValuePair : keyValuePairs.split(",")) {
            final int index = keyValuePair.indexOf('=');
            if (index > 0) {
                putIfNotBlank(parsed, keyValuePair.substring(0, index).trim(), keyValuePair.substring(index + 1).trim());
            }
        }

        return parsed;
    }

    private static void putIfNotBlank(final Map<String, String> map, final String key, final String value) {
        if (!isBlank(key) && !isBlank(value)) {
            map.put(key, value);
        }
    }

    private static String blankToNull(final String value) {
        return isBlank(value) ? null : value.trim();
    }

    private static boolean isBlank(final String value) {
        return value == null || value.isBlank();
    }
}
