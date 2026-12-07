package uk.gov.justice.services.metrics.micrometer.config;

import static java.lang.Boolean.parseBoolean;
import static java.lang.Long.parseLong;
import static java.util.stream.Collectors.toCollection;

import uk.gov.justice.services.common.configuration.Value;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

import jakarta.inject.Inject;

public class MetricsConfiguration {

    public static final String AZURE_EXPORTER = "azure";
    public static final String OTLP_EXPORTER = "otlp";

    private static final String TEN_SECONDS = "10000";
    private static final String ONE_MINUTE = "60000";

    @Inject
    @Value(key = "micrometer.metrics.enabled", defaultValue = "false")
    private String micrometerMetricsEnabled;

    @Inject
    @Value(key = "azure.metrics.monitor.connection.string", defaultValue = "azure-metrics-connection-string-not-set")
    private String azureMonitorConnectionString;

    @Inject
    @Value(key = "micrometer.metrics.statistic.timer.interval.milliseconds", defaultValue = ONE_MINUTE)
    private String statisticTimerIntervalMilliseconds;

    @Inject
    @Value(key = "micrometer.metrics.statistic.timer.delay.milliseconds", defaultValue = TEN_SECONDS)
    private String statisticTimerDelayMilliseconds;

    @Inject
    @Value(key = "micrometer.metrics.env", defaultValue = "local")
    private String micrometerEnv;

    /**
     * Comma separated list of push exporters for the micrometer metrics: 'azure' (the default,
     * exports directly to Azure Application Insights) or 'otlp' (exports over OTLP/HTTP to an
     * OpenTelemetry collector). 'azure,otlp' is accepted, but is intended for local and
     * integration testing only: exporting both to the same Application Insights resource
     * duplicates every metric.
     */
    @Inject
    @Value(key = "micrometer.metrics.exporters", defaultValue = AZURE_EXPORTER)
    private String micrometerMetricsExporters;

    @Inject
    @Value(key = "otlp.metrics.url", defaultValue = "")
    private String otlpMetricsUrl;

    @Inject
    @Value(key = "otlp.metrics.step", defaultValue = "PT1M")
    private String otlpMetricsStep;

    @Inject
    @Value(key = "otlp.metrics.aggregation.temporality", defaultValue = "delta")
    private String otlpMetricsAggregationTemporality;

    @Inject
    @Value(key = "otlp.metrics.resource.attributes", defaultValue = "")
    private String otlpMetricsResourceAttributes;

    @Inject
    @Value(key = "otlp.metrics.headers", defaultValue = "")
    private String otlpMetricsHeaders;

    @Inject
    @Value(key = "otlp.metrics.naming", defaultValue = "snake")
    private String otlpMetricsNaming;

    public boolean micrometerMetricsEnabled() {
        return parseBoolean(micrometerMetricsEnabled);
    }

    public String azureMonitorConnectionString() {
        return azureMonitorConnectionString;
    }

    public long statisticTimerIntervalMilliseconds() {
        return parseLong(statisticTimerIntervalMilliseconds);
    }

    public long statisticTimerDelayMilliseconds() {
        return parseLong(statisticTimerDelayMilliseconds);
    }

    public String micrometerEnv() {
        return micrometerEnv;
    }

    /**
     * @return the configured exporters, trimmed and lower case. A blank value means 'azure', so
     * that services which do not set the jndi value keep today's behaviour.
     */
    public Set<String> micrometerMetricsExporters() {

        if (isBlank(micrometerMetricsExporters)) {
            return Set.of(AZURE_EXPORTER);
        }

        return Arrays.stream(micrometerMetricsExporters.split(","))
                .map(String::trim)
                .filter(exporter -> !exporter.isEmpty())
                .map(exporter -> exporter.toLowerCase(Locale.ROOT))
                .collect(toCollection(LinkedHashSet::new));
    }

    public boolean azureExportEnabled() {
        return micrometerMetricsExporters().contains(AZURE_EXPORTER);
    }

    public boolean otlpExportEnabled() {
        return micrometerMetricsExporters().contains(OTLP_EXPORTER);
    }

    public String otlpMetricsUrl() {
        return otlpMetricsUrl;
    }

    public String otlpMetricsStep() {
        return otlpMetricsStep;
    }

    public String otlpMetricsAggregationTemporality() {
        return otlpMetricsAggregationTemporality;
    }

    public String otlpMetricsResourceAttributes() {
        return otlpMetricsResourceAttributes;
    }

    public String otlpMetricsHeaders() {
        return otlpMetricsHeaders;
    }

    public String otlpMetricsNaming() {
        return otlpMetricsNaming;
    }

    private static boolean isBlank(final String value) {
        return value == null || value.isBlank();
    }
}
