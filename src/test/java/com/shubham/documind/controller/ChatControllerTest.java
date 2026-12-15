package com.shubham.documind.controller;

import com.shubham.documind.dto.ChatResponse;
import com.shubham.documind.dto.SourceChunk;
import com.shubham.documind.service.RagChatService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatController.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RagChatService ragChatService;

    @Test
    void returnsAnswerWithSources() throws Exception {
        when(ragChatService.ask(eq("What is the leave policy?"), any()))
                .thenReturn(new ChatResponse("24 days per year", "generative",
                        List.of(new SourceChunk("hr.pdf", "24 days of paid leave", 0.82)), 120));

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"What is the leave policy?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("24 days per year"))
                .andExpect(jsonPath("$.sources[0].fileName").value("hr.pdf"));
    }

    @Test
    void blankQuestionIsRejected() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"  \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void topKOutOfRangeIsRejected() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"hi\",\"topK\":50}"))
                .andExpect(status().isBadRequest());
    }
}
