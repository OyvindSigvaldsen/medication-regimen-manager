package app.timeline.regimen;

import java.time.LocalDateTime;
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
class RegimenController {

	record Created(long id) {
	}

	private final RegimenService regimens;

	RegimenController(RegimenService regimens) {
		this.regimens = regimens;
	}

	@GetMapping("/api/meds")
	List<Med> meds() {
		return regimens.meds();
	}

	@GetMapping("/api/regimen")
	List<Intake> regimenAt(@RequestParam LocalDateTime at) {
		return regimens.regimenAt(at);
	}

	@PostMapping("/api/regimen-entries/preview")
	RegimenDiff preview(@RequestBody RegimenRequest request, @RequestParam(required = false) Long entryId) {
		return regimens.preview(request, entryId);
	}

	@PostMapping("/api/regimen-entries")
	@ResponseStatus(HttpStatus.CREATED)
	Created create(@RequestBody RegimenRequest request) {
		return new Created(regimens.create(request));
	}

	@PutMapping("/api/regimen-entries/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void update(@PathVariable long id, @RequestBody RegimenRequest request) {
		regimens.update(id, request);
	}

	@DeleteMapping("/api/regimen-entries/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable long id) {
		regimens.delete(id);
	}

}
