package erp.auth.global.util;

import java.security.SecureRandom;

public class TempPasswordGenerator {

    public static String generate() {// 비밀번호 자동생성
        SecureRandom random = new SecureRandom();
        String letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
        String digits = "0123456789";
        String all = letters + digits;
        StringBuilder sb = new StringBuilder();
        sb.append(digits.charAt(random.nextInt(digits.length())));
        sb.append(letters.charAt(random.nextInt(letters.length())));
        for (int i = 0; i < 8; i++) {
            sb.append(all.charAt(random.nextInt(all.length())));
        }
        return sb.toString();
    }
}
