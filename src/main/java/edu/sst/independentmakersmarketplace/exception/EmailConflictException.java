package edu.sst.independentmakersmarketplace.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class EmailConflictException extends RuntimeException {

	public EmailConflictException(String email) {
		super("A seller profile already uses contact email: " + email);
	}
}
