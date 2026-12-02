package com.eldercare.backend.notification.internal.lookup.service;

import com.eldercare.backend.incident.api.SosOutsideApi;
import com.eldercare.backend.notification.api.spi.SourceRecordAccessPort;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Cài {@link SourceRecordAccessPort} cho nguồn "cụ bấm SOS khi không ở viện" của 007: hỏi 007 qua {@link SosOutsideApi}
 * (007 không phụ thuộc 009, tránh vòng phụ thuộc giữa hai module).
 */
@Component
class SosOutsideSourceAccess implements SourceRecordAccessPort {

    private final ObjectProvider<SosOutsideApi> sosOutside;

    SosOutsideSourceAccess(ObjectProvider<SosOutsideApi> sosOutside) {
        this.sosOutside = sosOutside;
    }

    @Override
    public String sourceRecordType() {
        return SosOutsideApi.SOURCE_TYPE;
    }

    @Override
    public boolean canOpen(String sourceRecordId) {
        SosOutsideApi api = sosOutside.getIfAvailable();
        return api != null && api.canOpen(sourceRecordId);
    }
}
