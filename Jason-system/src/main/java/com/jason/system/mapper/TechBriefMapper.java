package com.jason.system.mapper;

import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.jason.system.domain.TechBrief;

public interface TechBriefMapper
{
    void save(@Param("list") List<TechBrief> items);

    List<TechBrief> daily(@Param("day") LocalDate day);
}
