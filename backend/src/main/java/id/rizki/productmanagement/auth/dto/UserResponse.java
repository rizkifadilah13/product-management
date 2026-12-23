package id.rizki.productmanagement.auth.dto;

import id.rizki.productmanagement.auth.entity.AppUser;

public record UserResponse(Integer id, String email) {

    public static UserResponse from(AppUser user) {
        return new UserResponse(user.getId(), user.getEmail());
    }
}
