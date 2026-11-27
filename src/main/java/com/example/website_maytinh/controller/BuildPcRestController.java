package com.example.website_maytinh.controller;

import com.example.website_maytinh.dto.BuildPcDto.*;
import com.example.website_maytinh.service.BuildPcService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/build-pc")
@RequiredArgsConstructor
public class BuildPcRestController {
    private final BuildPcService service;
    @GetMapping("/products")
    public List<Component> products(@RequestParam(required=false) Integer categoryId) {
        return service.catalog().stream().filter(c->categoryId==null||categoryId.equals(c.categoryId())).toList();
    }
    @PostMapping("/candidates")
    public List<Candidate> candidates(@RequestParam Integer categoryId,@RequestBody Request request) {
        return service.candidates(categoryId,request);
    }
    @GetMapping("/recommendation")
    public ResponseEntity<Quote> recommend(@RequestParam java.math.BigDecimal budget,
                                          @RequestParam(required = false) List<Long> previous) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(service.recommend(budget, previous == null ? List.of() : previous));
    }

    @PostMapping("/quote")
    public Quote quote(@RequestBody Request request) { return service.quote(request); }
    @PostMapping("/export/excel")
    public ResponseEntity<byte[]> excel(@RequestBody Request request) throws java.io.IOException {
        Quote q=service.quote(request);
        if(q.lines().isEmpty() || q.hasErrors()) throw new IllegalArgumentException("Cấu hình trống hoặc có lỗi cần xử lý.");
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\"Bao_gia_PC.xlsx\"")
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .body(com.example.website_maytinh.service.BuildPcExcel.write(q));
    }
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String,String>> invalid(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("message",e.getMessage()));
    }
}
