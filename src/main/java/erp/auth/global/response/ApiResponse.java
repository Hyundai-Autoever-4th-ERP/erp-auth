package erp.auth.global.response;

import erp.auth.global.error.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ApiResponse<T> {
    private boolean success;
    private T data;
    private ErrorBody error;


    // 성공 응답 생성 메서드
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, null);
    }

    // 실패 응답 생성 메서드
    public static <T> ApiResponse<Void> error(ErrorCode code) {
        return new ApiResponse<>(false, null,
                new ErrorBody(code.name(), code.getMessage()));
    }

    @Getter
    @AllArgsConstructor
    public static class ErrorBody {
        private String code;     // "WAREHOUSE_NOT_FOUND"
        private String message;
    }
}


