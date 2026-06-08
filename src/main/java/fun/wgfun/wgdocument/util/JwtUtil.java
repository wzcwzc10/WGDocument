package fun.wgfun.wgdocument.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import fun.wgfun.wgdocument.model.entity.User;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT工具类
 */
public class JwtUtil {

    /**
     * 密钥（至少32个字符，保证256位）
     */
    private static final String SECRET_KEY = "wgdocument_secret_key_2026_secure_jwt";

    /**
     * 生成签名密钥
     */
    private static SecretKey getSignKey() {
        return Keys.hmacShaKeyFor(SECRET_KEY.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 过期时间：24小时
     */
    private static final long EXPIRE_TIME = 24 * 60 * 60 * 1000;

    /**
     * 生成token
     * @param user 用户信息
     * @return token
     */
    public static String generateToken(User user) {
        Date expireDate = new Date(System.currentTimeMillis() + EXPIRE_TIME);

        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId());
        claims.put("userAccount", user.getUserAccount());
        claims.put("userRole", user.getUserRole());

        return Jwts.builder()
                .claims(claims)
                .expiration(expireDate)
                .signWith(getSignKey())
                .compact();
    }

    /**
     * 解析token
     * @param token token
     * @return Claims
     */
    public static Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getSignKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 从token中获取用户ID
     * @param token token
     * @return 用户ID
     */
    public static Long getUserIdFromToken(String token) {
        Claims claims = parseToken(token);
        return claims.get("userId", Long.class);
    }

    /**
     * 从token中获取用户账号
     * @param token token
     * @return 用户账号
     */
    public static String getUserAccountFromToken(String token) {
        Claims claims = parseToken(token);
        return claims.get("userAccount", String.class);
    }

    /**
     * 从token中获取用户角色
     * @param token token
     * @return 用户角色
     */
    public static Integer getUserRoleFromToken(String token) {
        Claims claims = parseToken(token);
        return claims.get("userRole", Integer.class);
    }

    /**
     * 验证token是否过期
     * @param token token
     * @return 是否过期
     */
    public static boolean isTokenExpired(String token) {
        Claims claims = parseToken(token);
        return claims.getExpiration().before(new Date());
    }

    /**
     * 验证token是否有效
     * @param token token
     * @return 是否有效
     */
    public static boolean validateToken(String token) {
        try {
            parseToken(token);
            return !isTokenExpired(token);
        } catch (Exception e) {
            return false;
        }
    }
}