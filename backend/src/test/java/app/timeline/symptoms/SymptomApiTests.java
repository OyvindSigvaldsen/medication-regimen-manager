package app.timeline.symptoms;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SymptomApiTests {

	@Autowired
	MockMvc mvc;

	@Test
	void createsEditsAndDeletesAnEntry() throws Exception {
		mvc.perform(post("/api/regimen-entries").contentType(MediaType.APPLICATION_JSON).content("""
				{"occurredAt": "2026-03-04T09:00",
				 "intakes": [{"name": "Med A", "unit": "mg", "clock": "08:00", "dose": 50}]}
				""")).andExpect(status().isCreated());
		int id = create("2026-03-04", "STARTED_EXISTING");

		mvc.perform(get("/api/timeline"))
			.andExpect(jsonPath("$", hasSize(2)))
			.andExpect(jsonPath("$[0].type").value("SYMPTOM"))
			.andExpect(jsonPath("$[0].occurredAt").value("2026-03-04T00:00"))
			.andExpect(jsonPath("$[0].changes[0].symptom.groupShortName").value("DEP"))
			.andExpect(jsonPath("$[0].changes[0].after").value("MODERATE"))
			.andExpect(jsonPath("$[0].counts[0].started").value(1))
			.andExpect(jsonPath("$[1].type").value("REGIMEN"));
		mvc.perform(get("/api/active-symptoms").param("date", "2026-03-04"))
			.andExpect(jsonPath("$[0].severity").value("MODERATE"))
			.andExpect(jsonPath("$[0].lastDate").value("2026-03-04"))
			.andExpect(jsonPath("$[0].number").doesNotExist());

		mvc.perform(put("/api/symptom-entries/" + id).contentType(MediaType.APPLICATION_JSON)
			.content(entry("2026-03-04", "STARTED_NEW"))).andExpect(status().isNoContent());
		mvc.perform(get("/api/symptom-entries").param("date", "2026-03-04"))
			.andExpect(jsonPath("$.first").value(true))
			.andExpect(jsonPath("$.entry.counts[0].plus").value(1));

		mvc.perform(delete("/api/symptom-entries/" + id)).andExpect(status().isNoContent());
		mvc.perform(delete("/api/symptom-entries/" + id)).andExpect(status().isNotFound());
	}

	@Test
	void addsAndDeletesAnOwnSymptom() throws Exception {
		String created = mvc
			.perform(post("/api/symptoms").contentType(MediaType.APPLICATION_JSON)
				.content("{\"groupId\": 3, \"name\": \"Itching\"}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.predefined").value(false))
			.andReturn()
			.getResponse()
			.getContentAsString();
		mvc.perform(delete("/api/symptoms/" + JsonPath.<Integer>read(created, "$.id")))
			.andExpect(status().isNoContent());
	}

	@Test
	void explainsWhatIsWrong() throws Exception {
		mvc.perform(post("/api/symptom-entries").contentType(MediaType.APPLICATION_JSON)
			.content(entry("2026-03-04", "REMISSION")))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.detail").value("Low mood is not being tracked on this date."));
	}

	private int create(String date, String change) throws Exception {
		String body = mvc
			.perform(post("/api/symptom-entries").contentType(MediaType.APPLICATION_JSON).content(entry(date, change)))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(body, "$.id");
	}

	private String entry(String date, String change) throws Exception {
		String groups = mvc.perform(get("/api/symptom-groups")).andReturn().getResponse().getContentAsString();
		int lowMood = JsonPath.read(groups, "$[0].symptoms[0].id");
		return """
				{"date": "%s", "changes": [{"symptomId": %d, "change": "%s", "startSeverity": "MODERATE"}]}
				""".formatted(date, lowMood, change);
	}

}
