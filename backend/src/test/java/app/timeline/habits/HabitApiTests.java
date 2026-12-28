package app.timeline.habits;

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
class HabitApiTests {

	@Autowired
	MockMvc mvc;

	@Test
	void createsEditsAndDeletesAnEntry() throws Exception {
		int habit = addOwn();
		mvc.perform(get("/api/habit-entries").param("date", "2026-03-04"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.entry").isEmpty());
		String created = mvc
			.perform(post("/api/habit-entries").contentType(MediaType.APPLICATION_JSON).content(entry(habit, true)))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		int id = JsonPath.read(created, "$.id");

		mvc.perform(get("/api/timeline"))
			.andExpect(jsonPath("$[0].type").value("HABIT"))
			.andExpect(jsonPath("$[0].occurredAt").value("2026-03-04T00:00"))
			.andExpect(jsonPath("$[0].done").value(1))
			.andExpect(jsonPath("$[0].checks[0].name").value("Journaling"));

		mvc.perform(put("/api/habit-entries/" + id).contentType(MediaType.APPLICATION_JSON)
			.content(entry(habit, false))).andExpect(status().isNoContent());
		mvc.perform(get("/api/habit-entries").param("date", "2026-03-04"))
			.andExpect(jsonPath("$.entry.done").value(0));

		mvc.perform(delete("/api/habit-entries/" + id)).andExpect(status().isNoContent());
		mvc.perform(delete("/api/habit-entries/" + id)).andExpect(status().isNotFound());
		mvc.perform(delete("/api/habits/" + habit)).andExpect(status().isNoContent());
	}

	@Test
	void savesWhatIsTracked() throws Exception {
		int habit = addOwn();
		mvc.perform(put("/api/tracked-habits").contentType(MediaType.APPLICATION_JSON).content("[]"))
			.andExpect(status().isNoContent());
		mvc.perform(get("/api/habits")).andExpect(jsonPath("$[?(@.tracked == true)]").isEmpty());
		mvc.perform(put("/api/tracked-habits").contentType(MediaType.APPLICATION_JSON).content("[" + habit + "]"))
			.andExpect(status().isNoContent());
		mvc.perform(get("/api/habits")).andExpect(jsonPath("$[?(@.tracked == true)].name").value("Journaling"));
	}

	private int addOwn() throws Exception {
		String body = mvc
			.perform(post("/api/habits").contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Journaling\"}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.tracked").value(true))
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(body, "$.id");
	}

	private static String entry(int habit, boolean done) {
		return "{\"date\": \"2026-03-04\", \"checks\": [{\"habitId\": %d, \"done\": %b}]}".formatted(habit, done);
	}

}
