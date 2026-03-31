package com.securemail.sync.mapper;

import com.securemail.sync.api.model.SyncHistoryDTO;
import com.securemail.sync.domain.SyncLog;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Mapper(componentModel = "spring")
public interface SyncMapper {

    @Mapping(source = "foundCount", target = "found")
    SyncHistoryDTO toDto(SyncLog syncLog);

    default OffsetDateTime map(LocalDateTime value) {
        return value == null ? null : value.atOffset(ZoneOffset.UTC);
    }
}
