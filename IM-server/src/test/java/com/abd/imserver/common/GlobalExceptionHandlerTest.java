package com.abd.imserver.common;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.core.MethodParameter;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.lang.reflect.Method;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleBusinessExceptionUsesBusinessStatus() {
        ResponseEntity<Map<String, Object>> response = handler.handleBusinessException(new BusinessException(HttpStatus.BAD_REQUEST, "bad"));

        assertEquals(400, response.getStatusCodeValue());
        assertEquals("bad", response.getBody().get("message"));
    }

    @Test
    void handleValidationExceptionUsesFirstFieldError() throws Exception {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new DummyBody(), "dummyBody");
        bindingResult.addError(new FieldError("dummyBody", "field", "参数错误"));
        Method method = DummyController.class.getDeclaredMethod("submit", DummyBody.class);
        MethodParameter parameter = new MethodParameter(method, 0);
        MethodArgumentNotValidException exception = new MethodArgumentNotValidException(parameter, bindingResult);

        ResponseEntity<Map<String, Object>> response = handler.handleValidationException(exception);

        assertEquals(400, response.getStatusCodeValue());
        assertEquals("参数错误", response.getBody().get("message"));
    }

    @Test
    void handleExceptionReturnsInternalServerError() {
        ResponseEntity<Map<String, Object>> response = handler.handleException(new RuntimeException("boom"));

        assertEquals(500, response.getStatusCodeValue());
        assertEquals("服务器内部错误", response.getBody().get("message"));
    }

    @Test
    void handleMaxUploadSizeExceededExceptionReturnsFriendlyMessage() {
        ResponseEntity<Map<String, Object>> response = handler.handleMaxUploadSizeExceededException(
                new MaxUploadSizeExceededException(200L * 1024 * 1024)
        );

        assertEquals(400, response.getStatusCodeValue());
        assertEquals("上传文件过大，请控制在 200MB 以内", response.getBody().get("message"));
    }

    private static class DummyController {
        public void submit(DummyBody body) {
        }
    }

    private static class DummyBody {
        private String field;

        public String getField() {
            return field;
        }

        public void setField(String field) {
            this.field = field;
        }
    }
}
