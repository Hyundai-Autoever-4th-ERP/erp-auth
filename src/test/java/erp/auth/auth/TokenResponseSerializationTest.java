package erp.auth.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import erp.auth.auth.dto.RefreshResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * RT는 쿠키로만 내려가고 응답 바디(JSON)에는 노출되면 안 된다(@JsonIgnore 검증).
 */
class TokenResponseSerializationTest {

    @Test
    @DisplayName("RefreshResponse 직렬화 시 refreshToken은 바디에 포함되지 않는다")
    void refreshResponse_hidesRefreshTokenInBody() throws Exception {
        String json = new ObjectMapper()
                .writeValueAsString(new RefreshResponse("AT-xxx", "RT-secret"));

        System.out.println("[EVIDENCE] body json = " + json);
        assertThat(json).contains("accessToken");
        assertThat(json).doesNotContain("refreshToken");
        assertThat(json).doesNotContain("RT-secret");
    }
}
