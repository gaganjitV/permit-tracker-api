package com.permittracker;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/**
 * Sends real requests through the whole app. The two subclasses run the same tests, once
 * with the in-memory storage and once with PostgreSQL, to prove both behave the same.
 */
abstract class ApiWorkflow extends ApiTestBase {

    @Test
    void anApplicationGoesFromDraftToApproved() throws Exception {
        String id = createAs(ANA);

        move(id, "SUBMITTED", ANA).andExpect(status().isOk());
        move(id, "IN_REVIEW", CLERK).andExpect(status().isOk());
        move(id, "NEEDS_INFO", CLERK).andExpect(status().isOk());
        move(id, "IN_REVIEW", CLERK).andExpect(status().isOk());
        move(id, "APPROVED", CLERK)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.decidedAt").isNotEmpty());

        getAs("/applications/" + id + "/history", ANA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0].to").value("SUBMITTED"))
                .andExpect(jsonPath("$[0].changedBy").value(ANA))
                .andExpect(jsonPath("$[4].to").value("APPROVED"))
                .andExpect(jsonPath("$[4].changedBy").value(CLERK));

        getAs("/reports/by-status", CLERK)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.APPROVED").value(greaterThanOrEqualTo(1)));
        getAs("/reports/processing-time", CLERK)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageSeconds").isNumber());
    }

