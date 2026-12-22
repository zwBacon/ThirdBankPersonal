import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * @author zw
 * @version 1.0
 * Create by 2026/7/24 08:57
 */

public class TestMain {

    public static void main(String[] args) {
        System.out.println(new BCryptPasswordEncoder().encode("T9xKp2Qr7YmN4XjW6Rz"));
    }

}
