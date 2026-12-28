package app.timeline.regimen;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.timeline.TestcontainersConfiguration;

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
class RegimenApiTests {

	private static final String REGIMEN = """
			{"occurredAt": "2026-01-01T09:00", "note": "Start",
			 "intakes": [{"name": "Med A", "unit": "mg", "clock": "08:00", "dose": 50}],
			 "notes": [{"medName": "Med A", "clockBefore": null, "clockAfter": null, "note": "Why"}]}
			""";

	@Autowired
	MockMvc mvc;

	@Test
	void createsAnEntryAndShowsItOnTheTimeline() throws Exception {
		mvc.perform(post("/api/regimen-entries").contentType(MediaType.APPLICATION_JSON).content(REGIMEN))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").isNumber());

		mvc.perform(get("/api/timeline"))
			.andExpect(jsonPath("$[0].type").value("REGIMEN"))
			.andExpect(jsonPath("$[0].occurredAt").value("2026-01-01T09:00"))
			.andExpect(jsonPath("$[0].first").value(true))
			.andExpect(jsonPath("$[0].changes[0].type").value("STARTED"))
			.andExpect(jsonPath("$[0].changes[0].after[0].clock").value("08:00"))
			.andExpect(jsonPath("$[0].counts.meds.plus").value(1))
			.andExpect(jsonPath("$[0].notes[0].note").value("Why"));
		mvc.perform(get("/api/regimen").param("at", "2026-01-01T09:00"))
			.andExpect(jsonPath("$[0].med.name").value("Med A"));
	}

	@Test
	void previewsWithoutSaving() throws Exception {
		mvc.perform(post("/api/regimen-entries/preview").contentType(MediaType.APPLICATION_JSON).content(REGIMEN))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.changes[0].type").value("STARTED"));
		mvc.perform(get("/api/meds")).andExpect(jsonPath("$").isEmpty());
	}

	@Test
	void explainsWhatIsWrong() throws Exception {
		mvc.perform(post("/api/regimen-entries").contentType(MediaType.APPLICATION_JSON)
			.content("{\"occurredAt\": \"2026-01-01T09:00\", \"intakes\": []}"))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.detail").value("Nothing has changed from the regimen before this one."));
	}

	@Test
	void deletingAnUnknownEntryIsNotFound() throws Exception {
		mvc.perform(delete("/api/regimen-entries/999999")).andExpect(status().isNotFound());
	}

}
