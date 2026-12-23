package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

public record SellerProfilePageResponse(
		List<SellerProfileResponse> content,
		int page,
		int size,
		long totalElements,
		int totalPages,
		boolean first,
		boolean last) {
}
