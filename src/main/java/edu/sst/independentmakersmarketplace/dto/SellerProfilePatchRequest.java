package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * A null field is treated as not supplied. An empty tag set intentionally clears all tags.
 */
public record SellerProfilePatchRequest(
		@Size(min = 1, max = 255) String shopName,
		@Email @Size(max = 255) String contactEmail,
		@Size(min = 1, max = 2_000) String shopDescription,
		Set<@Size(min = 1, max = 100) String> makerCategoryTags) {
}
