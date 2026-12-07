package uk.gov.justice.services.metrics.micrometer.otlp.config;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.hamcrest.Matchers.hasEntry;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.hasKey;
import static org.mockito.Mockito.when;
import static uk.gov.justice.services.metrics.micrometer.otlp.config.FrameworkOtlpConfig.SERVICE_INSTANCE_ID;
import static uk.gov.justice.services.metrics.micrometer.otlp.config.FrameworkOtlpConfig.SERVICE_NAME;
import static uk.gov.justice.services.metrics.micrometer.otlp.config.FrameworkOtlpConfig.SERVICE_NAMESPACE;

import uk.gov.justice.services.common.configuration.ContextNameProvider;
import uk.gov.justice.services.metrics.micrometer.config.MetricsConfiguration;

import java.time.Duration;
import java.util.Map;

import io.micrometer.registry.otlp.AggregationTemporality;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class FrameworkOtlpConfigTest {

    @Mock
    private MetricsConfiguration metricsConfiguration;

    @Mock
    private ContextNameProvider contextNameProvider;

    @InjectMocks
    private FrameworkOtlpConfig frameworkOtlpConfig;

    @Test
    public void shouldGetUrlFromJndiConfiguration() throws Exception {

        final String url = "http://otel-collector:4318/v1/metrics";

        when(metricsConfiguration.otlpMetricsUrl()).thenReturn(url);

        assertThat(frameworkOtlpConfig.get("otlp.url"), is(url));
        assertThat(frameworkOtlpConfig.url(), is(url));
    }

    @Test
    public void shouldReturnNullForBlankUrlSoThatMicrometerFallsBackToItsDefaults() throws Exception {

        when(metricsConfiguration.otlpMetricsUrl()).thenReturn(" ");

        assertThat(frameworkOtlpConfig.get("otlp.url"), is(nullValue()));
    }

    @Test
    public void shouldGetStepFromJndiConfiguration() throws Exception {

        when(metricsConfiguration.otlpMetricsStep()).thenReturn("PT1M");

        assertThat(frameworkOtlpConfig.step(), is(Duration.ofMinutes(1)));
    }

    @Test
    public void shouldGetHeadersFromJndiConfiguration() throws Exception {

        when(metricsConfiguration.otlpMetricsHeaders()).thenReturn("x-header=some-value");

        assertThat(frameworkOtlpConfig.headers(), hasEntry("x-header", "some-value"));
    }

    @Test
    public void shouldReturnNullForAnyOtherProperty() throws Exception {

        assertThat(frameworkOtlpConfig.get("otlp.do-not-care"), is(nullValue()));
        assertThat(frameworkOtlpConfig.get(null), is(nullValue()));
    }

    @Test
    public void shouldUseDeltaAggregationTemporalityByDefault() throws Exception {

        when(metricsConfiguration.otlpMetricsAggregationTemporality()).thenReturn("delta");

        assertThat(frameworkOtlpConfig.aggregationTemporality(), is(AggregationTemporality.DELTA));
    }

    @Test
    public void shouldAllowCumulativeAggregationTemporality() throws Exception {

        when(metricsConfiguration.otlpMetricsAggregationTemporality()).thenReturn("Cumulative");

        assertThat(frameworkOtlpConfig.aggregationTemporality(), is(AggregationTemporality.CUMULATIVE));
    }

    @Test
    public void shouldNameTheJndiValueIfAggregationTemporalityIsInvalid() throws Exception {

        when(metricsConfiguration.otlpMetricsAggregationTemporality()).thenReturn("deltas");

        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> frameworkOtlpConfig.aggregationTemporality());

        assertThat(exception.getMessage(), containsString("otlp.metrics.aggregation.temporality"));
        assertThat(exception.getMessage(), containsString("deltas"));
    }

    @Test
    public void shouldCreateResourceAttributesFromContextNameEnvAndHostname() throws Exception {

        when(contextNameProvider.getContextName()).thenReturn("resulting");
        when(metricsConfiguration.micrometerEnv()).thenReturn("steccm13");
        when(metricsConfiguration.otlpMetricsResourceAttributes()).thenReturn("");
        frameworkOtlpConfig.environmentVariables = name -> "HOSTNAME".equals(name) ? "resulting-service-wildfly-app-abc12" : null;

        final Map<String, String> resourceAttributes = frameworkOtlpConfig.resourceAttributes();

        assertThat(resourceAttributes, hasEntry(SERVICE_NAME, "resulting"));
        assertThat(resourceAttributes, hasEntry(SERVICE_NAMESPACE, "steccm13"));
        assertThat(resourceAttributes, hasEntry(SERVICE_INSTANCE_ID, "resulting-service-wildfly-app-abc12"));
    }

    @Test
    public void shouldLetJndiResourceAttributesOverrideTheDefaults() throws Exception {

        when(contextNameProvider.getContextName()).thenReturn("resulting");
        when(metricsConfiguration.micrometerEnv()).thenReturn("steccm13");
        when(metricsConfiguration.otlpMetricsResourceAttributes()).thenReturn("service.name=resulting-service, deployment.environment=ste ,invalid");
        frameworkOtlpConfig.environmentVariables = name -> null;

        final Map<String, String> resourceAttributes = frameworkOtlpConfig.resourceAttributes();

        assertThat(resourceAttributes, hasEntry(SERVICE_NAME, "resulting-service"));
        assertThat(resourceAttributes, hasEntry(SERVICE_NAMESPACE, "steccm13"));
        assertThat(resourceAttributes, hasEntry("deployment.environment", "ste"));
        assertThat(resourceAttributes, not(hasKey(SERVICE_INSTANCE_ID)));
        assertThat(resourceAttributes, not(hasKey("invalid")));
    }
}
