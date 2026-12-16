package org.example.springboot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.example.springboot.entity.CrisisInterventionRecord;

/**
 * 危机干预记录数据访问层
 */
@Mapper
public interface CrisisInterventionRecordMapper extends BaseMapper<CrisisInterventionRecord> {
}
