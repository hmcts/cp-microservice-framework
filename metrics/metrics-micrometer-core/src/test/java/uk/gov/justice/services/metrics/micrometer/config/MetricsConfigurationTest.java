package uk.gov.justice.services.metrics.micrometer.config;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static uk.gov.justice.services.test.utils.core.reflection.ReflectionUtil.setField;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class MetricsConfigurationTest {

    @InjectMocks
    private MetricsConfiguration metricsConfiguration;

    @Test
    public void shouldGetMetricsEnabledAsBoolean() {

        assertThat(metricsConfiguration.micrometerMetricsEnabled(), is(false));

        setField(metricsConfiguration, "micrometerMetricsEnabled", "true");
        assertThat(metricsConfiguration.micrometerMetricsEnabled(), is(true));

        setField(metricsConfiguration, "micrometerMetricsEnabled", "false");
        assertThat(metricsConfiguration.micrometerMetricsEnabled(), is(false));
    }

    @Test
    public void shouldGetAzureMonitorConnectionString() {

        final String azureConnectionString = "azure-connection-string";

        setField(metricsConfiguration, "azureMonitorConnectionString", azureConnectionString);

        assertThat(metricsConfiguration.azureMonitorConnectionString(), is(azureConnectionString));
    }

    @Test
    public void shouldGetStatisticTimerIntervalMilliseconds() {

        setField(metricsConfiguration, "statisticTimerIntervalMilliseconds", "30000");
        assertThat(metricsConfiguration.statisticTimerIntervalMilliseconds(), is(30000L));

        setField(metricsConfiguration, "statisticTimerIntervalMilliseconds", "60000");
        assertThat(metricsConfiguration.statisticTimerIntervalMilliseconds(), is(60000L));
    }

    @Test
    public void shouldGetStatisticTimerDelayMilliseconds() {

        setField(metricsConfiguration, "statisticTimerDelayMilliseconds", "5000");
        assertThat(metricsConfiguration.statisticTimerDelayMilliseconds(), is(5000L));

        setField(metricsConfiguration, "statisticTimerDelayMilliseconds", "10000");
        assertThat(metricsConfiguration.statisticTimerDelayMilliseconds(), is(10000L));
    }

    @Test
    public void shouldDefaultToAzureExporterIfExportersNotSet() {

        assertThat(metricsConfiguration.micrometerMetricsExporters(), is(Set.of("azure")));
        assertThat(metricsConfiguration.azureExportEnabled(), is(true));
        assertThat(metricsConfiguration.otlpExportEnabled(), is(false));

        setField(metricsConfiguration, "micrometerMetricsExporters", " ");
        assertThat(metricsConfiguration.azureExportEnabled(), is(true));
        assertThat(metricsConfiguration.otlpExportEnabled(), is(false));
    }

    @Test
    public void shouldOnlyEnableOtlpExporterIfOtlpConfigured() {

        setField(metricsConfiguration, "micrometerMetricsExporters", "OTLP");

        assertThat(metricsConfiguration.micrometerMetricsExporters(), is(Set.of("otlp")));
        assertThat(metricsConfiguration.azureExportEnabled(), is(false));
        assertThat(metricsConfiguration.otlpExportEnabled(), is(true));
    }

    @Test
    public void shouldEnableBothExportersIfBothConfigured() {

        setField(metricsConfiguration, "micrometerMetricsExporters", "azure, otlp");

        assertThat(metricsConfiguration.azureExportEnabled(), is(true));
        assertThat(metricsConfiguration.otlpExportEnabled(), is(true));
    }

    @Test
    public void shouldNotEnableAnyExporterForUnknownValues() {

        setField(metricsConfiguration, "micrometerMetricsExporters", "prometheus");

        assertThat(metricsConfiguration.micrometerMetricsExporters(), is(Set.of("prometheus")));
        assertThat(metricsConfiguration.azureExportEnabled(), is(false));
        assertThat(metricsConfiguration.otlpExportEnabled(), is(false));
    }

    @Test
    public void shouldGetOtlpConfiguration() {

        setField(metricsConfiguration, "otlpMetricsUrl", "http://otel-collector:4318/v1/metrics");
        setField(metricsConfiguration, "otlpMetricsStep", "PT1M");
        setField(metricsConfiguration, "otlpMetricsAggregationTemporality", "delta");
        setField(metricsConfiguration, "otlpMetricsResourceAttributes", "service.name=resulting");
        setField(metricsConfiguration, "otlpMetricsHeaders", "x-header=value");
        setField(metricsConfiguration, "otlpMetricsNaming", "snake");

        assertThat(metricsConfiguration.otlpMetricsUrl(), is("http://otel-collector:4318/v1/metrics"));
        assertThat(metricsConfiguration.otlpMetricsStep(), is("PT1M"));
        assertThat(metricsConfiguration.otlpMetricsAggregationTemporality(), is("delta"));
        assertThat(metricsConfiguration.otlpMetricsResourceAttributes(), is("service.name=resulting"));
        assertThat(metricsConfiguration.otlpMetricsHeaders(), is("x-header=value"));
        assertThat(metricsConfiguration.otlpMetricsNaming(), is("snake"));
    }

    @Test
    public void shouldGetMicrometerEnv() {

        final String testEnv = "test-env";

        setField(metricsConfiguration, "micrometerEnv", testEnv);

        assertThat(metricsConfiguration.micrometerEnv(), is(testEnv));
    }
}
