package uk.gov.justice.services.metrics.micrometer.bootstrap;

import static io.micrometer.core.instrument.Clock.SYSTEM;

import uk.gov.justice.services.metrics.micrometer.config.MetricsConfiguration;
import uk.gov.justice.services.metrics.micrometer.otlp.config.FrameworkOtlpConfig;

import jakarta.inject.Inject;

import io.micrometer.core.instrument.config.NamingConvention;
import io.micrometer.registry.otlp.OtlpMeterRegistry;

public class OtlpMeterRegistryFactory {

    private static final String DOT_NAMING = "dot";

    @Inject
    private FrameworkOtlpConfig frameworkOtlpConfig;

    @Inject
    private MetricsConfiguration metricsConfiguration;

    /**
     * Creates the OTLP registry. Unless 'otlp.metrics.naming' is 'dot', meter names are exported in
     * snake case (e.g. framework_events_received), which is the same as the names the Azure Monitor
     * registry writes to Application Insights today.
     */
    public OtlpMeterRegistry create() {

        final OtlpMeterRegistry otlpMeterRegistry = new OtlpMeterRegistry(frameworkOtlpConfig, SYSTEM);

        otlpMeterRegistry.config().namingConvention(namingConvention());

        return otlpMeterRegistry;
    }

    private NamingConvention namingConvention() {

        final String naming = metricsConfiguration.otlpMetricsNaming();

        if (naming != null && DOT_NAMING.equalsIgnoreCase(naming.trim())) {
            return NamingConvention.dot;
        }

        return NamingConvention.snakeCase;
    }
}
