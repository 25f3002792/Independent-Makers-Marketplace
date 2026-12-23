package edu.sst.independentmakersmarketplace.exception;

public class SellerProfileNotFoundException extends RuntimeException {

	public SellerProfileNotFoundException(Long id) {
		super("Seller profile not found: " + id);
	}

	public SellerProfileNotFoundException(String message) {
		super(message);
	}
}
