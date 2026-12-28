package app.timeline.symptoms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;

import app.timeline.TestcontainersConfiguration;
import app.timeline.symptoms.SymptomCatalog.GroupConfig;
import app.timeline.symptoms.SymptomGroup.Symptom;
import app.timeline.symptoms.SymptomRequest.ChangeRequest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

/** Starts from the groups in src/test/resources/symptoms.yaml. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class SymptomCatalogTests {

	@Autowired
	SymptomCatalog catalog;

	@Autowired
	SymptomService symptoms;

	@Test
	void replacesGroupsThatAreNotUsed() {
		catalog.sync(List.of(new GroupConfig("Migraine", "MIG", List.of("Headache", "Aura")),
				new GroupConfig("Low spirits", "DEP", List.of("low mood"))));

		assertThat(symptoms.groups()).extracting(SymptomGroup::name).containsExactly("Migraine", "Low spirits");
		assertThat(symptoms.groups().get(0).symptoms()).extracting(Symptom::name).containsExactly("Headache", "Aura");
		assertThat(symptoms.groups().get(1).symptoms()).extracting(Symptom::name).containsExactly("low mood");
	}

	@Test
	void changesNothingWhenTheFileIsTheSame() {
		List<GroupConfig> groups = List.of(new GroupConfig("Migraine", "MIG", List.of("Headache", "Aura")));
		catalog.sync(groups);
		List<SymptomGroup> before = symptoms.groups();
		catalog.sync(groups);

		assertThat(symptoms.groups()).isEqualTo(before);
	}

	@Test
	void keepsWhatTheUserHasRecordedOrAdded() {
		SymptomGroup depression = symptoms.groups().get(0);
		long lowMood = depression.symptoms().get(0).id();
		symptoms.create(new SymptomRequest(LocalDate.of(2026, 1, 1), null,
				List.of(new ChangeRequest(lowMood, Change.STARTED_NEW, Severity.MILD, null))));
		symptoms.addOwn(symptoms.groups().get(2).id(), "Itching");

		catalog.sync(List.of(new GroupConfig("Migraine", "MIG", List.of("Headache"))));

		assertThat(symptoms.groups()).extracting(SymptomGroup::shortName).containsExactly("MIG", "DEP", "OTH");
		assertThat(symptoms.groups().get(1).symptoms()).containsExactly(new Symptom(lowMood, "Low mood", false, true));
		assertThat(symptoms.groups().get(2).symptoms()).extracting(Symptom::name).containsExactly("Itching");
		assertThat(symptoms.entries()).hasSize(1);

		catalog.sync(List.of(new GroupConfig("Depression", "DEP", List.of("Low mood"))));

		assertThat(symptoms.groups().get(0).symptoms()).containsExactly(new Symptom(lowMood, "Low mood", true, true));
	}

	@Test
	void explainsWhatIsWrongWithTheFile() {
		assertInvalid("It has no symptom-groups.");
		assertInvalid("Every group needs a name and a short-name.", new GroupConfig("Migraine", null, null));
		assertInvalid("The short name MIGRAINE can have at most 5 characters.",
				new GroupConfig("Migraine", "MIGRAINE", null));
		assertInvalid("Listed twice: headache.", new GroupConfig("Migraine", "MIG", List.of("Headache", "headache")));
		assertInvalid("Listed twice: mig.", new GroupConfig("Migraine", "MIG", null),
				new GroupConfig("Other", "mig", null));
	}

	private void assertInvalid(String reason, GroupConfig... groups) {
		assertThatThrownBy(() -> catalog.sync(List.of(groups))).isInstanceOf(IllegalStateException.class)
			.hasMessage("The symptom config file cannot be used. " + reason);
	}

}
