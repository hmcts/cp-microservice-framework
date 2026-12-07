package uk.gov.justice.services.metrics.micrometer.bootstrap;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.sameInstance;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import uk.gov.justice.services.metrics.micrometer.config.MetricsConfiguration;

import java.util.Set;

import io.micrometer.azuremonitor.AzureMonitorMeterRegistry;
import io.micrometer.core.instrument.composite.CompositeMeterRegistry;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import io.micrometer.registry.otlp.OtlpMeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.Logger;

@ExtendWith(MockitoExtension.class)
public class MicrometerMeterRegistryProducerTest {

    @Mock
    private AzureMonitorMeterRegistryFactory azureMonitorMeterRegistryFactory;

    @Mock
    private OtlpMeterRegistryFactory otlpMeterRegistryFactory;

    @Mock
    private MetricsConfiguration metricsConfiguration;

    @Mock
    private PrometheusMeterRegistry prometheusMeterRegistry;

    @Mock
    private CompositeMeterRegistryFactory compositeMeterRegistryFactory;

    @Mock
    private Logger logger;

    @InjectMocks
    private MicrometerMeterRegistryProducer micrometerMeterRegistryProducer;

    @Test
    public void shouldCreateCompositeRegistryFromBothAzureAndPrometheusRegistriesIfMetricsAreEnabled() throws Exception {

        final AzureMonitorMeterRegistry azureMonitorMeterRegistry = mock(AzureMonitorMeterRegistry.class);
        final CompositeMeterRegistry compositeMeterRegistry = mock(CompositeMeterRegistry.class);

        when(metricsConfiguration.micrometerMetricsEnabled()).thenReturn(true);
        when(metricsConfiguration.azureExportEnabled()).thenReturn(true);
        when(metricsConfiguration.otlpExportEnabled()).thenReturn(false);
        when(azureMonitorMeterRegistryFactory.create()).thenReturn(azureMonitorMeterRegistry);
        when(compositeMeterRegistryFactory.createNew()).thenReturn(compositeMeterRegistry);

        assertThat(micrometerMeterRegistryProducer.compositeMeterRegistry(), is(compositeMeterRegistry));

        verify(compositeMeterRegistry).add(prometheusMeterRegistry);
        verify(compositeMeterRegistry).add(azureMonitorMeterRegistry);
        verifyNoInteractions(otlpMeterRegistryFactory);
    }

    @Test
    public void shouldCreateCompositeRegistryFromOtlpAndPrometheusRegistriesWithoutAzureIfOtlpExporterConfigured() throws Exception {

        final OtlpMeterRegistry otlpMeterRegistry = mock(OtlpMeterRegistry.class);
        final CompositeMeterRegistry compositeMeterRegistry = mock(CompositeMeterRegistry.class);

        when(metricsConfiguration.micrometerMetricsEnabled()).thenReturn(true);
        when(metricsConfiguration.azureExportEnabled()).thenReturn(false);
        when(metricsConfiguration.otlpExportEnabled()).thenReturn(true);
        when(otlpMeterRegistryFactory.create()).thenReturn(otlpMeterRegistry);
        when(compositeMeterRegistryFactory.createNew()).thenReturn(compositeMeterRegistry);

        assertThat(micrometerMeterRegistryProducer.compositeMeterRegistry(), is(compositeMeterRegistry));

        verify(compositeMeterRegistry).add(prometheusMeterRegistry);
        verify(compositeMeterRegistry).add(otlpMeterRegistry);
        verifyNoInteractions(azureMonitorMeterRegistryFactory);
    }

    @Test
    public void shouldAddBothPushRegistriesIfBothExportersConfigured() throws Exception {

        final AzureMonitorMeterRegistry azureMonitorMeterRegistry = mock(AzureMonitorMeterRegistry.class);
        final OtlpMeterRegistry otlpMeterRegistry = mock(OtlpMeterRegistry.class);
        final CompositeMeterRegistry compositeMeterRegistry = mock(CompositeMeterRegistry.class);

        when(metricsConfiguration.micrometerMetricsEnabled()).thenReturn(true);
        when(metricsConfiguration.azureExportEnabled()).thenReturn(true);
        when(metricsConfiguration.otlpExportEnabled()).thenReturn(true);
        when(azureMonitorMeterRegistryFactory.create()).thenReturn(azureMonitorMeterRegistry);
        when(otlpMeterRegistryFactory.create()).thenReturn(otlpMeterRegistry);
        when(compositeMeterRegistryFactory.createNew()).thenReturn(compositeMeterRegistry);

        assertThat(micrometerMeterRegistryProducer.compositeMeterRegistry(), is(compositeMeterRegistry));

        verify(compositeMeterRegistry).add(prometheusMeterRegistry);
        verify(compositeMeterRegistry).add(azureMonitorMeterRegistry);
        verify(compositeMeterRegistry).add(otlpMeterRegistry);
    }

