package com.mouli.reconapp.util;

import com.mouli.reconapp.entity.Empolyee;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Date;

@Component
public class JwtUtil {
    @Value("${SECRET}")
    private  String SECRET ;
    @Value("${ACCESS_EXP}")
    private long ACCESS_EXP ;// 15 min

    public String generateToken(Empolyee empolyee) {
        return Jwts.builder()
                .setSubject(empolyee.getEmail())
                .claim("role", empolyee.getRole().name())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + ACCESS_EXP))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes()), SignatureAlgorithm.HS256)
                .compact();
    }

    private Claims extractClaims(String token){
        return Jwts.parserBuilder().setSigningKey(SECRET.getBytes()).build().parseClaimsJwt(token).getBody();
    }

    public String extractEmail(String token){
        return extractClaims(token).getSubject();
    }

    public String extractRole(String token) {
        return extractClaims(token).get("role", String.class);
    }

    public boolean validateToken(String token) {
        try {
            extractClaims(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }



}
