package com.ruoyi.mall.common;

/**
 * H5 商城业务异常。
 * 由 ruoyi-framework 的 GlobalExceptionHandler 统一捕获，转成 AjaxResult.error(msg)
 * （HTTP 200 + code != 200，遵循 RuoYi 约定）。
 */
public class MallException extends RuntimeException
{
    private static final long serialVersionUID = 1L;

    public MallException(String message)
    {
        super(message);
    }

    public MallException(String message, Throwable cause)
    {
        super(message, cause);
    }
}
