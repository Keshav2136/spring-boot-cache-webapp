package com.keshav.cache;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc
class WebControllerTest {
    @Autowired MockMvc mvc;

    @Test void homeRendersDashboard() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
           .andExpect(content().string(containsString("Cache")))
           .andExpect(content().string(containsString("Store a value")));
    }
    @Test void formPutLookupAndApiStillWork() throws Exception {
        mvc.perform(post("/cache").param("key", "web-ui-key").param("value", "web-ui-value").param("ttlSeconds", "300"))
           .andExpect(status().is3xxRedirection());
        mvc.perform(get("/").param("lookupKey", "web-ui-key")).andExpect(status().isOk())
           .andExpect(content().string(containsString("web-ui-value")));
        mvc.perform(get("/api/cache/web-ui-key")).andExpect(status().isOk())
           .andExpect(content().string(containsString("web-ui-value")));
        mvc.perform(get("/healthz")).andExpect(status().isOk());
    }
}
