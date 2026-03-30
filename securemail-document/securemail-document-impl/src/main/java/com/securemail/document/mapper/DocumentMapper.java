package com.securemail.document.mapper;

import com.securemail.document.api.model.DocumentDTO;
import com.securemail.document.domain.Document;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Mapper(componentModel = "spring")
public interface DocumentMapper {

    @Mapping(source = "originalFilename", target = "filename")
    DocumentDTO toDto(Document document);

    default OffsetDateTime map(LocalDateTime value) {
        return value == null ? null : value.atOffset(ZoneOffset.UTC);
    }
}
