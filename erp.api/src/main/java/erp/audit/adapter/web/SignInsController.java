package erp.audit.adapter.web;

import erp.audit.application.History;
import erp.audit.domain.DayRange;
import erp.shared.adapter.web.Problems;
import erp.shared.adapter.web.RequirePermission;
import erp.shared.adapter.web.TotalResponse;
import erp.shared.application.Chunk;
import erp.shared.domain.Checks;
import erp.shared.domain.Permission;
import erp.shared.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/audit/sign-ins")
@Tag(name = "audit")
class SignInsController {

    record SignInResponse(
            @Schema(description = "Identifier of the person") UUID personId,
            @Schema(description = "Current name of the person") String personName,
            @Schema(description = "When the session began") Instant signedInAt,
            @Schema(description = "When the session was last used") Instant lastUsedAt,
            @Schema(
                            description = "When somebody ended the session. Null when nobody did",
                            nullable = true)
                    Instant endedAt,
            @Schema(description = "Whether the session still works") String state) {

        static SignInResponse of(History.SignIn signIn) {
            return new SignInResponse(
                    signIn.personId(),
                    signIn.personName(),
                    signIn.signedInAt(),
                    signIn.lastUsedAt(),
                    signIn.endedAt(),
                    signIn.state().code());
        }
    }

    private final History history;

    SignInsController(History history) {
        this.history = history;
    }

    @GetMapping
    @RequirePermission(Permission.AUDIT_READ)
    @Operation(
            summary = "List sign-ins",
            description =
                    "Only successful ones, because the others are not recorded. A page from the newest one and the information whether there is another one, without the total.")
    ResponseEntity<Chunk<SignInResponse>> listSignIns(
            @Parameter(description = "Only sign-ins of this person") @RequestParam(required = false)
                    UUID personId,
            @Parameter(description = "First day, in Poland") @RequestParam(required = false)
                    LocalDate from,
            @Parameter(description = "Last day, in Poland, which also counts")
                    @RequestParam(required = false)
                    LocalDate to,
            @Parameter(description = "Page, counted from 0")
                    @RequestParam(defaultValue = "0")
                    @Min(0)
                    @Max(10_000)
                    int page,
            @Parameter(description = "Sign-ins on a page")
                    @RequestParam(defaultValue = "20")
                    @Min(1)
                    @Max(100)
                    int size) {
        return Problems.respond(
                filter(personId, from, to),
                filter ->
                        ResponseEntity.ok(
                                history.signIns(filter, page, size).map(SignInResponse::of)));
    }

    @GetMapping("/count")
    @RequirePermission(Permission.AUDIT_READ)
    @Operation(summary = "Count sign-ins", description = TotalResponse.DESCRIPTION)
    ResponseEntity<TotalResponse> countSignIns(
            @Parameter(description = "Only sign-ins of this person") @RequestParam(required = false)
                    UUID personId,
            @Parameter(description = "First day, in Poland") @RequestParam(required = false)
                    LocalDate from,
            @Parameter(description = "Last day, in Poland, which also counts")
                    @RequestParam(required = false)
                    LocalDate to) {
        return Problems.respond(
                filter(personId, from, to),
                filter -> ResponseEntity.ok(new TotalResponse(history.countSignIns(filter))));
    }

    private static Result<History.SignInFilter> filter(
            UUID personId, LocalDate from, LocalDate to) {
        var checks = new Checks();
        var filter = new History.SignInFilter(personId, DayRange.check(checks, from, to));
        return checks.failed() ? checks.refused() : Result.ok(filter);
    }
}
