package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.ArchivePreviewSnapshot;
import org.apache.ibatis.annotations.Mapper;

/**
 * 归档前 100 行预览快照 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface ArchivePreviewSnapshotMapper extends BaseMapper<ArchivePreviewSnapshot> {
}
