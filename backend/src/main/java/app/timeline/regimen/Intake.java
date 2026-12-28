package app.timeline.regimen;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.Comparator;

import com.fasterxml.jackson.annotation.JsonFormat;

public record Intake(Med med, @JsonFormat(pattern = "HH:mm") LocalTime clock, BigDecimal dose) {

	static final Comparator<Intake> BY_TIME = Comparator.comparing(Intake::clock).thenComparing(i -> i.med().key());

}
