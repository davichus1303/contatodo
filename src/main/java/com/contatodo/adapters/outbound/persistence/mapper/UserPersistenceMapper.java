package com.contatodo.adapters.outbound.persistence.mapper;

import com.contatodo.adapters.outbound.persistence.document.UserDocument;
import com.contatodo.domain.entities.User;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Mapper between {@link User} domain entities and MongoDB user documents.
 */
@Component
public class UserPersistenceMapper implements PersistenceMapper<UserDocument, User> {

    /**
     * Maps a user entity to a user document.
     *
     * @param user User entity.
     * @return User document.
     */
    public UserDocument toDocument(User user) {
        UserDocument document = new UserDocument();
        document.setId(user.getId());
        document.setUserName(user.getUserName());
        document.setEmail(user.getEmail());
        document.setPassword(user.getPassword());
        document.setName(user.getName());
        document.setPhoneNumber(user.getPhoneNumber());
        document.setRoleId(user.getRoleId());
        document.setCompanyOid(user.getCompanyOid());
        document.setBranchOid(user.getBranchOid());
        document.setByUserOid(user.getByUserOid());
        document.setActive(user.isActive());
        document.setIsDeleted(user.isDelete());
        document.setCreatedDate(user.getCreatedDate());
        document.setUpdatedDate(user.getUpdatedDate());
        document.setUpdatedByUserOid(user.getUpdatedByUserOid());
        document.setFirstLogin(user.isFirstLogin());
        return document;
    }

    /**
     * Maps a user document to a user entity.
     *
     * @param document User document.
     * @return User entity.
     */
    public User toEntity(UserDocument document) {
        return User.builder()
                .id(document.getId())
                .userName(document.getUserName())
                .email(document.getEmail())
                .password(document.getPassword())
                .name(document.getName())
                .phoneNumber(document.getPhoneNumber())
                .roleId(document.getRoleId())
                .companyOid(document.getCompanyOid())
                .branchOid(document.getBranchOid())
                .byUserOid(document.getByUserOid())
                .isActive(document.isActive())
                .isDelete(document.getIsDeleted())
                .createdDate(document.getCreatedDate())
                .updatedDate(document.getUpdatedDate())
                .updatedByUserOid(document.getUpdatedByUserOid())
                .isFirstLogin(document.isFirstLogin())
                .build();
    }
}