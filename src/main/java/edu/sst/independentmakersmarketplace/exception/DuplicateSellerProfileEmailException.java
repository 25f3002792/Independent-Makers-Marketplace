package edu.sst.independentmakersmarketplace.exception;

public class DuplicateSellerProfileEmailException extends RuntimeException {

	public DuplicateSellerProfileEmailException(String email) {
		super("A seller profile already uses contact email: " + email);
	}

	public DuplicateSellerProfileEmailException(String email, Throwable cause) {
		super("A seller profile already uses contact email: " + email, cause);
	}
}
