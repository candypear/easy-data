package com.easydata.vo;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 可退回目标节点视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class WfReturnTargetVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String nodeId;
    private String nodeName;
    private String nodeType;
    private Integer roundNo;
    private String lastHandlerName;
    private LocalDateTime lastHandleTime;

    public WfReturnTargetVO() {
    }

    public WfReturnTargetVO(String nodeId, String nodeName, String nodeType,
                            Integer roundNo, String lastHandlerName, LocalDateTime lastHandleTime) {
        this.nodeId = nodeId;
        this.nodeName = nodeName;
        this.nodeType = nodeType;
        this.roundNo = roundNo;
        this.lastHandlerName = lastHandlerName;
        this.lastHandleTime = lastHandleTime;
    }

    public String getNodeId() {
        return nodeId;
    }

    public void setNodeId(String nodeId) {
        this.nodeId = nodeId;
    }

    public String getNodeName() {
        return nodeName;
    }

    public void setNodeName(String nodeName) {
        this.nodeName = nodeName;
    }

    public String getNodeType() {
        return nodeType;
    }

    public void setNodeType(String nodeType) {
        this.nodeType = nodeType;
    }

    public Integer getRoundNo() {
        return roundNo;
    }

    public void setRoundNo(Integer roundNo) {
        this.roundNo = roundNo;
    }

    public String getLastHandlerName() {
        return lastHandlerName;
    }

    public void setLastHandlerName(String lastHandlerName) {
        this.lastHandlerName = lastHandlerName;
    }

    public LocalDateTime getLastHandleTime() {
        return lastHandleTime;
    }

    public void setLastHandleTime(LocalDateTime lastHandleTime) {
        this.lastHandleTime = lastHandleTime;
    }
}
