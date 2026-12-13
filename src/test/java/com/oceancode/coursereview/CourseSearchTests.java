package com.oceancode.coursereview;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Runs against the course data that DataLoader seeds into the in-memory database
@SpringBootTest
@AutoConfigureMockMvc
class CourseSearchTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void capsPageSize() throws Exception {
        assertThat(search("size=5000").get("content")).hasSize(100);
    }

    @Test
    void toleratesOutOfRangePaging() throws Exception {
        assertThat(search("size=0&page=-1").get("content")).hasSize(1);
    }

    @Test
    void pagesThroughDepartment() throws Exception {
        assertPagesCoverEveryCourseOnce("departmentCode=COMP&sortBy=rating_desc");
    }

    @Test
    void pagesThroughDepartmentWithQuery() throws Exception {
        assertPagesCoverEveryCourseOnce("departmentCode=COMP&query=4&sortBy=courseNumber_desc");
    }

    @Test
    void sortsDepartmentByCourseNumberDescending() throws Exception {
        JsonNode courses = search("departmentCode=COMP&sortBy=courseNumber_desc").get("content");
        assertThat(courses.get(0).get("courseNumber").asInt())
                .isGreaterThan(courses.get(courses.size() - 1).get("courseNumber").asInt());
    }

    private void assertPagesCoverEveryCourseOnce(String params) throws Exception {
        JsonNode first = search(params + "&size=10");
        int total = first.get("totalElements").asInt();
        int pages = first.get("totalPages").asInt();
        assertThat(pages).isGreaterThan(1);

        Set<String> ids = new HashSet<>();
        int returned = 0;
        for (int page = 0; page < pages; page++) {
            JsonNode courses = search(params + "&size=10&page=" + page).get("content");
            assertThat(courses.size()).isBetween(1, 10);
            for (JsonNode course : courses) {
                assertThat(course.get("department").get("departmentCode").asText()).isEqualTo("COMP");
                ids.add(course.get("id").asText());
                returned++;
            }
        }
        assertThat(returned).isEqualTo(total);
        assertThat(ids).hasSize(total);
    }

    private JsonNode search(String params) throws Exception {
        String body = mockMvc.perform(get("/api/courses/search?" + params))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }
}