    @Test
    void aForbiddenMoveIsAConflict() throws Exception {
        move(createAs(ANA), "APPROVED", CLERK)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("DRAFT to APPROVED")));
    }

    @Test
    void anApplicantCannotApproveTheirOwnApplication() throws Exception {
        String id = createAs(ANA);
        move(id, "SUBMITTED", ANA).andExpect(status().isOk());
        move(id, "APPROVED", ANA).andExpect(status().isForbidden());
    }

    @Test
    void applicantsSeeOnlyTheirOwn() throws Exception {
        String id = createAs(ANA);
        getAs("/applications/" + id, ANA).andExpect(status().isOk());
        getAs("/applications/" + id, BEN).andExpect(status().isNotFound());
        getAs("/applications", BEN).andExpect(status().isForbidden());
        getAs("/reports/by-status", BEN).andExpect(status().isForbidden());
    }

    @Test
    void staffCanFilterByStatus() throws Exception {
        String submitted = createAs(ANA);
        move(submitted, "SUBMITTED", ANA).andExpect(status().isOk());

        getAs("/applications?status=SUBMITTED", CLERK)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(hasItem(submitted)))
                .andExpect(jsonPath("$[?(@.status != 'SUBMITTED')]").isEmpty());
    }

    @Test
    void youMustLogIn() throws Exception {
        api.perform(get("/applications")).andExpect(status().isUnauthorized());
    }

    @Test
    void badInputIsRejectedWithTheFieldName() throws Exception {
        api.perform(post("/applications").with(httpBasic(ANA, "demo"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"applicantName": " ", "type": "EVENT_PERMIT"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.applicantName").exists());

        api.perform(post("/applications").with(httpBasic(ANA, "demo"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"applicantName": "Ana Lopez", "type": "SPACESHIP"}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void applicantsCanListTheirOwn() throws Exception {
        String anas = createAs(ANA);
        String bens = createAs(BEN);

        getAs("/applications/mine", ANA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(hasItem(anas)))
                .andExpect(jsonPath("$[*].id").value(not(hasItem(bens))))
                .andExpect(jsonPath("$[*].applicantEmail").value(everyItem(is(ANA))));
    }

    @Test
    void theWaitingListHasOnlyOpenApplications() throws Exception {
        String draft = createAs(ANA);
        String waiting = createAs(ANA);
        move(waiting, "SUBMITTED", ANA).andExpect(status().isOk());

        getAs("/applications/waiting", CLERK)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(hasItem(waiting)))
                .andExpect(jsonPath("$[*].id").value(not(hasItem(draft))));
        getAs("/applications/waiting", ANA).andExpect(status().isForbidden());
    }

    @Test
    void staffLeaveNotesThatTheOwnerCanRead() throws Exception {
        String id = createAs(ANA);

        addNote(id, "Missing the site drawing", CLERK)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.author").value(CLERK));
        addNote(id, "Drawing received", CLERK).andExpect(status().isCreated());
        addNote(id, "Please approve", ANA).andExpect(status().isForbidden());
        addNote(id, " ", CLERK).andExpect(status().isBadRequest());

        getAs("/applications/" + id + "/notes", ANA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].text").value(contains("Missing the site drawing", "Drawing received")));
        getAs("/applications/" + id + "/notes", BEN).andExpect(status().isNotFound());
    }

    @Test
    void theWebPageIsPublicButTheDataIsNot() throws Exception {
        api.perform(get("/index.html")).andExpect(status().isOk());
        api.perform(get("/js/app.js")).andExpect(status().isOk());
        api.perform(get("/me")).andExpect(status().isUnauthorized());
        api.perform(get("/applications/mine")).andExpect(status().isUnauthorized());
    }

    @Test
    void meSaysWhoIsLoggedIn() throws Exception {
        getAs("/me", ANA).andExpect(jsonPath("$.email").value(ANA)).andExpect(jsonPath("$.staff").value(false));
        getAs("/me", CLERK).andExpect(jsonPath("$.email").value(CLERK)).andExpect(jsonPath("$.staff").value(true));
    }

    @Test
    void movesDependOnTheStatusAndTheRole() throws Exception {
        String id = createAs(ANA);
        getAs("/applications/" + id + "/moves", ANA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(contains("SUBMITTED", "WITHDRAWN")));
        getAs("/applications/" + id + "/moves", CLERK).andExpect(jsonPath("$").isEmpty());
        getAs("/applications/" + id + "/moves", BEN).andExpect(status().isNotFound());

        move(id, "SUBMITTED", ANA).andExpect(status().isOk());
        getAs("/applications/" + id + "/moves", CLERK).andExpect(jsonPath("$").value(contains("IN_REVIEW")));
    }

    @Test
    void aDraftCanBeDeletedButASubmittedOneCannot() throws Exception {
        String draft = createAs(ANA);
        addNote(draft, "Remember the site drawing", CLERK).andExpect(status().isCreated());
        api.perform(delete("/applications/" + draft).with(httpBasic(BEN, "demo"))).andExpect(status().isNotFound());
        api.perform(delete("/applications/" + draft).with(httpBasic(CLERK, "demo"))).andExpect(status().isForbidden());
        api.perform(delete("/applications/" + draft).with(httpBasic(ANA, "demo"))).andExpect(status().isNoContent());
        getAs("/applications/" + draft, ANA).andExpect(status().isNotFound());

        String submitted = createAs(ANA);
        move(submitted, "SUBMITTED", ANA).andExpect(status().isOk());
        api.perform(delete("/applications/" + submitted).with(httpBasic(ANA, "demo"))).andExpect(status().isForbidden());
        getAs("/applications/" + submitted, ANA).andExpect(status().isOk());
    }

    @Test
    void reportsCountByTypeAndByClerk() throws Exception {
        String id = createAs(ANA);
        move(id, "SUBMITTED", ANA).andExpect(status().isOk());
        move(id, "IN_REVIEW", CLERK).andExpect(status().isOk());
        move(id, "DENIED", CLERK).andExpect(status().isOk());

        getAs("/reports/by-type", CLERK)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.BUILDING_PERMIT").value(greaterThanOrEqualTo(1)));
        getAs("/reports/by-clerk", CLERK)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].clerk").value(CLERK))
                .andExpect(jsonPath("$[0].decisions").value(greaterThanOrEqualTo(1)));
        getAs("/reports/by-type", ANA).andExpect(status().isForbidden());
    }
}
