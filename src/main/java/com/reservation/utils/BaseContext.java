package com.reservation.utils;

public class BaseContext {

    private static final ThreadLocal<Integer> threadLocal = new ThreadLocal<>();

    /**
     * 设置当前线程中的用户ID
     * @param id
     */
    public static void setCurrentId(Integer id) {
        threadLocal.set(id);
    }

    /**
     * 获取当前线程中的用户ID
     * @return
     */
    public static Integer getCurrentId() {
        return threadLocal.get();
    }

    /**
     * 移除当前线程中的用户ID
     */
    public static void removeCurrentId() {
        threadLocal.remove();
    }
}