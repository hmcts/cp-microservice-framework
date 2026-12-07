package uk.gov.justice.services.metrics.micrometer.bootstrap;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.mockito.Mockito.when;

import uk.gov.justice.services.metrics.micrometer.config.MetricsConfiguration;
import uk.gov.justice.services.metrics.micrometer.otlp.config.FrameworkOtlpConfig;

import java.time.Duration;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.config.NamingConvention;
import io.micrometer.registry.otlp.OtlpMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class OtlpMeterRegistryFactoryTest {

    private static final String METER_NAME = "framework.events.streams.total";

    @Mock
    private FrameworkOtlpConfig frameworkOtlpConfig;

    @Mock
    private MetricsConfiguration metricsConfiguration;

    @InjectMocks
    private OtlpMeterRegistryFactory otlpMeterRegistryFactory;

    @BeforeEach
    public void disablePublishing() {
        when(frameworkOtlpConfig.enabled()).thenReturn(false);
        when(frameworkOtlpConfig.step()).thenReturn(Duration.ofMinutes(1));
    }

    @Test
    public void shouldCreateOtlpMeterRegistryWithSnakeCaseNamingByDefault() throws Exception {

        when(metricsConfiguration.otlpMetricsNaming()).thenReturn("snake");

        final OtlpMeterRegistry otlpMeterRegistry = otlpMeterRegistryFactory.create();

        try {
            assertThat(otlpMeterRegistry.config().namingConvention(), is(NamingConvention.snakeCase));
            assertThat(otlpMeterRegistry.config().namingConvention().name(METER_NAME, Meter.Type.GAUGE), is("framework_events_streams_total"));
        } finally {
            otlpMeterRegistry.close();
        }
    }

    @Test
    public void shouldUseSnakeCaseNamingIfNamingNotSet() throws Exception {

        when(metricsConfiguration.otlpMetricsNaming()).thenReturn(null);

        final OtlpMeterRegistry otlpMeterRegistry = otlpMeterRegistryFactory.create();

        try {
            assertThat(otlpMeterRegistry.config().namingConvention(), is(NamingConvention.snakeCase));
        } finally {
            otlpMeterRegistry.close();
        }
    }

    @Test
    public void shouldCreateOtlpMeterRegistryWithDotNamingIfConfigured() throws Exception {

        when(metricsConfiguration.otlpMetricsNaming()).thenReturn("DOT");

        final OtlpMeterRegistry otlpMeterRegistry = otlpMeterRegistryFactory.create();

        try {
            assertThat(otlpMeterRegistry.config().namingConvention(), is(NamingConvention.dot));
        } finally {
            otlpMeterRegistry.close();
        }
    }
}
