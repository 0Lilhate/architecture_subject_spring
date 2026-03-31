package com.securemail.email.mapper;

import com.securemail.email.api.model.EmailTaskDTO;
import com.securemail.email.domain.EmailTask;
import org.mapstruct.Mapper;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Mapper(componentModel = "spring")
public interface EmailTaskMapper {
    EmailTaskDTO toDto(EmailTask task);

    default OffsetDateTime map(LocalDateTime value) {
        return value == null ? null : value.atOffset(ZoneOffset.UTC);
    }
}
