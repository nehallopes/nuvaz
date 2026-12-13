
package com.nuvaz.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.nuvaz.dto.LiveJob;
import com.nuvaz.service.LiveJobService;

@RestController
@RequestMapping("/api/jobs/live")
@CrossOrigin(origins = "http://localhost:5173")
public class LiveJobController {

    private final LiveJobService liveJobService;

    public LiveJobController(LiveJobService liveJobService) {
        this.liveJobService = liveJobService;
    }

    @GetMapping
    public Page<LiveJob> getLiveJobs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));

        Pageable pageable = PageRequest.of(
                safePage,
                safeSize,
                Sort.by(Sort.Direction.DESC, "id")
        );

        return liveJobService.getLiveJobs(pageable);
    }
}
