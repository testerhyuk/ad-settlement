package io.github.hyuk.adsettlement.account.implement;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 비밀번호 암호화
 * - 같은 비밀번호도 매번 다른 값이 나오므로, 비교할 때는 matches()를 쓴다
 */
@Component
public class PasswordHasher {
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public String hash(String password) {
        return encoder.encode(password);
    }

    public boolean matches(String password, String passwordHash) {
        return encoder.matches(password, passwordHash);
    }
}
