package com.easydata.vo;

import java.io.Serializable;
import java.util.List;

/**
 * 我的消息列表包装视图对象（对齐前端 { records }）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class MyMessagesVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 消息记录列表 */
    private List<UserNoticeVO> records;

    public MyMessagesVO() {
    }

    public MyMessagesVO(List<UserNoticeVO> records) {
        this.records = records;
    }

    public List<UserNoticeVO> getRecords() {
        return records;
    }

    public void setRecords(List<UserNoticeVO> records) {
        this.records = records;
    }
}
