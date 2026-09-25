package com.example.device.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 窗口停办应急接管事件
 */
@Data
@TableName("t_emergency_event")
public class EmergencyEvent {

    /** 待启用：已创建尚未执行接管 */
    public static final String STATUS_DRAFT = "DRAFT";
    /** 进行中：已启用接管，尚未回切 */
    public static final String STATUS_ACTIVE = "ACTIVE";
    /** 已回切：回切完成，可能存在待确认的冲突项 */
    public static final String STATUS_ROLLED_BACK = "ROLLED_BACK";
    /** 已完成：全部处置结束（冲突已确认或无冲突），终态不可再操作 */
    public static final String STATUS_COMPLETED = "COMPLETED";

    @TableId(type = IdType.AUTO)
    private Long id;

    private String eventName;

    private Long suspendedGroupId;

    /** 事件创建时冻结的停办分组名称，历史不依赖后来变化的分组 */
    private String suspendedGroupName;

    private Long backupGroupId;

    /** 事件创建时冻结的备用分组名称 */
    private String backupGroupName;

    private String reason;

    private String operator;

    private String status;

    private Integer conflictConfirmed;

    private Integer takenCount;

    private Integer notTakenCount;

    private Integer restoredCount;

    private Integer conflictCount;

    private LocalDateTime activatedAt;

    private LocalDateTime rolledBackAt;

    private LocalDateTime completedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private List<EmergencyEventDevice> devices;
}
