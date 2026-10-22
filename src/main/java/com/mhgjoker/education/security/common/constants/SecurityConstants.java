package com.mhgjoker.education.security.common.constants;

public final class SecurityConstants {

    public static final String ROLE_CLAIMS = "role";

    public static final String ROLE_ADMIN = "ADMIN";

    public static final String ROLE_STUDENT = "STUDENT";

    public static final String ROLE_TEACHER = "TEACHER";

    public static final long ACCESS_TOKEN_EXPIRATION_SECONDS = 60 * 15L;

    public static final long REFRESH_TOKEN_EXPIRATION_SECONDS = 60 * 60 * 24 * 7L;

    public static final String TOKEN_TYPE_CLAIM = "token_type";

    public static final String ACCESS_TOKEN_TYPE = "access";

    public static final String REFRESH_TOKEN_TYPE = "refresh";

    public static final String TOKEN_HEADER = "Authorization";

    public static final String TOKEN_PREFIX = "Bearer";

    public static final String[] SYSTEM_WHITELIST = {
            "/api/auth/**",
            "/api/health"
    };

    private SecurityConstants() {

    }
}
