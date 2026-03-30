package com.securemail.auth.mapper;

import com.securemail.auth.api.model.UserDTO;
import com.securemail.auth.domain.User;
import com.securemail.auth.domain.RoleEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.LinkedHashSet;
import java.util.Set;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "roles", expression = "java(mapRoles(user.getRoles()))")
    UserDTO toDto(User user);

    default Set<String> mapRoles(Set<RoleEntity> roles) {
        return roles.stream().map(RoleEntity::getName)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
    }
}
