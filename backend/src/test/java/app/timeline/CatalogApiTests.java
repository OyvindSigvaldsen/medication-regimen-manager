package app.timeline;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class CatalogApiTests {

	@Autowired
	MockMvc mvc;

	@Test
	void listsSymptomGroupsFromTheConfigFile() throws Exception {
		mvc.perform(get("/api/symptom-groups"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(3)))
			.andExpect(jsonPath("$[0].shortName").value("DEP"))
			.andExpect(jsonPath("$[0].symptoms", hasSize(3)))
			.andExpect(jsonPath("$[0].symptoms[0].name").value("Low mood"))
			.andExpect(jsonPath("$[0].symptoms[0].predefined").value(true))
			.andExpect(jsonPath("$[2].symptoms", hasSize(0)));
	}

	@Test
	void listsSystemHabitsUntracked() throws Exception {
		mvc.perform(get("/api/habits"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(12)))
			.andExpect(jsonPath("$[0].name").value("Enough sleep"))
			.andExpect(jsonPath("$[0].tracked").value(false));
	}

}
