package com.example.virtualthreads;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(VirtualThreadController.class)
class VirtualThreadControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private VirtualThreadService service;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void getThreadInfo_returnsThreadDetails() throws Exception {
        when(service.currentThreadInfo())
                .thenReturn(new VirtualThreadService.ThreadInfo("virtual-thread-1", true, 42L));

        mockMvc.perform(get("/api/virtual-threads/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.virtual").value(true))
                .andExpect(jsonPath("$.name").value("virtual-thread-1"))
                .andExpect(jsonPath("$.id").value(42));
    }

    @Test
    void getSingleThread_returnsVirtualThreadInfo() throws Exception {
        when(service.runSingleVirtualThread())
                .thenReturn(new VirtualThreadService.ThreadInfo("my-virtual-thread", true, 99L));

        mockMvc.perform(get("/api/virtual-threads/single"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.virtual").value(true))
                .andExpect(jsonPath("$.name").value("my-virtual-thread"));
    }

    @Test
    void getBenchmark_returnsBothResults() throws Exception {
        when(service.runManyVirtualThreads(anyInt()))
                .thenReturn(new VirtualThreadService.BenchmarkResult("virtual", 500, 120L));
        when(service.runManyPlatformThreads(anyInt()))
                .thenReturn(new VirtualThreadService.BenchmarkResult("platform", 500, 800L));

        mockMvc.perform(get("/api/virtual-threads/benchmark?count=500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskCount").value(500))
                .andExpect(jsonPath("$.virtualThreads.durationMs").value(120))
                .andExpect(jsonPath("$.platformThreads.durationMs").value(800));
    }

    @Test
    void postConcurrent_returnsResults() throws Exception {
        List<String> tasks = List.of("A", "B", "C");
        List<String> results = List.of("Result[A] on vt-1 (virtual=true)",
                "Result[B] on vt-2 (virtual=true)",
                "Result[C] on vt-3 (virtual=true)");

        when(service.fetchConcurrently(anyList())).thenReturn(results);

        mockMvc.perform(post("/api/virtual-threads/concurrent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(tasks)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0]").value("Result[A] on vt-1 (virtual=true)"));
    }
}
