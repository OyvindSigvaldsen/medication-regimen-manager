package app.timeline;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

/** The user can fix this. The message is shown in the form. */
public class InvalidEntryException extends ErrorResponseException {

	public InvalidEntryException(String message) {
		super(HttpStatus.UNPROCESSABLE_CONTENT);
		setDetail(message);
	}

}
