package erp.audit.adapter.web;

import static erp.shared.adapter.web.ApiDescription.addCodes;
import static erp.shared.adapter.web.ApiDescription.property;
import static erp.shared.adapter.web.ApiDescription.reference;

import erp.audit.domain.ChangeAction;
import erp.audit.domain.RecordType;
import erp.audit.domain.SessionState;
import java.util.Arrays;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Adds what the description cannot learn from types: which texts are codes. */
@Configuration
class AuditApiDescription {

    @Bean
    OpenApiCustomizer describeAudit() {
        return api -> {
            addCodes(
                    api,
                    "RecordType",
                    Arrays.stream(RecordType.values()).map(RecordType::code).toList());
            addCodes(
                    api,
                    "ChangeAction",
                    Arrays.stream(ChangeAction.values()).map(ChangeAction::code).toList());
            addCodes(
                    api,
                    "SessionState",
                    Arrays.stream(SessionState.values()).map(SessionState::code).toList());
            property(api, "ChangeResponse", "record", reference("RecordType"));
            property(api, "ChangeResponse", "action", reference("ChangeAction"));
            property(api, "SignInResponse", "state", reference("SessionState"));
        };
    }
}
