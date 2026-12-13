package com.hotelbooking.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs the real Spring app (all beans wired) and drives it over HTTP:
 * add -> search -> book -> pay -> cancel, plus how errors map to status codes.
 * Each test creates its own property in a unique city, so tests don't affect each other.
 */
@SpringBootTest
@AutoConfigureMockMvc
class HotelBookingApiTest {

    private static final String CHECK_IN = LocalDate.now().plusDays(10).toString();
    private static final String CHECK_OUT = LocalDate.now().plusDays(12).toString();

    @Autowired
    private MockMvc mvc;

    private String city;
    private String propertyId;
    private String roomTypeId;

    @BeforeEach
    void addPropertyWithOneSuite() throws Exception {
        city = "City-" + System.nanoTime();
        String ownerId = idOf(postJson("/owners", "{\"name\":\"Taj Group\"}").andExpect(status().isCreated()));

        String property = postJson("/owners/" + ownerId + "/properties", """
                {"name":"Taj","city":"%s","starRating":5,"amenities":["WIFI"],
                 "roomTypes":[{"name":"Suite","maxGuests":2,"pricePerNight":5000,"totalRooms":1}]}
                """.formatted(city))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        propertyId = JsonPath.read(property, "$.id");
        roomTypeId = JsonPath.read(property, "$.roomTypes[0].id");
    }

    @Test
    void fullFlowAddSearchBookPayCancel() throws Exception {
        search().andExpect(jsonPath("$[0].rooms[0].roomsLeft").value(1))
                .andExpect(jsonPath("$[0].rooms[0].totalPrice.amount").value(10000.0));

        String bookingId = idOf(book().andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT")));

        search().andExpect(jsonPath("$", hasSize(0)));   // the only room is now held

        postJson("/bookings/" + bookingId + "/payments", "{\"method\":\"UPI\",\"instrument\":\"guest@okbank\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUCCESS"));
        mvc.perform(get("/bookings/" + bookingId))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        mvc.perform(post("/bookings/" + bookingId + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.refundAmount.amount").value(10000.0));

        search().andExpect(jsonPath("$[0].rooms[0].roomsLeft").value(1));   // room is back
    }

    @Test
    void doubleBookingReturns409() throws Exception {
        book().andExpect(status().isCreated());

        book().andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void payingTwiceReturns409() throws Exception {
        String bookingId = idOf(book());
        String card = "{\"method\":\"CARD\",\"instrument\":\"4111111111111111\"}";

        postJson("/bookings/" + bookingId + "/payments", card).andExpect(status().isCreated());
        postJson("/bookings/" + bookingId + "/payments", card).andExpect(status().isConflict());
    }

    @Test
    void invalidInputReturns400() throws Exception {
        postJson("/bookings", "{\"guestId\":\"g\"}").andExpect(status().isBadRequest());
        postJson("/bookings/" + idOf(book()) + "/payments", "{\"method\":\"CARD\",\"instrument\":\"12\"}")
                .andExpect(status().isBadRequest());
        mvc.perform(get("/properties/search").param("city", city).param("guests", "1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownIdsReturn404() throws Exception {
        mvc.perform(get("/bookings/nope")).andExpect(status().isNotFound());
        mvc.perform(get("/properties/nope")).andExpect(status().isNotFound());
        postJson("/owners/nope/properties", """
                {"name":"X","city":"Y","starRating":3,
                 "roomTypes":[{"name":"S","maxGuests":1,"pricePerNight":100,"totalRooms":1}]}
                """).andExpect(status().isNotFound());
    }

    private ResultActions search() throws Exception {
        return mvc.perform(get("/properties/search")
                .param("city", city).param("checkIn", CHECK_IN).param("checkOut", CHECK_OUT).param("guests", "2"));
    }

    private ResultActions book() throws Exception {
        return postJson("/bookings", """
                {"guestId":"g1","propertyId":"%s","roomTypeId":"%s","checkIn":"%s","checkOut":"%s","guests":2}
                """.formatted(propertyId, roomTypeId, CHECK_IN, CHECK_OUT));
    }

    private ResultActions postJson(String url, String body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String idOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }
}
