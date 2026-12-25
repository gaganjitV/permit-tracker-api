package com.permittracker;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Starts the app for a test and gives short ways to send requests. */
@SpringBootTest(properties = "app.demo-password=demo")
@AutoConfigureMockMvc
abstract class ApiTestBase {

    static final String ANA = "ana@example.com";
    static final String BEN = "ben@example.com";
    static final String CLERK = "clerk@example.com";

    @Autowired
    MockMvc api;

    String createAs(String email) throws Exception {
        String json = api.perform(post("/applications").with(httpBasic(email, "demo"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"applicantName": "Test Person", "type": "BUILDING_PERMIT"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.id");
    }

    ResultActions move(String id, String status, String email) throws Exception {
        return api.perform(patch("/applications/" + id + "/status").with(httpBasic(email, "demo"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"" + status + "\"}"));
    }

    ResultActions addNote(String id, String text, String email) throws Exception {
        return api.perform(post("/applications/" + id + "/notes").with(httpBasic(email, "demo"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\": \"" + text + "\"}"));
    }

    ResultActions getAs(String path, String email) throws Exception {
        return api.perform(get(path).with(httpBasic(email, "demo")));
    }
}
