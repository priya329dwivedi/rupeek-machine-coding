package com.maidbooking.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.stream.Collectors;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs the real Spring app over HTTP: onboard -> search -> book (recurring) -> pay one visit ->
 * cancel one visit -> cancel the series, plus how errors map to status codes.
 * Uses the real clock, so all dates are 10+ days ahead. Each test uses its own locality.
 */
@SpringBootTest
@AutoConfigureMockMvc
class MaidBookingApiTest {

    private static final LocalDate DAY_1 = LocalDate.now().plusDays(10);
    private static final String ALL_DAYS = "[\"MONDAY\",\"TUESDAY\",\"WEDNESDAY\",\"THURSDAY\",\"FRIDAY\",\"SATURDAY\",\"SUNDAY\"]";

    @Autowired
    private MockMvc mvc;

    private String locality;
    private String maidId;

    @BeforeEach
    void onboardMaidWorkingEveryDay() throws Exception {
        locality = "Area-" + System.nanoTime();
        String windows = Arrays.stream(DayOfWeek.values())
                .map(day -> "{\"day\":\"%s\",\"start\":\"08:00\",\"end\":\"18:00\"}".formatted(day))
                .collect(Collectors.joining(","));
        maidId = idOf(postJson("/maids", """
                {"name":"Sunita","locality":"%s","gender":"FEMALE","rating":4.8,
                 "services":["CLEANING","COOKING"],"pricePerHour":250,"availability":[%s]}
                """.formatted(locality, windows)).andExpect(status().isCreated()));
    }

    @Test
    void fullFlowSearchBookPayAndCancel() throws Exception {
        search(DAY_1).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].priceForSlot.amount").value(500.0));   // 2h x 250

        // Recurring every day 10:00-12:00 for 3 days -> 3 visits
        String booking = recurring(DAY_1, DAY_1.plusDays(2)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.occurrences", hasSize(3)))
                .andReturn().getResponse().getContentAsString();
        String bookingId = JsonPath.read(booking, "$.id");
        String visitId = JsonPath.read(booking, "$.occurrences[0].id");
        String visitDate = JsonPath.read(booking, "$.occurrences[0].slot.date");

        search(LocalDate.parse(visitDate)).andExpect(jsonPath("$", hasSize(0)));   // maid now busy

        postJson("/bookings/" + bookingId + "/occurrences/" + visitId + "/payments",
                "{\"method\":\"UPI\",\"instrument\":\"c1@okbank\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUCCESS"));

        mvc.perform(post("/bookings/" + bookingId + "/occurrences/" + visitId + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRefund.amount").value(500.0));        // paid, 10 days ahead
        search(LocalDate.parse(visitDate)).andExpect(jsonPath("$", hasSize(1)));   // freed

        mvc.perform(post("/bookings/" + bookingId + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cancelledVisits", hasSize(2)))              // the 2 remaining
                .andExpect(jsonPath("$.totalRefund.amount").value(0.0));           // unpaid
        mvc.perform(post("/bookings/" + bookingId + "/cancel")).andExpect(status().isConflict());
    }

    @Test
    void clashingRecurringBookingReturns409WithTheClashingSlot() throws Exception {
        postJson("/bookings", """
                {"type":"SCHEDULED","customerId":"c1","maidId":"%s","service":"CLEANING","hours":1,
                 "date":"%s","start":"11:00"}
                """.formatted(maidId, DAY_1.plusDays(1))).andExpect(status().isCreated());

        recurring(DAY_1, DAY_1.plusDays(2))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.unavailableSlots", hasSize(1)))
                .andExpect(jsonPath("$.unavailableSlots[0].date").value(DAY_1.plusDays(1).toString()));
    }

    @Test
    void invalidInputReturns400() throws Exception {
        postJson("/bookings", "{\"type\":\"SCHEDULED\",\"customerId\":\"c1\",\"maidId\":\"%s\",\"service\":\"CLEANING\",\"hours\":1}"
                .formatted(maidId)).andExpect(status().isBadRequest());                     // no date/start
        postJson("/maids", "{\"name\":\"\"}").andExpect(status().isBadRequest());
        mvc.perform(get("/maids/search").param("locality", locality).param("service", "CLEANING")
                .param("date", DAY_1.toString()).param("start", "09:30").param("hours", "1"))
                .andExpect(status().isBadRequest());                                         // not on the hour
    }

    @Test
    void unknownIdsReturn404() throws Exception {
        mvc.perform(get("/maids/nope")).andExpect(status().isNotFound());
        mvc.perform(get("/bookings/nope")).andExpect(status().isNotFound());
        mvc.perform(post("/bookings/nope/cancel")).andExpect(status().isNotFound());
    }

    private ResultActions search(LocalDate date) throws Exception {
        return mvc.perform(get("/maids/search").param("locality", locality).param("service", "CLEANING")
                .param("date", date.toString()).param("start", "10:00").param("hours", "2"));
    }

    private ResultActions recurring(LocalDate from, LocalDate to) throws Exception {
        return postJson("/bookings", """
                {"type":"RECURRING","customerId":"c1","maidId":"%s","service":"CLEANING","hours":2,
                 "start":"10:00","daysOfWeek":%s,"fromDate":"%s","toDate":"%s"}
                """.formatted(maidId, ALL_DAYS, from, to));
    }

    private ResultActions postJson(String url, String body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String idOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }
}
