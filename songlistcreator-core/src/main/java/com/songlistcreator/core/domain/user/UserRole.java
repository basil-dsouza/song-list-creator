package com.songlistcreator.core.domain.user;

public enum UserRole {
    ANONYMOUS,
    VIEWER,
    EDITOR,
    ADMIN;

    public boolean isAuthenticated() {
        return this != ANONYMOUS;
    }

    public boolean isEditorOrAbove() {
        return this == EDITOR || this == ADMIN;
    }

    public boolean isAdmin() {
        return this == ADMIN;
    }
}