    @Test
    public void shouldSkipAnExporterThatFailsToStartAndKeepTheOthers() throws Exception {

        final AzureMonitorMeterRegistry azureMonitorMeterRegistry = mock(AzureMonitorMeterRegistry.class);
        final CompositeMeterRegistry compositeMeterRegistry = mock(CompositeMeterRegistry.class);
        final IllegalArgumentException invalidConfig = new IllegalArgumentException("Invalid jndi value");

        when(metricsConfiguration.micrometerMetricsEnabled()).thenReturn(true);
        when(metricsConfiguration.azureExportEnabled()).thenReturn(true);
        when(metricsConfiguration.otlpExportEnabled()).thenReturn(true);
        when(azureMonitorMeterRegistryFactory.create()).thenReturn(azureMonitorMeterRegistry);
        when(otlpMeterRegistryFactory.create()).thenThrow(invalidConfig);
        when(compositeMeterRegistryFactory.createNew()).thenReturn(compositeMeterRegistry);

        assertThat(micrometerMeterRegistryProducer.compositeMeterRegistry(), is(compositeMeterRegistry));
        assertThat(micrometerMeterRegistryProducer.compositeMeterRegistry(), is(compositeMeterRegistry));

        verify(compositeMeterRegistryFactory, times(1)).createNew();
        verify(otlpMeterRegistryFactory, times(1)).create();
        verify(compositeMeterRegistry).add(prometheusMeterRegistry);
        verify(compositeMeterRegistry).add(azureMonitorMeterRegistry);
        verify(compositeMeterRegistry, times(2)).add(any());
        verify(logger).error(contains("'otlp'"), eq(invalidConfig));
        verify(logger, never()).warn(anyString(), any(Object.class));
    }

    @Test
    public void shouldNotWarnAboutUnknownExportersIfTheOnlyConfiguredExporterFailsToStart() throws Exception {

        final CompositeMeterRegistry compositeMeterRegistry = mock(CompositeMeterRegistry.class);
        final IllegalStateException invalidConfig = new IllegalStateException("Invalid step");

        when(metricsConfiguration.micrometerMetricsEnabled()).thenReturn(true);
        when(metricsConfiguration.azureExportEnabled()).thenReturn(false);
        when(metricsConfiguration.otlpExportEnabled()).thenReturn(true);
        when(otlpMeterRegistryFactory.create()).thenThrow(invalidConfig);
        when(compositeMeterRegistryFactory.createNew()).thenReturn(compositeMeterRegistry);

        assertThat(micrometerMeterRegistryProducer.compositeMeterRegistry(), is(compositeMeterRegistry));

        verify(compositeMeterRegistry).add(prometheusMeterRegistry);
        verify(compositeMeterRegistry, times(1)).add(any());
        verify(logger).error(contains("'otlp'"), eq(invalidConfig));
        verify(logger, never()).warn(anyString(), any(Object.class));
    }

    @Test
    public void shouldOnlyAddPrometheusRegistryAndWarnIfNoKnownExporterConfigured() throws Exception {

        final CompositeMeterRegistry compositeMeterRegistry = mock(CompositeMeterRegistry.class);

        when(metricsConfiguration.micrometerMetricsEnabled()).thenReturn(true);
        when(metricsConfiguration.azureExportEnabled()).thenReturn(false);
        when(metricsConfiguration.otlpExportEnabled()).thenReturn(false);
        when(metricsConfiguration.micrometerMetricsExporters()).thenReturn(Set.of("unknown"));
        when(compositeMeterRegistryFactory.createNew()).thenReturn(compositeMeterRegistry);

        assertThat(micrometerMeterRegistryProducer.compositeMeterRegistry(), is(compositeMeterRegistry));

        verify(compositeMeterRegistry).add(prometheusMeterRegistry);
        verify(compositeMeterRegistry, times(1)).add(any());
        verify(logger).warn(anyString(), eq(Set.of("unknown")));
        verifyNoInteractions(azureMonitorMeterRegistryFactory, otlpMeterRegistryFactory);
    }

