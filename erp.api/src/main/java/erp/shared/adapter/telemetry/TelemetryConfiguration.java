package erp.shared.adapter.telemetry;

import io.micrometer.observation.ObservationPredicate;
import io.micrometer.observation.ObservationRegistry;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import net.ttddyy.observation.tracing.DataSourceBaseContext;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.server.observation.ServerRequestObservationContext;

/** Only when there is somebody to send traces and metrics to. */
@Configuration(proxyBeanMethods = false)
@Profile("telemetry")
class TelemetryConfiguration {

    /**
     * A trace starts with a request or with a job that has something to do. A question to the
     * database alone is a job that only looks, and the health is asked for every few seconds.
     */
    @Bean
    ObservationPredicate wholeWork(ObjectProvider<ObservationRegistry> registry) {
        return (_, context) ->
                switch (context) {
                    case ServerRequestObservationContext request ->
                            !request.getCarrier().getRequestURI().startsWith("/actuator");
                    case DataSourceBaseContext _ ->
                            registry.getObject().getCurrentObservation() != null;
                    default -> true;
                };
    }

    @Bean
    static BeanPostProcessor hiddenErrors() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String name) {
                return bean instanceof SpanExporter exporter ? new HiddenErrors(exporter) : bean;
            }
        };
    }
}
