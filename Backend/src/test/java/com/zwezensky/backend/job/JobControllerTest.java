package com.zwezensky.backend.job;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

    @Test
    void listsSavedJobs() throws Exception {
        mockMvc.perform(get("/api/jobs/saved")).andExpect(status().isOk());

        verify(jobResultsService).listSavedJobs();
    }

    @Test
    void savesAndUnsavesAJob() throws Exception {
        mockMvc.perform(put("/api/jobs/42/saved")).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/jobs/42/saved")).andExpect(status().isNoContent());

        verify(jobResultsService).setSaved(42, true);
        verify(jobResultsService).setSaved(42, false);
    }

    @Test
    void answersNotFoundWhenSavingAnUnknownJob() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND)).when(jobResultsService).setSaved(99, true);

        mockMvc.perform(put("/api/jobs/99/saved")).andExpect(status().isNotFound());
    }

    @Test
    void setsANote() throws Exception {
        mockMvc.perform(put("/api/jobs/42/notes").contentType(MediaType.APPLICATION_JSON).content("{\"notes\": \"Talked to Dana\"}"))
                .andExpect(status().isNoContent());

        verify(jobResultsService).setNotes(42, "Talked to Dana");
    }

    @Test
    void rejectsNotesOverTheLimit() throws Exception {
        String tooLong = "x".repeat(Job.NOTES_MAX_LENGTH + 1);

        mockMvc.perform(put("/api/jobs/42/notes").contentType(MediaType.APPLICATION_JSON).content("{\"notes\": \"" + tooLong + "\"}"))
                .andExpect(status().isBadRequest());

        verify(jobResultsService, never()).setNotes(anyLong(), any());
    }
}
