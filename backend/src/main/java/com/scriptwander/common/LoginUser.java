package com.scriptwander.common;

/**
 * 当前登录用户快照（线程内传递）
 */
public record LoginUser(Long id, String username, String role, Integer status) {

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
