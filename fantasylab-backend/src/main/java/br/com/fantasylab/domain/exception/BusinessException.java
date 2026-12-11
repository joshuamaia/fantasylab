package br.com.fantasylab.domain.exception;

import java.util.Map;

/** Violation of a business rule. Carries a stable code and optional parameters. */
public class BusinessException extends RuntimeException {

    private final ErrorCode code;
    private final Map<String, Object> params;

    public BusinessException(ErrorCode code, String message) {
        this(code, message, Map.of());
    }

    public BusinessException(ErrorCode code, String message, Map<String, Object> params) {
        super(message);
        this.code = code;
        this.params = params == null ? Map.of() : Map.copyOf(params);
    }

    public ErrorCode getCode() {
        return code;
    }

    public Map<String, Object> getParams() {
        return params;
    }
}
