package com.easydata.sqlguard;

import com.easydata.common.ResultCode;
import com.easydata.exception.BusinessException;

/**
 * SQL 只读安全网关拦截异常
 *
 * @author wzq
 * @date 2026-12-20
 */
public class SqlBlockedException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public SqlBlockedException(String message) {
        super(ResultCode.FORBIDDEN.getCode(), message);
    }
}
