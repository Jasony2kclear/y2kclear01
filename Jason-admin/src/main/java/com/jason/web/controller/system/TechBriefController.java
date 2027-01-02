package com.jason.web.controller.system;

import java.time.LocalDate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.jason.common.core.domain.AjaxResult;
import com.jason.system.service.TechBriefService;

@RestController
public class TechBriefController
{
    private final TechBriefService service;

    public TechBriefController(TechBriefService service)
    {
        this.service = service;
    }

    @PreAuthorize("@ss.hasPermi('brief:daily:list')")
    @GetMapping("/brief/daily")
    public AjaxResult daily(@RequestParam("day") LocalDate day)
    {
        return AjaxResult.success(service.daily(day));
    }
}
