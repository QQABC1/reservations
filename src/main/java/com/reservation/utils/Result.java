package com.reservation.utils;

/**
 * 统一返回结果工具类
 */
public class Result<T> {
    private String message;
    private T data;
    private Integer code;//成功为1

    // 成功响应构造函数
    public Result(String message, T data, Integer code) {
        this.message = message;
        this.data = data;
        this.code = code;
    }

    // 默认构造函数
    public Result() {}

    // 成功响应静态方法
    public static <T> Result<T> success(String message, T data) {
        Result<T> result = new Result<>();
        result.message = message;
        result.data = data;
        result.code = 200 ;
        return result;
    }
    //不返回数据成功响应
    public static <T> Result<T> success(String message) {
        return success(message, null);
    }

    // 错误响应静态方法
    public static <T> Result<T> error(String message) {
        Result<T> result = new Result<>();
        result.message = message;
        result.code = 500;
        return result;
    }

    public static <T> Result<T> error(String message, Integer code) {
        Result<T> result = new Result<>();
        result.message = message;
        result.code = code;
        return result;
    }

    // Getter和Setter方法
    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    public Integer getCode() {
        return code;
    }

    public void setCode(Integer code) {
        this.code = code;
    }
}
    