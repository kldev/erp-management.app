package erp.shared.adapter.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.Test;

class HiddenErrorsTest {

    private final List<SpanData> sent = new ArrayList<>();

    @Test
    void sendsTheKindOfAnErrorWithoutTheDataItQuotes() {
        var processor = SimpleSpanProcessor.create(new HiddenErrors(new Kept()));
        try (var tracers = SdkTracerProvider.builder().addSpanProcessor(processor).build()) {
            var span = tracers.get("test").spanBuilder("call").startSpan();
            span.recordException(new IllegalStateException("Key (email)=(ewa@example.com) exists"));
            span.setStatus(StatusCode.ERROR, "Key (email)=(ewa@example.com) exists");
            span.end();
        }

        assertThat(sent).hasSize(1);
        var span = sent.getFirst();
        assertThat(span.getStatus().getStatusCode()).isEqualTo(StatusCode.ERROR);
        assertThat(span.getStatus().getDescription()).isEmpty();
        assertThat(span.getEvents()).hasSize(1);
        var error = span.getEvents().getFirst().getAttributes().asMap();
        assertThat(error.values()).singleElement().isEqualTo(IllegalStateException.class.getName());
    }

    private final class Kept implements SpanExporter {

        @Override
        public CompletableResultCode export(Collection<SpanData> spans) {
            sent.addAll(spans);
            return CompletableResultCode.ofSuccess();
        }

        @Override
        public CompletableResultCode flush() {
            return CompletableResultCode.ofSuccess();
        }

        @Override
        public CompletableResultCode shutdown() {
            return CompletableResultCode.ofSuccess();
        }
    }
}