    @Test
    public void shouldOnlyEverCreateSingleInstance() throws Exception {

        final AzureMonitorMeterRegistry azureMonitorMeterRegistry = mock(AzureMonitorMeterRegistry.class);
        final CompositeMeterRegistry compositeMeterRegistry = mock(CompositeMeterRegistry.class);

        when(metricsConfiguration.micrometerMetricsEnabled()).thenReturn(true);
        when(metricsConfiguration.azureExportEnabled()).thenReturn(true);
        when(metricsConfiguration.otlpExportEnabled()).thenReturn(false);
        when(azureMonitorMeterRegistryFactory.create()).thenReturn(azureMonitorMeterRegistry);
        when(compositeMeterRegistryFactory.createNew()).thenReturn(compositeMeterRegistry);

        assertThat(micrometerMeterRegistryProducer.compositeMeterRegistry(), is(sameInstance(compositeMeterRegistry)));
        assertThat(micrometerMeterRegistryProducer.compositeMeterRegistry(), is(sameInstance(compositeMeterRegistry)));
        assertThat(micrometerMeterRegistryProducer.compositeMeterRegistry(), is(sameInstance(compositeMeterRegistry)));
        assertThat(micrometerMeterRegistryProducer.compositeMeterRegistry(), is(sameInstance(compositeMeterRegistry)));
        assertThat(micrometerMeterRegistryProducer.compositeMeterRegistry(), is(sameInstance(compositeMeterRegistry)));

        verify(compositeMeterRegistry, times(1)).add(prometheusMeterRegistry);
        verify(compositeMeterRegistry, times(1)).add(azureMonitorMeterRegistry);
    }

    @Test
    public void shouldCreateCompositeRegistryButNotAddAnyRegistriesIfMetricsAreDisabled() throws Exception {

        final CompositeMeterRegistry compositeMeterRegistry = mock(CompositeMeterRegistry.class);

        when(metricsConfiguration.micrometerMetricsEnabled()).thenReturn(false);
        when(compositeMeterRegistryFactory.createNew()).thenReturn(compositeMeterRegistry);

        assertThat(micrometerMeterRegistryProducer.compositeMeterRegistry(), is(compositeMeterRegistry));

        verify(compositeMeterRegistry, never()).add(any());
        verifyNoInteractions(azureMonitorMeterRegistryFactory, otlpMeterRegistryFactory);
    }

    @Test
    public void shouldClosePushRegistriesOnShutdownButNotPrometheus() throws Exception {

        final AzureMonitorMeterRegistry azureMonitorMeterRegistry = mock(AzureMonitorMeterRegistry.class);
        final OtlpMeterRegistry otlpMeterRegistry = mock(OtlpMeterRegistry.class);
        final CompositeMeterRegistry compositeMeterRegistry = mock(CompositeMeterRegistry.class);

        when(metricsConfiguration.micrometerMetricsEnabled()).thenReturn(true);
        when(metricsConfiguration.azureExportEnabled()).thenReturn(true);
        when(metricsConfiguration.otlpExportEnabled()).thenReturn(true);
        when(azureMonitorMeterRegistryFactory.create()).thenReturn(azureMonitorMeterRegistry);
        when(otlpMeterRegistryFactory.create()).thenReturn(otlpMeterRegistry);
        when(compositeMeterRegistryFactory.createNew()).thenReturn(compositeMeterRegistry);
        doThrow(new IllegalStateException("Ooops")).when(azureMonitorMeterRegistry).close();

        micrometerMeterRegistryProducer.compositeMeterRegistry();
        micrometerMeterRegistryProducer.closePushMeterRegistries();
        micrometerMeterRegistryProducer.closePushMeterRegistries();

        verify(azureMonitorMeterRegistry, times(1)).close();
        verify(otlpMeterRegistry, times(1)).close();
        verify(prometheusMeterRegistry, never()).close();
        verify(logger).warn(anyString(), any(IllegalStateException.class));
    }
}
