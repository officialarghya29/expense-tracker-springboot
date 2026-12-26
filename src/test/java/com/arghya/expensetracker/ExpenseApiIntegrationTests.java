package com.arghya.expensetracker;

import com.arghya.expensetracker.repository.ExpenseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ExpenseApiIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ExpenseRepository expenseRepository;

    @BeforeEach
    void cleanDatabase() {
        expenseRepository.deleteAll();
    }

    private static final String FOOD = """
            {"title":"Team lunch","amount":1250.50,"category":"Food","date":"2026-12-18"}
            """;

    @Test
    void createReturns201WithLocationAndGeneratedId() throws Exception {
        mockMvc.perform(post("/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(FOOD))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/expenses/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("Team lunch"))
                .andExpect(jsonPath("$.amount").value(1250.50))
                .andExpect(jsonPath("$.date").value("2026-12-18"));
    }

    @Test
    void listIsOrderedByNewestDateFirst() throws Exception {
        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Old\",\"amount\":10,\"category\":\"Food\",\"date\":\"2026-01-05\"}"));
        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"New\",\"amount\":20,\"category\":\"Fun\",\"date\":\"2026-12-01\"}"));

        mockMvc.perform(get("/expenses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].title").value("New"))
                .andExpect(jsonPath("$[1].title").value("Old"));
    }

    @Test
    void singleExpenseAndMissingExpense() throws Exception {
        String body = mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content(FOOD))
                .andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mockMvc.perform(get("/expenses/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Team lunch"));

        mockMvc.perform(get("/expenses/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Expense not found"));
    }

    @Test
    void updateKeepsIdentityAndRejectsMissingTarget() throws Exception {
        String body = mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content(FOOD))
                .andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mockMvc.perform(put("/expenses/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Team dinner\",\"amount\":900,\"category\":\"Food\",\"date\":\"2026-12-19\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Team dinner"))
                .andExpect(jsonPath("$.amount").value(900.0));

        mockMvc.perform(put("/expenses/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(FOOD))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteReturns204Then404() throws Exception {
        String body = mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content(FOOD))
                .andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mockMvc.perform(delete("/expenses/" + id)).andExpect(status().isNoContent());
        mockMvc.perform(delete("/expenses/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void validationRejectsBadPayloads() throws Exception {
        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\" \",\"amount\":-5,\"category\":\"\",\"date\":\"2026-12-18\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.amount").exists())
                .andExpect(jsonPath("$.errors.category").exists());

        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Bad date\",\"amount\":10,\"category\":\"Food\",\"date\":\"18-12-2026\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Malformed request body"));
    }

    @Test
    void filtersAndSummaryUseStoredData() throws Exception {
        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Groceries\",\"amount\":400,\"category\":\"Food\",\"date\":\"2026-12-02\"}"));
        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Train\",\"amount\":100,\"category\":\"Transport\",\"date\":\"2026-12-09\"}"));
        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Lunch\",\"amount\":200,\"category\":\"Food\",\"date\":\"2026-11-20\"}"));

        mockMvc.perform(get("/expenses").param("category", "food"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/expenses").param("from", "2026-12-01").param("to", "2026-12-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/expenses/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(3))
                .andExpect(jsonPath("$.total").value(700.0))
                .andExpect(jsonPath("$.average").value(233.33))
                .andExpect(jsonPath("$.topCategory").value("Food"))
                .andExpect(jsonPath("$.byCategory", hasSize(2)))
                .andExpect(jsonPath("$.byMonth", hasSize(2)))
                .andExpect(jsonPath("$.byMonth[0].month").value("2026-11"))
                .andExpect(jsonPath("$.byMonth[1].month").value("2026-12"));
    }

    @Test
    void summaryOfEmptyDatabaseIsSafe() throws Exception {
        mockMvc.perform(get("/expenses/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(0))
                .andExpect(jsonPath("$.total").value(0.0))
                .andExpect(jsonPath("$.byCategory", hasSize(0)));
    }

    @Test
    void dashboardPageRenders() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(containsString("Expense Tracker")));
    }

    @Test
    void openApiDocumentIsServed() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/expenses']").exists());
    }

    @Test
    void filtersCombineCategoryAndDateRange() throws Exception {
        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"December food\",\"amount\":300,\"category\":\"Food\",\"date\":\"2026-12-05\"}"));
        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"November food\",\"amount\":150,\"category\":\"Food\",\"date\":\"2026-11-14\"}"));
        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"December travel\",\"amount\":500,\"category\":\"Travel\",\"date\":\"2026-12-20\"}"));

        mockMvc.perform(get("/expenses")
                        .param("category", "Food")
                        .param("from", "2026-12-01")
                        .param("to", "2026-12-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("December food"));
    }

    @Test
    void dateFiltersCanBeOpenEnded() throws Exception {
        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Old\",\"amount\":10,\"category\":\"Food\",\"date\":\"2026-01-05\"}"));
        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"New\",\"amount\":20,\"category\":\"Food\",\"date\":\"2026-12-05\"}"));

        mockMvc.perform(get("/expenses").param("from", "2026-06-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("New"));

        mockMvc.perform(get("/expenses").param("to", "2026-06-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Old"));
    }

    @Test
    void reversedDateRangeReturnsProblemDetail() throws Exception {
        mockMvc.perform(get("/expenses").param("from", "2026-12-31").param("to", "2026-12-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid date range"))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void blankCategoryIsIgnored() throws Exception {
        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Groceries\",\"amount\":400,\"category\":\"Food\",\"date\":\"2026-12-02\"}"));

        mockMvc.perform(get("/expenses").param("category", "  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void decimalAmountsStayExact() throws Exception {
        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Ten paise\",\"amount\":0.10,\"category\":\"Snack\",\"date\":\"2026-12-01\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(0.10));
        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Twenty paise\",\"amount\":0.20,\"category\":\"Snack\",\"date\":\"2026-12-01\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/expenses/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0.30))
                .andExpect(jsonPath("$.average").value(0.15));
    }

    @Test
    void decimalsBeyondTwoPlacesAreRejected() throws Exception {
        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Odd cents\",\"amount\":10.999,\"category\":\"Food\",\"date\":\"2026-12-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").exists());

        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Huge\",\"amount\":123456789012345,\"category\":\"Food\",\"date\":\"2026-12-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").exists());
    }

    @Test
    void everyFrameworkErrorUsesProblemDetail() throws Exception {
        mockMvc.perform(delete("/expenses"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Method not allowed"));

        mockMvc.perform(post("/expenses").contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.title").value("Unsupported media type"));

        mockMvc.perform(get("/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource not found"));

        mockMvc.perform(get("/expenses/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid parameter"));

        mockMvc.perform(get("/expenses").param("from", "not-a-date"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid parameter"));
    }

    @Test
    void problemDetailCarriesInstancePath() throws Exception {
        mockMvc.perform(get("/expenses/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.instance").value("/expenses/999999"));
    }
}
