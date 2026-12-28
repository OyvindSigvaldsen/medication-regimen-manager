package app.timeline.symptoms;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SymptomController {

	record Created(long id) {
	}

	record NewSymptom(long groupId, String name) {
	}

	private final SymptomService symptoms;

	SymptomController(SymptomService symptoms) {
		this.symptoms = symptoms;
	}

	@GetMapping("/api/symptom-groups")
	List<SymptomGroup> groups() {
		return symptoms.groups();
	}

	@PostMapping("/api/symptoms")
	@ResponseStatus(HttpStatus.CREATED)
	SymptomGroup.Symptom addOwn(@RequestBody NewSymptom symptom) {
		return symptoms.addOwn(symptom.groupId(), symptom.name());
	}

	@DeleteMapping("/api/symptoms/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void deleteOwn(@PathVariable long id) {
		symptoms.deleteOwn(id);
	}

	@GetMapping("/api/active-symptoms")
	List<SymptomState> active(@RequestParam LocalDate date) {
		return symptoms.activeOn(date);
	}

	@GetMapping("/api/symptom-entries")
	SymptomForm form(@RequestParam LocalDate date) {
		return symptoms.form(date);
	}

	@PostMapping("/api/symptom-entries")
	@ResponseStatus(HttpStatus.CREATED)
	Created create(@RequestBody SymptomRequest request) {
		return new Created(symptoms.create(request));
	}

	@PutMapping("/api/symptom-entries/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void update(@PathVariable long id, @RequestBody SymptomRequest request) {
		symptoms.update(id, request);
	}

	@DeleteMapping("/api/symptom-entries/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable long id) {
		symptoms.delete(id);
	}

}
