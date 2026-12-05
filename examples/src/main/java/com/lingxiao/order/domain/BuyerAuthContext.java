package com.lingxiao.order.domain;

/**
 * 可信买家认证上下文端口 [SEC-06]。严禁从客户端请求体直接采信买家或租户标识。
 */
public interface BuyerAuthContext {

    /**
     * 获取当前请求已认证的买家身份。
     *
     * @return 已验证的租户与买家标识
     */
    AuthenticatedBuyer requireAuthenticatedBuyer();
}
