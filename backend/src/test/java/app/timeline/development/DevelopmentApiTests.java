package app.timeline.development;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import app.timeline.TestcontainersConfiguration;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Follows the example in SPEC.md. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DevelopmentApiTests {

	private static final LocalDate FIRST = LocalDate.now().minusDays(3);

	@Autowired
	MockMvc mvc;

	@Test
	void combinesSymptomsAndHabitsButNotRegimens() throws Exception {
		assertThat(line()).isEqualTo("[]");

		create("regimen-entries", """
				{"occurredAt": "%sT09:00",
				 "intakes": [{"name": "Med A", "unit": "mg", "clock": "08:00", "dose": 50}]}
				""".formatted(FIRST.minusDays(5)));
		assertThat(line()).isEqualTo("[]");

		create("symptom-entries", """
				{"date": "%s", "changes": [
				 {"symptomId": 1, "change": "STARTED_EXISTING", "startSeverity": "MODERATE"},
				 {"symptomId": 2, "change": "STARTED_EXISTING", "startSeverity": "MODERATE"},
				 {"symptomId": 3, "change": "STARTED_EXISTING", "startSeverity": "MILD"}]}
				""".formatted(FIRST));
		create("habit-entries", """
				{"date": "%s", "checks": [{"habitId": 1, "done": true}, {"habitId": 2, "done": true}]}
				""".formatted(FIRST));
		int worse = create("symptom-entries", """
				{"date": "%s", "changes": [{"symptomId": 1, "change": "SLIGHTLY_WORSE"},
				 {"symptomId": 2, "change": "NOTICEABLY_WORSE"}, {"symptomId": 3, "change": "SLIGHTLY_WORSE"}]}
				""".formatted(FIRST.plusDays(2)));
		create("habit-entries", """
				{"date": "%s", "checks": [{"habitId": 1, "done": false}, {"habitId": 2, "done": false}]}
				""".formatted(FIRST.plusDays(2)));

		mvc.perform(get("/api/development"))
			.andExpect(jsonPath("$.length()").value(ChronoUnit.DAYS.between(FIRST, LocalDate.now()) + 1))
			.andExpect(jsonPath("$[0].date").value(FIRST.toString()))
			.andExpect(jsonPath("$[0].total").value(0))
			.andExpect(jsonPath("$[1].symptoms").isEmpty())
			.andExpect(jsonPath("$[2].symptoms").value(-4))
			.andExpect(jsonPath("$[2].habits").value(-2))
			.andExpect(jsonPath("$[2].total").value(-6))
			.andExpect(jsonPath("$[3].total").value(-6));

		String before = line();
		create("regimen-entries", """
				{"occurredAt": "%sT09:00", "intakes": []}
				""".formatted(FIRST.plusDays(1)));
		assertThat(line()).isEqualTo(before);

		mvc.perform(delete("/api/symptom-entries/" + worse)).andExpect(status().isNoContent());
		mvc.perform(get("/api/development")).andExpect(jsonPath("$[3].total").value(-2));
	}

	private String line() throws Exception {
		return mvc.perform(get("/api/development")).andReturn().getResponse().getContentAsString();
	}

	private int create(String path, String body) throws Exception {
		String created = mvc.perform(post("/api/" + path).contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(created, "$.id");
	}

}
