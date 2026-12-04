package com.eldercare.backend.administration.shared;

import static com.eldercare.backend.administration.shared.SharedTestKinds.OTHER_TRACK;
import static com.eldercare.backend.administration.shared.SharedTestKinds.TRACK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eldercare.backend.administration.shared.SharedTestKinds.Attributes;
import com.eldercare.backend.administration.shared.api.StatusHistoryApi;
import com.eldercare.backend.administration.shared.api.dto.HistoryEntry;
import com.eldercare.backend.administration.shared.api.dto.HistoryKind;
import com.eldercare.backend.administration.shared.api.dto.HistoryRow;
import com.eldercare.backend.common.Reason;
import com.eldercare.backend.common.error.ConditionNotMetException;
import com.eldercare.backend.support.TestUsers;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/** Hợp đồng của {@link StatusHistoryApi} (module-interfaces 000 mục 1.8), chạy trên bản thật và bản giả. */
public interface StatusHistoryApiContract {

    StatusHistoryApi history();

    <R> R tx(Supplier<R> work);

    Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    private static HistoryEntry<Attributes> entry(HistoryKind kind, String value, Instant startsAt, String uniqueKey) {
        return new HistoryEntry<>(
                kind,
                null,
                value,
                null,
                startsAt,
                "CHANGE",
                7L,
                false,
                new Reason("lý do"),
                "APPROVAL_REQUEST",
                3L,
                new Attributes("đỏ", 1),
                null,
                uniqueKey);
    }

    @Test
    default void points_areListedInOrder_withDetails() {
        long entity = TestUsers.nextId();
        tx(() -> history().add(TRACK, entity, entry(HistoryKind.POINT, "B", T0.plus(1, ChronoUnit.DAYS), null)));
        tx(() -> history().add(TRACK, entity, entry(HistoryKind.POINT, "A", T0, null)));

        assertThat(tx(() -> history().list(TRACK, entity)))
                .extracting(HistoryRow::value)
                .containsExactly("A", "B");
        HistoryRow<Attributes> first = tx(() -> history().list(TRACK, entity)).getFirst();
        assertThat(first.details()).isEqualTo(new Attributes("đỏ", 1));
        assertThat(first.reason()).isEqualTo("lý do");
        assertThat(first.basisId()).isEqualTo(3L);
        assertThat(first.endsAt()).isNull();
        // Thuộc tính khác của cùng đối tượng là lịch sử riêng
        assertThat(tx(() -> history().list(OTHER_TRACK, entity))).isEmpty();
    }

    @Test
    default void period_onlyOneOpen_closeOnce() {
        long entity = TestUsers.nextId();
        tx(() -> history().add(TRACK, entity, entry(HistoryKind.PERIOD, "A", T0, null)));

        assertThatThrownBy(() -> tx(() -> history()
                        .add(TRACK, entity, entry(HistoryKind.PERIOD, "B", T0.plus(1, ChronoUnit.DAYS), null))))
                .isInstanceOf(ConditionNotMetException.class);

        Instant end = T0.plus(2, ChronoUnit.DAYS);
        assertThat(tx(() -> history().closeOpen(TRACK, entity, end)))
                .hasValueSatisfying(row -> assertThat(row.endsAt()).isEqualTo(end));
        assertThat(tx(() -> history().open(TRACK, entity))).isEmpty();
        assertThat(tx(() -> history().closeOpen(TRACK, entity, end))).isEmpty();

        tx(() -> history().add(TRACK, entity, entry(HistoryKind.PERIOD, "B", end, null)));
        assertThat(tx(() -> history().open(TRACK, entity)))
                .hasValueSatisfying(row -> assertThat(row.value()).isEqualTo("B"));
    }

    /** Đọc nhiều đối tượng một lần (đo 2026-12-02: {@code GET /staff} 189 lần đọc người phụ trách, mỗi ca một lần). */
    @Test
    default void listMany_sameAsListPerEntity_entityWithoutRowsHasNoKey() {
        long first = TestUsers.nextId(), second = TestUsers.nextId(), empty = TestUsers.nextId();
        tx(() -> history().add(TRACK, first, entry(HistoryKind.POINT, "B", T0.plus(1, ChronoUnit.DAYS), null)));
        tx(() -> history().add(TRACK, first, entry(HistoryKind.POINT, "A", T0, null)));
        tx(() -> history().add(TRACK, second, entry(HistoryKind.POINT, "C", T0, null)));

        var rows = tx(() -> history().listMany(TRACK, List.of(first, second, empty)));

        assertThat(rows).containsOnlyKeys(first, second);
        assertThat(rows.get(first)).isEqualTo(tx(() -> history().list(TRACK, first)));
        assertThat(rows.get(second)).extracting(HistoryRow::value).containsExactly("C");
        assertThat(tx(() -> history().listMany(TRACK, List.of()))).isEmpty();
    }
}
