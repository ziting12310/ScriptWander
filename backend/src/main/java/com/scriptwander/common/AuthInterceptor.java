package com.scriptwander.common;

import com.scriptwander.entity.User;
import com.scriptwander.mapper.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.regex.Pattern;

/**
 * 登录态与角色校验。
 * 公开只读接口（作品 / 点位 / 路线列表与详情）允许匿名访问，但若携带 token 会解析出当前用户，
 * 以便返回"本人是否已打卡"等个性化标记。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final Pattern ROUTE_DETAIL = Pattern.compile("^/api/routes/\\d+$");
    private static final Pattern ROUTE_PROGRESS = Pattern.compile("^/api/routes/\\d+/progress$");

    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;

    public AuthInterceptor(JwtUtil jwtUtil, UserMapper userMapper) {
        this.jwtUtil = jwtUtil;
        this.userMapper = userMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String uri = request.getRequestURI();
        String method = request.getMethod();

        String token = extractToken(request);
        if (token != null) {
            try {
                Long userId = jwtUtil.parseUserId(token);
                User user = userMapper.selectById(userId);
                if (user != null && user.getStatus() != null && user.getStatus() == 1) {
                    UserContext.set(new LoginUser(user.getId(), user.getUsername(), user.getRole(), user.getStatus()));
                }
            } catch (Exception ignored) {
                // token 无效时按未登录处理，由后续鉴权决定是否拦截
            }
        }

        if (isPublicApi(uri, method)) {
            return true;
        }

        LoginUser current = UserContext.get();
        if (current == null) {
            throw BizException.unauthorized("未登录或登录已过期");
        }
        if (uri.startsWith("/api/admin") && !current.isAdmin()) {
            throw BizException.forbidden("需要管理员权限");
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private boolean isPublicApi(String uri, String method) {
        // 注册 / 登录 / 登出无需登录态
        if (uri.startsWith("/api/auth/login") || uri.startsWith("/api/auth/register")
                || uri.startsWith("/api/auth/logout")) {
            return true;
        }
        return "GET".equalsIgnoreCase(method) && isPublicRead(uri);
    }

    private boolean isPublicRead(String uri) {
        if (uri.startsWith("/api/works")) {
            return true;
        }
        if (uri.startsWith("/api/locations")) {
            return true;
        }
        if ("/api/routes".equals(uri) || ROUTE_DETAIL.matcher(uri).matches()) {
            return true;
        }
        // 进度接口需要登录，避免误判为公开
        return false;
    }

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
