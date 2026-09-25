package com.example.device.common;

/**
 * 应急接管相关常量：事件状态、逐台结果、台账变更类型。
 */
public final class EmergencyConstants {

    private EmergencyConstants() {
    }

    // ====== 事件状态 ======
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_CONFIRMING = "CONFIRMING";
    public static final String STATUS_COMPLETED = "COMPLETED";

    // ====== 逐台设备结果 ======
    public static final String RESULT_NOT_TAKEOVER = "NOT_TAKEOVER";
    public static final String RESULT_TAKEOVER = "TAKEOVER";
    public static final String RESULT_RESTORED = "RESTORED";
    public static final String RESULT_CONFLICT = "CONFLICT";

    // ====== 台账变更类型 ======
    public static final String TYPE_NORMAL = "NORMAL";
    public static final String TYPE_EMERGENCY_TAKEOVER = "EMERGENCY_TAKEOVER";
    public static final String TYPE_EMERGENCY_ROLLBACK = "EMERGENCY_ROLLBACK";
    public static final String TYPE_MANUAL_EVENT = "MANUAL_EVENT";

    /** 设备处于应急接管中（事件 ACTIVE 且设备仍归属于该事件） */
    public static final String DEVICE_EMERGENCY_TAKEN_OVER = "TAKEN_OVER";
    /** 设备所属事件回切时出现冲突，等待工作人员确认“保留人工调整” */
    public static final String DEVICE_EMERGENCY_CONFLICT_PENDING = "CONFLICT_PENDING";

    /** 需要人工二次确认的业务码（前端据此弹出确认框） */
    public static final int CODE_NEED_CONFIRM = 4091;
}
