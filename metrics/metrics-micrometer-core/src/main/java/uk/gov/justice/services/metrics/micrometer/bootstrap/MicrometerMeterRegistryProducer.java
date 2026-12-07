package uk.gov.justice.services.metrics.micrometer.bootstrap;

import static uk.gov.justice.services.metrics.micrometer.config.MetricsConfiguration.AZURE_EXPORTER;
import static uk.gov.justice.services.metrics.micrometer.config.MetricsConfiguration.OTLP_EXPORTER;

import uk.gov.justice.services.metrics.micrometer.config.MetricsConfiguration;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import jakarta.annotation.PreDestroy;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.composite.CompositeMeterRegistry;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import org.slf4j.Logger;

/**
 * Produces the single {@link CompositeMeterRegistry} used for all framework metrics.
 *
 * When 'micrometer.metrics.enabled' is true the prometheus registry is always added, plus one push
 * registry per exporter configured in 'micrometer.metrics.exporters': 'azure' (default) and/or
 * 'otlp'. Use only one push exporter per service in a shared environment; 'azure,otlp' sends
 * every metric twice and is meant for local and integration testing.
 */
@Singleton
public class MicrometerMeterRegistryProducer {

    @Inject
    private AzureMonitorMeterRegistryFactory azureMonitorMeterRegistryFactory;

    @Inject
    private OtlpMeterRegistryFactory otlpMeterRegistryFactory;

    @Inject
    private MetricsConfiguration metricsConfiguration;

    @Inject
    private PrometheusMeterRegistry prometheusMeterRegistry;

    @Inject
    private CompositeMeterRegistryFactory compositeMeterRegistryFactory;

    @Inject
    private Logger logger;

    private CompositeMeterRegistry compositeMeterRegistry;

    private final List<MeterRegistry> pushMeterRegistries = new ArrayList<>();

    @Produces
    public synchronized CompositeMeterRegistry compositeMeterRegistry() {

        if (compositeMeterRegistry == null) {
            final CompositeMeterRegistry newCompositeMeterRegistry = compositeMeterRegistryFactory.createNew();

            if (metricsConfiguration.micrometerMetricsEnabled()) {
                newCompositeMeterRegistry.add(prometheusMeterRegistry);

                final boolean azureExportEnabled = metricsConfiguration.azureExportEnabled();
                final boolean otlpExportEnabled = metricsConfiguration.otlpExportEnabled();

                if (azureExportEnabled) {
                    addPushMeterRegistry(newCompositeMeterRegistry, AZURE_EXPORTER, azureMonitorMeterRegistryFactory::create);
                }

                if (otlpExportEnabled) {
                    addPushMeterRegistry(newCompositeMeterRegistry, OTLP_EXPORTER, otlpMeterRegistryFactory::create);
                }

                if (!azureExportEnabled && !otlpExportEnabled) {
                    logger.warn("Micrometer metrics enabled but no known exporter configured in 'micrometer.metrics.exporters' {}. " +
                            "Metrics are only available from the prometheus endpoint", metricsConfiguration.micrometerMetricsExporters());
                }
            }

            compositeMeterRegistry = newCompositeMeterRegistry;
        }

        return compositeMeterRegistry;
    }

    /**
     * Closes the push registries on undeploy, so that the last step of metrics is published and
     * their publishing threads are stopped.
     */
    @PreDestroy
    public synchronized void closePushMeterRegistries() {

        for (final MeterRegistry pushMeterRegistry : pushMeterRegistries) {
            try {
                pushMeterRegistry.close();
            } catch (final RuntimeException e) {
                logger.warn("Failed to close meter registry " + pushMeterRegistry.getClass().getSimpleName(), e);
            }
        }

        pushMeterRegistries.clear();
    }

    /**
     * Creates and adds one push registry. A failure (e.g. an invalid 'otlp.metrics.*' jndi value) is
     * logged and that exporter is skipped, so a metrics misconfiguration never stops the service.
     */
    private void addPushMeterRegistry(final CompositeMeterRegistry composite,
                                      final String exporter,
                                      final Supplier<? extends MeterRegistry> pushMeterRegistryFactory) {
        try {
            final MeterRegistry pushMeterRegistry = pushMeterRegistryFactory.get();
            pushMeterRegistries.add(pushMeterRegistry);
            composite.add(pushMeterRegistry);
        } catch (final RuntimeException e) {
            logger.error("Failed to create the '" + exporter + "' micrometer exporter; metrics will not be pushed by it. " +
                    "Check the 'micrometer.metrics.exporters' and exporter jndi values", e);
        }
    }
}
