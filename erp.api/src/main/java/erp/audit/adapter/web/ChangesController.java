package erp.audit.adapter.web;

import erp.audit.application.History;
import erp.audit.domain.DayRange;
import erp.audit.domain.RecordFilter;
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
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/audit/changes")
@Tag(name = "audit")
class ChangesController {

    record ChangeResponse(
            @Schema(description = "Identifier of the entry") String id,
            @Schema(description = "Kind of the record") String record,
            @Schema(description = "Identifier of the record. For a role the one of its account")
                    UUID recordId,
            @Schema(
                            description =
                                    "Current name or number. Null for a deleted record and for a draft of an invoice without a number",
                            nullable = true)
                    String recordName,
            @Schema(description = "False for a deleted record") boolean recordExists,
            @Schema(description = "What happened to the record") String action,
            @Schema(
                            description =
                                    "Only the fields that changed, or all of them for a created and a deleted record")
                    List<ChangedFieldResponse> changes,
            @Schema(description = "Current name of the person who did it") String personName,
            @Schema(description = "When it happened. The same for all entries of one operation")
                    Instant changedAt) {

        static ChangeResponse of(History.Change change) {
            return new ChangeResponse(
                    // A text, because JavaScript has no whole numbers that large.
                    Long.toString(change.id()),
                    change.record().code(),
                    change.recordId(),
                    change.recordName(),
                    change.recordExists(),
                    change.action().code(),
                    change.fields().stream().map(ChangedFieldResponse::of).toList(),
                    change.personName(),
                    change.changedAt());
        }
    }

    record ChangedFieldResponse(
            @Schema(description = "Name of the field in the history") String field,
            @Schema(
                            description =
                                    "Old value as a text. Null when it was empty or the record is new",
                            nullable = true)
                    String before,
            @Schema(
                            description =
                                    "New value as a text. Null when it is empty or the record is deleted",
                            nullable = true)
                    String after,
            @Schema(
                            description = "Current name of the record that the old value points at",
                            nullable = true)
                    String beforeName,
            @Schema(
                            description = "Current name of the record that the new value points at",
                            nullable = true)
                    String afterName) {

        static ChangedFieldResponse of(History.ChangedField field) {
            return new ChangedFieldResponse(
                    field.name(),
                    field.before(),
                    field.after(),
                    field.beforeName(),
                    field.afterName());
        }
    }

    private final History history;

    ChangesController(History history) {
        this.history = history;
    }

    @GetMapping
    @RequirePermission(Permission.AUDIT_READ)
    @Operation(
            summary = "List changes of records",
            description =
                    "A page from the newest one and the information whether there is another one, without the total.")
    ResponseEntity<Chunk<ChangeResponse>> listChanges(
            @Parameter(description = "Only records of this kind") @RequestParam(required = false)
                    String record,
            @Parameter(
                            description =
                                    "Only this record, also a deleted one. Needs its kind. An account comes with its roles")
                    @RequestParam(required = false)
                    UUID recordId,
            @Parameter(description = "Only changes made by this person")
                    @RequestParam(required = false)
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
            @Parameter(description = "Changes on a page")
                    @RequestParam(defaultValue = "20")
                    @Min(1)
                    @Max(100)
                    int size) {
        return Problems.respond(
                filter(record, recordId, personId, from, to),
                filter ->
                        ResponseEntity.ok(
                                history.changes(filter, page, size).map(ChangeResponse::of)));
    }

    @GetMapping("/count")
    @RequirePermission(Permission.AUDIT_READ)
    @Operation(summary = "Count changes of records", description = TotalResponse.DESCRIPTION)
    ResponseEntity<TotalResponse> countChanges(
            @Parameter(description = "Only records of this kind") @RequestParam(required = false)
                    String record,
            @Parameter(
                            description =
                                    "Only this record, also a deleted one. Needs its kind. An account comes with its roles")
                    @RequestParam(required = false)
                    UUID recordId,
            @Parameter(description = "Only changes made by this person")
                    @RequestParam(required = false)
                    UUID personId,
            @Parameter(description = "First day, in Poland") @RequestParam(required = false)
                    LocalDate from,
            @Parameter(description = "Last day, in Poland, which also counts")
                    @RequestParam(required = false)
                    LocalDate to) {
        return Problems.respond(
                filter(record, recordId, personId, from, to),
                filter -> ResponseEntity.ok(new TotalResponse(history.countChanges(filter))));
    }

    private static Result<History.ChangeFilter> filter(
            String record, UUID recordId, UUID personId, LocalDate from, LocalDate to) {
        var checks = new Checks();
        var filter =
                new History.ChangeFilter(
                        RecordFilter.check(checks, record, recordId),
                        personId,
                        DayRange.check(checks, from, to));
        return checks.failed() ? checks.refused() : Result.ok(filter);
    }
}
