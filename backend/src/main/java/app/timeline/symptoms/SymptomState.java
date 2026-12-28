package app.timeline.symptoms;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Where a symptom stands after its latest change. */
public record SymptomState(SymptomRef symptom, @JsonIgnore int number, Change lastChange, LocalDate lastDate) {

	@JsonProperty
	public boolean active() {
		return number > 0;
	}

	@JsonProperty
	public Severity severity() {
		return Severity.of(number);
	}

}
