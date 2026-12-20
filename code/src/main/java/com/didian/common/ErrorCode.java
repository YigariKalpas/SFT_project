package com.didian.common;

/**
 * 错误码（与 03 §2.7.1、04 附录 B 对齐）。
 * 处理器按码映射 HTTP 状态：1001→401、1002→403、1101→400、1003/3003→429、5000→500，其余业务失败→200。
 */
public final class ErrorCode {
    private ErrorCode() {}
    public static final int NOT_LOGIN = 1001;
    public static final int NO_PERMISSION = 1002;
    /** 登录失败次数过多（5 次锁 10 分钟，HTTP 429；CN-030） */
    public static final int LOGIN_LOCKED = 1003;
    public static final int BAD_PARAM = 1101;
    public static final int WAYBILL_NOT_PICKABLE = 1102;
    public static final int STATE_NOT_ALLOWED = 2002;
    public static final int RIDER_CAPACITY_FULL = 2003;
    public static final int DISPATCH_INVALID = 2004;
    public static final int ACK_TIMEOUT = 2005;
    public static final int RIDER_NOT_APPROVED = 2101;
    public static final int SLOT_OCCUPIED = 3001;
    public static final int PICKUP_CODE_WRONG = 3002;
    public static final int PICKUP_TRY_LIMIT = 3003;
    public static final int DUP_SETTLEMENT = 4001;
    public static final int DAY_CAPPED = 4101;
    public static final int SYSTEM_ERROR = 5000;
}
