package com.zwezensky.backend.job;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(JobController.class)
class JobControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JobResultsService jobResultsService;

    @Test
    void defaultsToSevenDays() throws Exception {
        when(jobResultsService.listRecentJobs(7)).thenReturn(List.of());

        mockMvc.perform(get("/api/jobs")).andExpect(status().isOk());

        verify(jobResultsService).listRecentJobs(7);
    }

    @Test
    void passesTheRequestedWindow() throws Exception {
        mockMvc.perform(get("/api/jobs").param("days", "30")).andExpect(status().isOk());

        verify(jobResultsService).listRecentJobs(30);
    }

    @Test
    void rejectsWindowsOutsideOneToThirtyDays() throws Exception {
        mockMvc.perform(get("/api/jobs").param("days", "0")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/jobs").param("days", "31")).andExpect(status().isBadRequest());

        verify(jobResultsService, never()).listRecentJobs(anyInt());
    }
}
