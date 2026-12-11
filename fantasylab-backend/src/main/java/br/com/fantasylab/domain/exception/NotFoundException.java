package br.com.fantasylab.domain.exception;

import java.util.Map;

public class NotFoundException extends BusinessException {

    public NotFoundException(String resource, Object id) {
        super(ErrorCode.NOT_FOUND, resource + " not found: " + id, Map.of("resource", resource, "id", String.valueOf(id)));
    }
}
