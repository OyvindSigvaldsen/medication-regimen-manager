package app.timeline;

import java.time.LocalDateTime;

/** What every entry has in common on the timeline. */
public interface TimelineEntry {

	String type();

	long id();

	LocalDateTime occurredAt();

}
