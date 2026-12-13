package com.eldercare.backend.support.fake.care;

import com.eldercare.backend.care.api.spi.VitalSignPort;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

/** Fixture kết quả đồng bộ 007, không tự chấp nhận hay tính ngưỡng chỉ số. */
public class FakeVitalSigns implements VitalSignPort {
    private final FakeM04Switches switches;
    private final Map<Measurement, RecordingResult> results = new HashMap<>();
    private final List<Measurement> recordings = new ArrayList<>();
    private RecordingResult anyTask;

    public FakeVitalSigns(FakeM04Switches switches) {
        this.switches = switches;
    }

    public void result(Measurement input, RecordingResult result) {
        results.put(input, result);
    }

    /** Kết quả cho lần đo chưa đặt riêng (Ghi nhận phát sinh: mã công việc chỉ có trong lệnh). */
    public void resultForAnyTask(RecordingResult result) {
        anyTask = result;
    }

    @Override
    public RecordingResult record(
            long residentId,
            String vitalSignType,
            BigDecimal value,
            Map<String, BigDecimal> components,
            Instant measuredAt,
            long measuredById,
            long taskId,
            Optional<Instant> deviceAt) {
        switches.requireEnabled("007");
        var input = new Measurement(residentId, vitalSignType, value, measuredAt, measuredById, taskId, deviceAt);
        var result = results.getOrDefault(input, anyTask);
        if (result == null) throw new IllegalStateException("Chưa đặt kết quả giả cho lần đo");
        recordings.add(input);
        return result;
    }

    public List<Measurement> recordings() {
        return List.copyOf(recordings);
    }

    public void reset() {
        results.clear();
        anyTask = null;
        recordings.clear();
    }

    public record Measurement(
            long residentId,
            String vitalSignType,
            BigDecimal value,
            Instant measuredAt,
            long measuredById,
            long taskId,
            Optional<Instant> deviceAt) {}
}
