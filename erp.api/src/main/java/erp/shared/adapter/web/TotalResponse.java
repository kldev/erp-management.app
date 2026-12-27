package erp.shared.adapter.web;

import io.swagger.v3.oas.annotations.media.Schema;

/** The size of a whole list, which the list itself leaves out. */
public record TotalResponse(@Schema(description = "Objects on all pages") long total) {

    public static final String DESCRIPTION =
            "The total that the list leaves out, for the same filters. Counted only when asked for.";
}
